package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.db.ReelsBlockDatabase
import com.example.data.preferences.RemotePolicyCache
import com.example.data.repository.FirebaseSyncRepository
import com.example.data.repository.ReelsBlockRepository
import com.example.util.DhakaTimeHelper
import com.example.util.ProtectionNotificationManager
import com.example.util.UsageStatsHelper
import com.example.util.UsageStatsResult
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class LimitSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val policyCache = RemotePolicyCache(context)
        val policy = policyCache.getSnapshot()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: policy.activeUid
        val today = DhakaTimeHelper.todayDateKey()

        val usageResult = UsageStatsHelper.queryTodaySocialUsage(context)
        val perAppMinutes = (usageResult as? UsageStatsResult.Available)?.minutesByTargetId ?: emptyMap()

        // Warn user if approaching any active app time limit
        policy.appLimits.values.forEach { rule ->
            if (!rule.unlimited) {
                val used = maxOf(rule.usedMinutes, perAppMinutes[rule.appId] ?: 0)
                val remaining = (rule.allowedMinutes - used).coerceAtLeast(0)
                if (remaining in 1..5 && rule.appId !in policy.warnedLimitAppIds) {
                    policyCache.markAppLimitWarnedToday(rule.appId)
                    ProtectionNotificationManager.notifyTimeLimitWarning(
                        context = context,
                        appName = rule.displayName.ifBlank { rule.appId },
                        remainingMinutes = remaining
                    )
                }
            }
        }

        if (uid.isNotBlank() && perAppMinutes.isNotEmpty()) {
            val db = ReelsBlockDatabase.getInstance(context)
            val blockRepo = ReelsBlockRepository(db.blockEventDao(), db.productivityEventDao())
            val todayBlocked = runCatching { blockRepo.observeTodayBlockedCount().first() }.getOrDefault(0)
            val todayStudyMins = runCatching { blockRepo.observeTodayStudyMinutes()?.first() ?: 0 }.getOrDefault(0)

            val syncRepo = FirebaseSyncRepository(policyCache)
            syncRepo.syncTodayUsageToFirebase(
                uid = uid,
                dateKey = today,
                perAppMinutes = perAppMinutes,
                studyMinutes = todayStudyMins,
                restrictionCount = todayBlocked
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "reels_block_limit_sync"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<LimitSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runImmediateSync(context: Context) {
            val request = OneTimeWorkRequestBuilder<LimitSyncWorker>().build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
