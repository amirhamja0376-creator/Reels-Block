package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.BlockEventEntity
import com.example.data.model.StudyScheduleRule
import com.example.ui.components.AccountSyncStatusBar
import com.example.ui.components.AssignedAppLimitsCard
import com.example.ui.components.CloudShortcutsAndQuoteSection
import com.example.ui.components.ReelsBlockLogo
import com.example.ui.components.StudyScheduleInfoCard
import com.example.ui.theme.LocalBrandColors
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateWhite
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CloudSessionUiState
import com.example.ui.viewmodel.DailyChartPoint
import com.example.ui.viewmodel.EffectiveProtectionState
import com.example.ui.viewmodel.ReelsBlockUiState
import com.example.util.UsageStatsResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: ReelsBlockUiState,
    cloudState: CloudSessionUiState,
    onToggleProtection: (Boolean) -> Unit,
    onToggleStudyMode: (Boolean) -> Unit,
    onOpenStudyMode: () -> Unit,
    onPreviewMotivational: () -> Unit,
    onLogStudyMinutes: (Int) -> Unit,
    onDismissSetupPrompt: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSupportedApps: () -> Unit,
    onOpenPermissions: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenEduFeed: () -> Unit,
    onOpenWebsiteBlocker: () -> Unit,
    onSaveStudySchedule: (StudyScheduleRule) -> Unit
) {
    if (uiState.showServiceSetupPrompt) {
        AlertDialog(
            onDismissRequest = onDismissSetupPrompt,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Enable Accessibility Service",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Reels Block needs Android Accessibility permission to detect when Instagram Reels, Facebook Reels, or YouTube Shorts open and automatically exit them. No personal content or messages are ever collected.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier.testTag("dialog_open_accessibility")
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSetupPrompt) {
                    Text("Not Now")
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 720.dp

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .align(Alignment.TopCenter)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header with App Logo, App Name, Hamja Edu, Profile, and Settings button
                    item {
                        DashboardHeader(
                            onOpenProfile = onOpenProfile,
                            onOpenSettings = onOpenSettings
                        )
                    }

                    // Cloud Account Status Bar
                    item {
                        AccountSyncStatusBar(
                            cloudState = cloudState,
                            onOpenProfile = onOpenProfile
                        )
                    }

                    // Primary Hero Protection Card
                    item {
                        ProtectionHeroCard(
                            uiState = uiState,
                            onToggleProtection = onToggleProtection,
                            onOpenAccessibilitySettings = onOpenAccessibilitySettings
                        )
                    }

                    // Study Mode & Smart Educational Reels Filter Card
                    item {
                        StudyModeDashboardCard(
                            uiState = uiState,
                            onToggleStudyMode = onToggleStudyMode,
                            onOpenStudyMode = onOpenStudyMode,
                            onPreviewMotivational = onPreviewMotivational
                        )
                    }

                    // Date-wise Asia/Dhaka Study Schedule (no timer)
                    item {
                        StudyScheduleInfoCard(
                            cloudState = cloudState,
                            onSaveStudySchedule = onSaveStudySchedule
                        )
                    }

                    // Admin-Assigned App Time Limits & Remaining Quota
                    item {
                        AssignedAppLimitsCard(
                            cloudState = cloudState,
                            onOpenPermissions = onOpenPermissions
                        )
                    }

                    // Educational Reels Hub, Website VPN Blocker & Synced Motivational Quote
                    item {
                        CloudShortcutsAndQuoteSection(
                            cloudState = cloudState,
                            onOpenEduFeed = onOpenEduFeed,
                            onOpenWebsiteBlocker = onOpenWebsiteBlocker,
                            onPreviewMotivational = onPreviewMotivational
                        )
                    }

                    // Metrics Row: Total Reels Blocked + Daily Usage Stats
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp)
                        ) {
                            TotalBlockedCard(
                                totalBlocked = uiState.totalBlockedCount,
                                todayBlocked = uiState.todayBlockedCount,
                                modifier = Modifier.weight(1f)
                            )
                            DailyUsageSummaryCard(
                                usageStats = uiState.usageStats,
                                onGrantUsageAccess = onOpenUsageAccessSettings,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Daily Productivity Statistics Card
                    item {
                        DailyProductivityCard(
                            uiState = uiState,
                            onLogStudyMinutes = onLogStudyMinutes
                        )
                    }

                    // 7-Day Weekly Productivity & Block Activity Card
                    item {
                        DailyStatisticsCard(
                            weeklyChart = uiState.weeklyChart,
                            usageStats = uiState.usageStats,
                            onGrantUsageAccess = onOpenUsageAccessSettings
                        )
                    }

                    // Quick Settings Grid
                    item {
                        QuickSettingsSection(
                            uiState = uiState,
                            onOpenSupportedApps = onOpenSupportedApps,
                            onOpenPermissions = onOpenPermissions,
                            onToggleNotifications = onToggleNotifications,
                            onCycleTheme = onCycleTheme
                        )
                    }

                    // Recent Blocked Activity Log
                    item {
                        RecentActivityCard(recentEvents = uiState.recentEvents)
                    }

                    // Subtle Footer Brand Mark
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.brand_created_by),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReelsBlockLogo(size = 44.dp, glowAlpha = 0.35f)
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.brand_created_by),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = stringResource(R.string.title_profile),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtectionHeroCard(
    uiState: ReelsBlockUiState,
    onToggleProtection: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val brand = LocalBrandColors.current
    val state = uiState.effectiveProtectionState

    val borderColor by animateColorAsState(
        targetValue = when (state) {
            EffectiveProtectionState.ACTIVE -> brand.electricGlow.copy(alpha = 0.7f)
            EffectiveProtectionState.SERVICE_INACTIVE -> brand.warning.copy(alpha = 0.75f)
            EffectiveProtectionState.PAUSED -> brand.cardBorder
        },
        animationSpec = tween(300),
        label = "hero_border"
    )

    val statusPillColor = when (state) {
        EffectiveProtectionState.ACTIVE -> brand.shieldActive
        EffectiveProtectionState.SERVICE_INACTIVE -> brand.warning
        EffectiveProtectionState.PAUSED -> SlateMuted
    }

    val statusIcon = when (state) {
        EffectiveProtectionState.ACTIVE -> Icons.Rounded.CheckCircle
        EffectiveProtectionState.SERVICE_INACTIVE -> Icons.Rounded.WarningAmber
        EffectiveProtectionState.PAUSED -> Icons.Rounded.PauseCircle
    }

    val statusLabel = when (state) {
        EffectiveProtectionState.ACTIVE -> stringResource(R.string.status_active)
        EffectiveProtectionState.SERVICE_INACTIVE -> stringResource(R.string.status_service_inactive)
        EffectiveProtectionState.PAUSED -> stringResource(R.string.status_paused)
    }

    val statusSubtitle = when (state) {
        EffectiveProtectionState.ACTIVE ->
            "Protecting ${uiState.enabledAppsCount} selected apps from distracting Reels & Shorts."
        EffectiveProtectionState.SERVICE_INACTIVE ->
            stringResource(R.string.status_service_inactive_subtitle)
        EffectiveProtectionState.PAUSED ->
            stringResource(R.string.status_paused_subtitle)
    }

    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(brand.heroGradientTop, brand.heroGradientBottom)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = statusPillColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusPillColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusPillColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusPillColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Switch(
                        checked = uiState.preferences.isProtectionEnabled,
                        onCheckedChange = onToggleProtection,
                        modifier = Modifier.testTag("protection_toggle"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SlateWhite,
                            checkedTrackColor = brand.electricGlow,
                            uncheckedThumbColor = SlateMuted,
                            uncheckedTrackColor = Color(0xFF1A294B)
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when (state) {
                            EffectiveProtectionState.ACTIVE -> "Short-Form Feeds Blocked"
                            EffectiveProtectionState.SERVICE_INACTIVE -> "Accessibility Setup Needed"
                            EffectiveProtectionState.PAUSED -> "Reels Blocking Off"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = SlateWhite
                    )
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }

                AnimatedVisibility(visible = state == EffectiveProtectionState.SERVICE_INACTIVE) {
                    Button(
                        onClick = onOpenAccessibilitySettings,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.warning,
                            contentColor = Color(0xFF0A0E17)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("hero_enable_service_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enable Accessibility Service",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyModeDashboardCard(
    uiState: ReelsBlockUiState,
    onToggleStudyMode: (Boolean) -> Unit,
    onOpenStudyMode: () -> Unit,
    onPreviewMotivational: () -> Unit
) {
    val brand = LocalBrandColors.current
    val enabled = uiState.preferences.studyModeEnabled

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            1.dp,
            if (enabled) brand.electricGlow.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_mode_dashboard_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(9.dp)
                                .size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Study Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (enabled) {
                                "${uiState.enabledEducationalCategoriesCount} study categories prioritized"
                            } else {
                                "Strict mode • All short Reels restricted"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (enabled) brand.shieldActive else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleStudyMode,
                    modifier = Modifier.testTag("dashboard_study_mode_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenStudyMode,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("customize_study_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Filter Topics", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onPreviewMotivational,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_preview_reminder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Study Prompt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun TotalBlockedCard(
    totalBlocked: Int,
    todayBlocked: Int,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrandColors.current
    val animatedTotal by animateIntAsState(
        targetValue = totalBlocked,
        animationSpec = spring(),
        label = "total_blocked_anim"
    )

    Card(
        modifier = modifier.testTag("total_blocked_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.blockBadgeContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = brand.blockBadge,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = "Reels Blocked",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = animatedTotal.toString(),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "+$todayBlocked blocked today",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DailyUsageSummaryCard(
    usageStats: UsageStatsResult,
    onGrantUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrandColors.current

    Card(
        modifier = modifier.testTag("daily_usage_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassBottom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = "Daily Usage",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (usageStats) {
                is UsageStatsResult.Available -> {
                    val hrs = usageStats.totalMinutesToday / 60
                    val mins = usageStats.totalMinutesToday % 60
                    val formatted = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Monitored social apps today",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.shieldActive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                is UsageStatsResult.PermissionRequired -> {
                    Text(
                        text = "Inactive",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = onGrantUsageAccess,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("grant_usage_button")
                    ) {
                        Text(
                            text = "Grant Access",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyProductivityCard(
    uiState: ReelsBlockUiState,
    onLogStudyMinutes: (Int) -> Unit
) {
    val brand = LocalBrandColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_productivity_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Daily Productivity Stats",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Study focus & motivational intervention metrics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { onLogStudyMinutes(15) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("log_study_15m_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+15m Study", style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProductivityStatChip(
                    icon = Icons.Rounded.Psychology,
                    label = "Messages Shown",
                    value = uiState.totalMotivationalMessagesShown.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ProductivityStatChip(
                    icon = Icons.Rounded.School,
                    label = "Study Usage Today",
                    value = "${uiState.todayStudyMinutes}m",
                    accent = brand.shieldActive,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProductivityStatChip(
                    icon = Icons.Rounded.Shield,
                    label = "Daily Protection",
                    value = "${uiState.dailyProtectionActivityCount} actions",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                ProductivityStatChip(
                    icon = Icons.Rounded.AutoStories,
                    label = "Study Videos Kept",
                    value = "${uiState.todayEducationalAllowedCount} allowed",
                    accent = brand.shieldActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProductivityStatChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyStatisticsCard(
    weeklyChart: List<DailyChartPoint>,
    usageStats: UsageStatsResult,
    onGrantUsageAccess: () -> Unit
) {
    val brand = LocalBrandColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val studyColor = brand.shieldActive
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly Productivity Report",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Restricted Reels vs. Study-focused activity (7 days)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Legend
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Text(
                        text = "Blocked Reels",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(studyColor)
                    )
                    Text(
                        text = "Study Activity",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val maxCount = (weeklyChart.maxOfOrNull {
                maxOf(it.blockedCount, it.studyFocusUnits)
            } ?: 0).coerceAtLeast(1)

            // 7-day Compose Canvas Dual-Bar Chart
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val barCount = weeklyChart.size.coerceAtLeast(1)
                    val slotWidth = size.width / barCount
                    val barWidth = (slotWidth * 0.24f).coerceAtMost(16.dp.toPx())
                    val gap = 4.dp.toPx()
                    val maxBarHeight = size.height - 12.dp.toPx()

                    weeklyChart.forEachIndexed { index, point ->
                        val groupLeft = index * slotWidth + (slotWidth - (barWidth * 2 + gap)) / 2f
                        val secondLeft = groupLeft + barWidth + gap

                        // Tracks
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(groupLeft, 6.dp.toPx()),
                            size = Size(barWidth, maxBarHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(secondLeft, 6.dp.toPx()),
                            size = Size(barWidth, maxBarHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )

                        // Blocked bar
                        if (point.blockedCount > 0) {
                            val h1 = (maxBarHeight * (point.blockedCount.toFloat() / maxCount.toFloat()))
                                .coerceAtLeast(10.dp.toPx())
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(primaryColor, primaryColor.copy(alpha = 0.55f))
                                ),
                                topLeft = Offset(groupLeft, 6.dp.toPx() + (maxBarHeight - h1)),
                                size = Size(barWidth, h1),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }

                        // Study focus bar
                        if (point.studyFocusUnits > 0) {
                            val h2 = (maxBarHeight * (point.studyFocusUnits.toFloat() / maxCount.toFloat()))
                                .coerceAtLeast(10.dp.toPx())
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(studyColor, studyColor.copy(alpha = 0.55f))
                                ),
                                topLeft = Offset(secondLeft, 6.dp.toPx() + (maxBarHeight - h2)),
                                size = Size(barWidth, h2),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    weeklyChart.forEach { point ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${point.blockedCount}/${point.studyFocusUnits}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (point.blockedCount > 0 || point.studyFocusUnits > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = point.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Per-App Daily Usage Breakdown
            when (usageStats) {
                is UsageStatsResult.Available -> {
                    val activeApps = usageStats.perAppUsage.filter { it.minutesToday > 0 }
                    if (activeApps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Today's App Screen Time",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val maxAppMin = activeApps.maxOf { it.minutesToday }.coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activeApps.forEach { entry ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.app.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${entry.minutesToday} min",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { entry.minutesToday.toFloat() / maxAppMin.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = entry.app.accentColor,
                                        trackColor = trackColor
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No screen time recorded yet today for monitored apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is UsageStatsResult.PermissionRequired -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Grant Usage Access to display real per-app daily screen time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(onClick = onGrantUsageAccess) {
                                Text("Enable")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsSection(
    uiState: ReelsBlockUiState,
    onOpenSupportedApps: () -> Unit,
    onOpenPermissions: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onCycleTheme: () -> Unit
) {
    val brand = LocalBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Quick Settings",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickSettingTile(
                icon = Icons.Outlined.Apps,
                title = "Supported Apps",
                subtitle = "${uiState.enabledAppsCount} of ${uiState.supportedApps.size} active",
                accent = MaterialTheme.colorScheme.primary,
                onClick = onOpenSupportedApps,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_supported_apps")
            )
            QuickSettingTile(
                icon = Icons.Outlined.Security,
                title = "Permissions",
                subtitle = if (uiState.permissionStatus.isAccessibilityActive) {
                    "${uiState.readyPermissionsCount}/3 Ready"
                } else {
                    "Service Required"
                },
                accent = if (uiState.permissionStatus.isAccessibilityActive) {
                    brand.shieldActive
                } else {
                    brand.warning
                },
                onClick = onOpenPermissions,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_permissions")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val notifOn = uiState.preferences.notificationsEnabled
            QuickSettingTile(
                icon = if (notifOn) Icons.Outlined.NotificationsActive else Icons.Rounded.NotificationsOff,
                title = "Notifications",
                subtitle = if (notifOn) "Alerts Enabled" else "Alerts Muted",
                accent = if (notifOn) MaterialTheme.colorScheme.secondary else SlateMuted,
                onClick = { onToggleNotifications(!notifOn) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_notifications")
            )
            val themeLabel = when (uiState.preferences.themeMode) {
                ThemeMode.DARK -> "Dark Navy"
                ThemeMode.LIGHT -> "Light Mode"
                ThemeMode.SYSTEM -> "System Auto"
            }
            QuickSettingTile(
                icon = Icons.Outlined.Brightness4,
                title = "Appearance",
                subtitle = themeLabel,
                accent = MaterialTheme.colorScheme.primary,
                onClick = onCycleTheme,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_theme")
            )
        }
    }
}

@Composable
private fun QuickSettingTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentActivityCard(recentEvents: List<BlockEventEntity>) {
    val brand = LocalBrandColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Recent Protection Log",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (recentEvents.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "No blocked events recorded yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Once Accessibility Protection is active, blocked Reels and Shorts will appear here in real time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentEvents.take(5).forEach { event ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = brand.blockBadgeContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = brand.blockBadge,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = event.contentType,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = event.appName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = formatEventTime(event.timestampMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatEventTime(millis: Long): String {
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
}
