package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalBrandColors
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ReelsBlockUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: ReelsBlockUiState,
    onBack: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onOpenStudyMode: () -> Unit,
    onOpenSupportedApps: () -> Unit,
    onOpenPermissions: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleOngoingNotification: (Boolean) -> Unit,
    onToggleBlockAlertNotification: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val brand = LocalBrandColors.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = stringResource(R.string.title_settings),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Protection Controls
                item {
                    SettingsSectionCard(title = "Protection") {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Shield,
                            title = "Enable Protection",
                            subtitle = if (uiState.permissionStatus.isAccessibilityActive) {
                                "Automatically block Reels & Shorts"
                            } else {
                                "Requires Accessibility Service to be active"
                            },
                            checked = uiState.preferences.isProtectionEnabled,
                            onCheckedChange = onToggleProtection,
                            testTag = "settings_protection_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Security,
                            title = "Strict Reels Filter",
                            subtitle = "Also exit Reels grids and preview shelves immediately",
                            checked = uiState.preferences.strictModeEnabled,
                            onCheckedChange = onToggleStrictMode,
                            testTag = "settings_strict_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsNavRow(
                            icon = Icons.Outlined.Info,
                            title = "Study Mode & Educational Filter",
                            subtitle = if (uiState.preferences.studyModeEnabled) {
                                "Active • ${uiState.enabledEducationalCategoriesCount} study categories allowed"
                            } else {
                                "Off • Blocking all short-form content"
                            },
                            subtitleColor = if (uiState.preferences.studyModeEnabled) {
                                brand.shieldActive
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            onClick = onOpenStudyMode,
                            testTag = "settings_study_mode"
                        )
                    }
                }

                // Apps & Permissions
                item {
                    SettingsSectionCard(title = "Apps & System Access") {
                        SettingsNavRow(
                            icon = Icons.Outlined.Apps,
                            title = "Supported Apps",
                            subtitle = "${uiState.enabledAppsCount} of ${uiState.supportedApps.size} apps enabled",
                            onClick = onOpenSupportedApps,
                            testTag = "settings_supported_apps"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsNavRow(
                            icon = Icons.Outlined.Security,
                            title = "Permission Management",
                            subtitle = if (uiState.permissionStatus.isAccessibilityActive) {
                                "Accessibility Active • ${uiState.readyPermissionsCount}/3 permissions ready"
                            } else {
                                "Action Required — Enable Accessibility Service"
                            },
                            subtitleColor = if (uiState.permissionStatus.isAccessibilityActive) {
                                brand.shieldActive
                            } else {
                                brand.warning
                            },
                            onClick = onOpenPermissions,
                            testTag = "settings_permissions"
                        )
                    }
                }

                // Notification Settings
                item {
                    SettingsSectionCard(title = "Notification Settings") {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Status Notifications",
                            subtitle = "Notify reliably when protection is enabled or disabled",
                            checked = uiState.preferences.notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            testTag = "settings_notifications_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Persistent Active Indicator",
                            subtitle = "Keep a low-priority status notification while protection runs",
                            checked = uiState.preferences.ongoingStatusNotification,
                            enabled = uiState.preferences.notificationsEnabled,
                            onCheckedChange = onToggleOngoingNotification,
                            testTag = "settings_ongoing_notif_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Block Event Alerts",
                            subtitle = "Show a summary alert whenever Reels Block intercepts a feed",
                            checked = uiState.preferences.blockAlertNotification,
                            enabled = uiState.preferences.notificationsEnabled,
                            onCheckedChange = onToggleBlockAlertNotification,
                            testTag = "settings_block_alert_switch"
                        )
                    }
                }

                // Appearance (Dark / Light Theme)
                item {
                    SettingsSectionCard(title = "Dark / Light Theme") {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Choose your preferred visual theme",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val options = listOf(
                                ThemeMode.DARK to "Dark",
                                ThemeMode.LIGHT to "Light",
                                ThemeMode.SYSTEM to "System"
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                options.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = uiState.preferences.themeMode == mode,
                                        onClick = { onSelectThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = options.size
                                        ),
                                        modifier = Modifier.testTag("theme_option_${mode.name.lowercase()}")
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                        }
                    }
                }

                // About & Privacy Policy
                item {
                    SettingsSectionCard(title = "Hamja Edu & Legal") {
                        SettingsNavRow(
                            icon = Icons.Outlined.Info,
                            title = "About Hamja Edu",
                            subtitle = "Reels Block v1.0 • Digital Wellbeing Mission",
                            onClick = onOpenAbout,
                            testTag = "settings_about"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsNavRow(
                            icon = Icons.Outlined.Policy,
                            title = "Privacy Policy",
                            subtitle = "100% on-device processing • Manage local data",
                            onClick = onOpenPrivacy,
                            testTag = "settings_privacy"
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.padding(bottom = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(8.dp)
                    .size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    subtitleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(8.dp)
                    .size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
