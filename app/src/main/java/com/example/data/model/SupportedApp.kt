package com.example.data.model

import androidx.compose.ui.graphics.Color

data class SupportedApp(
    val id: String,
    val displayName: String,
    val packageNames: List<String>,
    val primaryPackageName: String,
    val targetContentName: String,
    val description: String,
    val accentColor: Color,
    val isFullAppBlock: Boolean = false
)

object SupportedAppCatalog {
    val allApps: List<SupportedApp> = listOf(
        SupportedApp(
            id = "instagram",
            displayName = "Instagram",
            packageNames = listOf("com.instagram.android"),
            primaryPackageName = "com.instagram.android",
            targetContentName = "Instagram Reels",
            description = "Blocks the Reels tab, Reels video player, and full-screen short-form clips.",
            accentColor = Color(0xFFE1306C)
        ),
        SupportedApp(
            id = "facebook",
            displayName = "Facebook",
            packageNames = listOf("com.facebook.katana", "com.facebook.lite"),
            primaryPackageName = "com.facebook.katana",
            targetContentName = "Facebook Reels",
            description = "Blocks Facebook & Facebook Lite Reels feeds while keeping messages and groups usable.",
            accentColor = Color(0xFF1877F2)
        ),
        SupportedApp(
            id = "youtube",
            displayName = "YouTube",
            packageNames = listOf("com.google.android.youtube"),
            primaryPackageName = "com.google.android.youtube",
            targetContentName = "YouTube Shorts",
            description = "Restricts the YouTube Shorts shelf and vertical Shorts player.",
            accentColor = Color(0xFFFF0000)
        ),
        SupportedApp(
            id = "tiktok",
            displayName = "TikTok",
            packageNames = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
            primaryPackageName = "com.zhiliaoapp.musically",
            targetContentName = "TikTok Feed",
            description = "Restricts short-form video playback when TikTok is opened.",
            accentColor = Color(0xFF00F2EA),
            isFullAppBlock = true
        ),
        SupportedApp(
            id = "snapchat",
            displayName = "Snapchat",
            packageNames = listOf("com.snapchat.android"),
            primaryPackageName = "com.snapchat.android",
            targetContentName = "Snapchat Spotlight",
            description = "Blocks the Spotlight short-form video feed while preserving chat and camera.",
            accentColor = Color(0xFFFFD600)
        )
    )

    val defaultEnabledPackageNames: Set<String> =
        allApps.flatMap { it.packageNames }.toSet()

    fun findByPackage(packageName: String): SupportedApp? =
        allApps.firstOrNull { packageName in it.packageNames }
}
