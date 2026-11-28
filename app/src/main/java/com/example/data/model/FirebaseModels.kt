package com.example.data.model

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
    val limitType: String = "daily", // daily, weekly, date_specific, unlimited
    val startTime: String = "", // HH:mm in Asia/Dhaka, empty = all day
    val endTime: String = "",
    val lastResetDate: String = "",
    val updatedAt: Long = 0L
) {
    val remainingMinutes: Int
        get() = if (unlimited) Int.MAX_VALUE else (allowedMinutes - usedMinutes).coerceAtLeast(0)

    val isExhausted: Boolean
        get() = !unlimited && allowedMinutes >= 0 && usedMinutes >= allowedMinutes
}

@Keep
@IgnoreExtraProperties
data class BlockedWebsiteRule(
    val id: String = "",
    val domain: String = "",
    val mode: String = "permanent", // permanent, date_specific, scheduled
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
    val language: String = "bn", // bn or en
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
    val likesCount: Int = 0,
    val likedByMe: Boolean = false,
    val savedByMe: Boolean = false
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
    val displayName: String,
    val packages: Set<String>
)

object TrackedAppCatalog {
    val knownGamePackages: Set<String> = setOf(
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.tencent.ig",
        "com.pubg.imobile",
        "com.pubg.krmobile",
        "com.mobile.legends",
        "com.supercell.clashofclans",
        "com.supercell.brawlstars",
        "com.roblox.client",
        "com.kiloo.subwaysurf",
        "com.king.candycrushsaga",
        "com.mojang.minecraftpe",
        "com.activision.callofduty.shooter",
        "com.miHoYo.GenshinImpact",
        "com.ludo.king",
        "com.firsttouchgames.dls7"
    )

