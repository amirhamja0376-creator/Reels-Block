package com.example.util

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import com.example.data.model.SupportedApp
import com.example.data.model.SupportedAppCatalog
import com.example.data.model.TrackedAppCatalog

data class AppUsageEntry(
    val app: SupportedApp,
    val minutesToday: Int
)

sealed interface UsageStatsResult {
    data object PermissionRequired : UsageStatsResult
    data class Available(
        val totalMinutesToday: Int,
        val perAppUsage: List<AppUsageEntry>,
        val minutesByTargetId: Map<String, Int> = emptyMap()
    ) : UsageStatsResult
}

object UsageStatsHelper {

    fun isGamePackage(context: Context, packageName: String): Boolean {
        if (packageName in TrackedAppCatalog.knownGamePackages) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val isGame = runCatching {
                val info = context.packageManager.getApplicationInfo(packageName, 0)
                info.category == ApplicationInfo.CATEGORY_GAME
            }.getOrDefault(false)
            if (isGame) return true
        }
        return false
    }

    fun queryTodaySocialUsage(context: Context): UsageStatsResult {
        if (!PermissionChecker.isUsageStatsPermissionGranted(context)) {
            return UsageStatsResult.PermissionRequired
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return UsageStatsResult.Available(0, emptyList())

        val startMillis = DhakaTimeHelper.todayStartMillis()
        val endMillis = System.currentTimeMillis()
        if (endMillis <= startMillis) {
            return UsageStatsResult.Available(0, emptyList())
        }

        val foregroundStartByPkg = mutableMapOf<String, Long>()
        val totalMillisByPkg = mutableMapOf<String, Long>()
        val gameCache = mutableMapOf<String, Boolean>()

        fun isTrackedPkg(pkg: String): Boolean {
            if (pkg in SupportedAppCatalog.defaultEnabledPackageNames) return true
            if (pkg in TrackedAppCatalog.knownGamePackages) return true
            return gameCache.getOrPut(pkg) { isGamePackage(context, pkg) }
        }

        try {
            val events = usm.queryEvents(startMillis, endMillis)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (!isTrackedPkg(pkg)) continue

                @Suppress("DEPRECATION")
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (!foregroundStartByPkg.containsKey(pkg)) {
                            foregroundStartByPkg[pkg] = event.timeStamp
                        }
                    }

                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val startedAt = foregroundStartByPkg.remove(pkg)
                        if (startedAt != null && event.timeStamp > startedAt) {
                            totalMillisByPkg[pkg] =
                                (totalMillisByPkg[pkg] ?: 0L) + (event.timeStamp - startedAt)
                        }
                    }
                }
            }
            foregroundStartByPkg.forEach { (pkg, startedAt) ->
                if (endMillis > startedAt) {
                    totalMillisByPkg[pkg] =
                        (totalMillisByPkg[pkg] ?: 0L) + (endMillis - startedAt)
                }
            }
        } catch (_: Exception) {
            val stats = usm.queryAndAggregateUsageStats(startMillis, endMillis)
            stats.forEach { (pkg, usage) ->
                if (isTrackedPkg(pkg) && usage.totalTimeInForeground > 0L) {
                    totalMillisByPkg[pkg] = usage.totalTimeInForeground
                }
            }
        }

        val entries = SupportedAppCatalog.allApps.map { app ->
            val appMillis = app.packageNames.sumOf { pkg -> totalMillisByPkg[pkg] ?: 0L }
            AppUsageEntry(
                app = app,
                minutesToday = (appMillis / 60_000L).toInt()
            )
        }.sortedByDescending { it.minutesToday }

        val targetMillis = mutableMapOf<String, Long>()
        totalMillisByPkg.forEach { (pkg, millis) ->
            val isGame = gameCache[pkg] ?: (pkg in TrackedAppCatalog.knownGamePackages)
            val targetId = TrackedAppCatalog.findTargetIdForPackage(pkg, isGame)
            if (targetId != null) {
                targetMillis[targetId] = (targetMillis[targetId] ?: 0L) + millis
            }
        }
        val minutesByTargetId = TrackedAppCatalog.targets.associate { target ->
            target.id to ((targetMillis[target.id] ?: 0L) / 60_000L).toInt()
        }

        val totalMinutes = entries.sumOf { it.minutesToday }
        return UsageStatsResult.Available(
            totalMinutesToday = totalMinutes,
            perAppUsage = entries,
            minutesByTargetId = minutesByTargetId
        )
    }
}
