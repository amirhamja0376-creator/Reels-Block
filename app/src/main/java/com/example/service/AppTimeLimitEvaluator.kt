package com.example.service

import android.content.Context
import com.example.data.model.AppTimeLimitRule
import com.example.data.model.MotivationalMessage
import com.example.data.model.MotivationalMessages
import com.example.data.model.TrackedAppCatalog
import com.example.data.preferences.CachedRemotePolicy
import com.example.data.preferences.RemotePolicyCache
import com.example.util.DhakaTimeHelper
import com.example.util.ProtectionNotificationManager
import com.example.util.UsageStatsHelper
import com.example.util.UsageStatsResult
import kotlin.random.Random

sealed interface AppEnforcementDecision {
    data object Allowed : AppEnforcementDecision
    data class Restricted(
        val appId: String,
        val appName: String,
        val reasonTitle: String,
        val detailLabel: String
    ) : AppEnforcementDecision
}

object AppTimeLimitEvaluator {

    suspend fun evaluatePackageForForeground(
        context: Context,
        packageName: String,
        policyCache: RemotePolicyCache
    ): AppEnforcementDecision {
        val isGame = UsageStatsHelper.isGamePackage(context, packageName)
        val targetId = TrackedAppCatalog.findTargetIdForPackage(packageName, isGame)
            ?: return AppEnforcementDecision.Allowed
        val targetName = TrackedAppCatalog.findTargetById(targetId)?.displayName ?: "App"

        val policy = policyCache.getSnapshot()

        // 1. Suspended user account enforcement
        if (policy.isSuspended && policy.activeUid.isNotBlank()) {
            return AppEnforcementDecision.Restricted(
                appId = targetId,
                appName = targetName,
                reasonTitle = "Account Suspended by Admin",
                detailLabel = "Your Reels Block account is currently suspended. Contact Hamja Edu."
            )
        }

        // 2. Active Study Schedule window (Asia/Dhaka)
        val today = DhakaTimeHelper.todayDateKey()
        val todaySchedule = policy.studySchedules[today] ?: policy.studySchedules["daily_default"]
        if (todaySchedule != null &&
            todaySchedule.enabled &&
            todaySchedule.restrictAppsDuringStudy &&
            todaySchedule.startTime.isNotBlank() &&
            todaySchedule.endTime.isNotBlank() &&
            DhakaTimeHelper.isWithinTimeWindow(todaySchedule.startTime, todaySchedule.endTime)
        ) {
            return AppEnforcementDecision.Restricted(
                appId = targetId,
                appName = targetName,
                reasonTitle = "Study Schedule Active (${todaySchedule.startTime}–${todaySchedule.endTime})",
                detailLabel = "$targetName paused during ${todaySchedule.title}"
            )
        }

        // 3. Per-app time limit & allowed window (Asia/Dhaka)
        val rule = policy.appLimits[targetId] ?: return AppEnforcementDecision.Allowed

        if (rule.startTime.isNotBlank() && rule.endTime.isNotBlank() &&
            !DhakaTimeHelper.isWithinTimeWindow(rule.startTime, rule.endTime)
        ) {
            return AppEnforcementDecision.Restricted(
                appId = targetId,
                appName = targetName,
                reasonTitle = "Outside Allowed Hours (${rule.startTime}–${rule.endTime} Dhaka)",
                detailLabel = "$targetName is restricted outside scheduled hours"
            )
        }

        if (rule.unlimited) return AppEnforcementDecision.Allowed

        val deviceUsage = when (val stats = UsageStatsHelper.queryTodaySocialUsage(context)) {
            is UsageStatsResult.Available -> stats.minutesByTargetId[targetId] ?: 0
            UsageStatsResult.PermissionRequired -> 0
        }
        val effectiveUsed = maxOf(rule.usedMinutes, deviceUsage)
        val remaining = (rule.allowedMinutes - effectiveUsed).coerceAtLeast(0)

        if (remaining <= 0) {
            return AppEnforcementDecision.Restricted(
                appId = targetId,
                appName = targetName,
                reasonTitle = "Daily Time Limit Reached (0m remaining)",
                detailLabel = "$targetName (${rule.allowedMinutes}m limit used)"
            )
        }

        if (remaining <= 5 && targetId !in policy.warnedLimitAppIds) {
            policyCache.markAppLimitWarnedToday(targetId)
            ProtectionNotificationManager.notifyTimeLimitWarning(
                context = context,
                appName = targetName,
                remainingMinutes = remaining
            )
        }

        return AppEnforcementDecision.Allowed
    }

    fun pickCombinedMotivationalMessage(
        policy: CachedRemotePolicy,
        lastIndex: Int
    ): Pair<MotivationalMessage, String?> {
        val activeRemote = policy.remoteMotivationalMessages.filter { it.active && it.text.isNotBlank() }
        if (activeRemote.isNotEmpty() && Random.nextBoolean()) {
            val chosen = activeRemote[Random.nextInt(activeRemote.size)]
            val msg = MotivationalMessage(
                id = -1,
                bengaliText = chosen.text,
                supportingText = chosen.supportingText.ifBlank {
                    "Stay focused on your goals • Hamja Edu"
                }
            )
            return msg to chosen.text
        }
        val local = MotivationalMessages.pickNextMessage(lastIndex)
        return local to null
    }
}