    val targets: List<TrackedAppTarget> = listOf(
        TrackedAppTarget("facebook", "Facebook", setOf("com.facebook.katana", "com.facebook.lite")),
        TrackedAppTarget("instagram", "Instagram", setOf("com.instagram.android")),
        TrackedAppTarget("youtube", "YouTube", setOf("com.google.android.youtube")),
        TrackedAppTarget("tiktok", "TikTok", setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
        TrackedAppTarget("snapchat", "Snapchat", setOf("com.snapchat.android")),
        TrackedAppTarget("gaming_apps", "Gaming Apps", knownGamePackages)
    )

    fun findTargetById(appId: String): TrackedAppTarget? =
        targets.firstOrNull { it.id == appId }

    fun findTargetIdForPackage(packageName: String, isSystemGame: Boolean = false): String? {
        targets.firstOrNull { packageName in it.packages }?.let { return it.id }
        if (isSystemGame) return "gaming_apps"
        return null
    }
}

object DefaultEducationalCatalogSeed {
    val curatedVideos: List<EducationalVideoItem> = listOf(
        EducationalVideoItem(
            id = "edu_1",
            title = "How Neural Networks Learn in 6 Minutes",
            category = "science_tech",
            channelName = "Hamja Edu Science",
            channelId = "UC_HAMJA_SCIENCE",
            channelUrl = "https://www.youtube.com/@HamjaEdu",
            videoURL = "https://www.youtube.com/watch?v=aircAruvnKk",
            durationLabel = "6 min",
            approved = true,
            likesCount = 128
        ),
        EducationalVideoItem(
            id = "edu_2",
            title = "Calculus Visualized: Derivatives & Slopes",
            category = "mathematics",
            channelName = "3Blue1Brown Study",
            channelId = "UC_MATH_VISUAL",
            channelUrl = "https://www.youtube.com/@3blue1brown",
            videoURL = "https://www.youtube.com/watch?v=9vKqVkMQHKk",
            durationLabel = "12 min",
            approved = true,
            likesCount = 240
        ),
        EducationalVideoItem(
            id = "edu_3",
            title = "Newton's Laws & Projectile Motion Essentials",
            category = "physics_chemistry",
            channelName = "Physics Wallah Concepts",
            channelId = "UC_PHYSICS_CORE",
            channelUrl = "https://www.youtube.com/results?search_query=newtons+laws+physics+lecture",
            videoURL = "https://www.youtube.com/results?search_query=newtons+laws+physics+lecture",
            durationLabel = "10 min",
            approved = true,
            likesCount = 96
        ),
        EducationalVideoItem(
            id = "edu_4",
            title = "Spoken English & IELTS Band 8 Vocabulary",
            category = "english_learning",
            channelName = "English Mastery BD",
            channelId = "UC_ENGLISH_BD",
            channelUrl = "https://www.youtube.com/results?search_query=ielts+vocabulary+speaking+lesson",
            videoURL = "https://www.youtube.com/results?search_query=ielts+vocabulary+speaking+lesson",
            durationLabel = "8 min",
            approved = true,
            likesCount = 184
        ),
        EducationalVideoItem(
            id = "edu_5",
            title = "HSC ICT: Logic Gates & Binary Arithmetic",
            category = "ict",
            channelName = "Hamja ICT Lab",
            channelId = "UC_HAMJA_ICT",
            channelUrl = "https://www.youtube.com/results?search_query=logic+gates+ict+bangla",
            videoURL = "https://www.youtube.com/results?search_query=logic+gates+ict+bangla",
            durationLabel = "14 min",
            approved = true,
            likesCount = 210
        ),
        EducationalVideoItem(
            id = "edu_6",
            title = "Kotlin Coroutines & Jetpack Compose State",
            category = "programming_coding",
            channelName = "Android Developers",
            channelId = "UCVHFbqXqoYvEWM1Ddxl0QDg",
            channelUrl = "https://www.youtube.com/@AndroidDevelopers",
            videoURL = "https://www.youtube.com/results?search_query=kotlin+coroutines+jetpack+compose",
            durationLabel = "15 min",
            approved = true,
            likesCount = 312
        ),
        EducationalVideoItem(
            id = "edu_7",
            title = "Tafsir & Daily Productivity Principles in Islam",
            category = "islamic_education",
            channelName = "Islamic Knowledge Hub",
            channelId = "UC_ISLAMIC_EDU",
            channelUrl = "https://www.youtube.com/results?search_query=islamic+education+time+management",
            videoURL = "https://www.youtube.com/results?search_query=islamic+education+time+management",
            durationLabel = "9 min",
            approved = true,
            likesCount = 275
        ),
        EducationalVideoItem(
            id = "edu_8",
            title = "BCS & University Admission GK Marathon",
            category = "competitive_exam",
            channelName = "Exam Prep Bangladesh",
            channelId = "UC_EXAM_PREP_BD",
            channelUrl = "https://www.youtube.com/results?search_query=bcs+general+knowledge+preparation",
            videoURL = "https://www.youtube.com/results?search_query=bcs+general+knowledge+preparation",
            durationLabel = "18 min",
            approved = true,
            likesCount = 190
        ),
        EducationalVideoItem(
            id = "edu_9",
            title = "Software Engineering Career Roadmap 2026",
            category = "career_guidance",
            channelName = "Hamja Edu Career",
            channelId = "UC_HAMJA_CAREER",
            channelUrl = "https://www.youtube.com/results?search_query=software+engineering+career+roadmap",
            videoURL = "https://www.youtube.com/results?search_query=software+engineering+career+roadmap",
            durationLabel = "11 min",
            approved = true,
            likesCount = 152
        ),
        EducationalVideoItem(
            id = "edu_10",
            title = "Golden Age of Science: Al-Khwarizmi to Ibn Sina",
            category = "historical_facts",
            channelName = "World History Archive",
            channelId = "UC_HISTORY_ARCHIVE",
            channelUrl = "https://www.youtube.com/results?search_query=golden+age+of+science+history",
            videoURL = "https://www.youtube.com/results?search_query=golden+age+of+science+history",
            durationLabel = "13 min",
            approved = true,
            likesCount = 164
        )
    )
}
