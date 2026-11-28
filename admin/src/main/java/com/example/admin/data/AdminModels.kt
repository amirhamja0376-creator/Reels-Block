package com.example.admin.data

import androidx.annotation.Keep
import com.google.firebase.database.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirebaseUserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoURL: String = "",
    val role: String = "user",
    val status: String = "active",
    val createdAt: Long = 0L,
    val fcmToken: String = ""
) {
    val isSuspended: Boolean get() = status.equals("suspended", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class AppTimeLimitRule(
    val appId: String = "",
    val displayName: String = "",
    val allowedMinutes: Int = 0,
    val usedMinutes: Int = 0,
    val unlimited: Boolean = true,
    val limitType: String = "daily",
    val startTime: String = "",
    val endTime: String = "",
    val lastResetDate: String = "",
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class BlockedWebsiteRule(
    val id: String = "",
    val domain: String = "",
    val mode: String = "permanent",
    val dateKey: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val enabled: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class RestrictedYouTubeChannel(
    val id: String = "",
    val channelName: String = "",
    val channelUrl: String = "",
    val channelId: String = "",
    val reason: String = "Distracting channel restricted by Admin"
)

@Keep
@IgnoreExtraProperties
data class StudyScheduleRule(
    val dateKey: String = "",
    val title: String = "Dedicated Study Session",
    val startTime: String = "",
    val endTime: String = "",
    val goalMinutes: Int = 60,
    val restrictAppsDuringStudy: Boolean = true,
    val enabled: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class RemoteMotivationalMessage(
    val id: String = "",
    val text: String = "",
    val supportingText: String = "",
    val language: String = "bn",
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class EducationalVideoItem(
    val id: String = "",
    val title: String = "",
    val category: String = "science_tech",
    val channelName: String = "",
    val channelId: String = "",
    val channelUrl: String = "",
    val videoURL: String = "",
    val durationLabel: String = "5 min",
    val approved: Boolean = true,
    val likesCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class AdminNotificationPayload(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetUid: String = "all",
    val type: String = "admin_alert",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class GlobalAdminSettings(
    val enforceStrictReelsDefault: Boolean = false,
    val defaultDailyGoalMinutes: Int = 60,
    val syncIntervalMinutes: Int = 15,
    val announcementBanner: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserActivitySummary(
    val dateKey: String = "",
    val appUsage: Map<String, Int> = emptyMap(),
    val restrictionEventsCount: Int = 0,
    val studyMinutes: Int = 0
)

data class TrackedAppTarget(
    val id: String,
    val displayName: String
)

object TrackedAppCatalog {
    val targets: List<TrackedAppTarget> = listOf(
        TrackedAppTarget("facebook", "Facebook"),
        TrackedAppTarget("instagram", "Instagram"),
        TrackedAppTarget("youtube", "YouTube"),
        TrackedAppTarget("tiktok", "TikTok"),
        TrackedAppTarget("snapchat", "Snapchat"),
        TrackedAppTarget("gaming_apps", "Gaming Apps")
    )
}
