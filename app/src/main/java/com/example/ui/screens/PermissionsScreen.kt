package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalBrandColors
import com.example.ui.viewmodel.ReelsBlockUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    uiState: ReelsBlockUiState,
    onBack: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefreshPermissions: () -> Unit
) {
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    val perms = uiState.permissionStatus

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
                        text = stringResource(R.string.title_permissions),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("permissions_back")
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Reels Block only uses official Android APIs and never hides active requirements. Grant each permission below for full protection and real statistics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 1. Accessibility Service
                item {
                    PermissionItemCard(
                        icon = Icons.Outlined.AccessibilityNew,
                        title = "Accessibility Service",
                        requirementTag = "Required for Blocking",
                        isGranted = perms.isAccessibilityActive,
                        grantedLabel = "Active",
                        missingLabel = "Inactive",
                        description = "Allows Reels Block to detect when you open Instagram Reels, Facebook Reels, or YouTube Shorts and automatically navigate back. Strictly scoped to supported apps.",
                        instructions = "Tap below -> Installed apps / Downloaded services -> Reels Block Protection -> Turn ON.",
                        actionLabel = if (perms.isAccessibilityActive) "Manage Service" else "Enable Accessibility",
                        isPrimaryAction = !perms.isAccessibilityActive,
                        onAction = onOpenAccessibilitySettings,
                        testTag = "perm_accessibility_btn"
                    )
                }

                // 2. Notifications
                item {
                    PermissionItemCard(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Notifications",
                        requirementTag = "Recommended",
                        isGranted = perms.notificationsGranted,
                        grantedLabel = "Allowed",
                        missingLabel = "Disabled",
                        description = "Displays reliable notifications whenever Reels Block protection is enabled, paused, or intercepts a short-form video feed.",
                        instructions = "Allow notifications so status updates remain visible.",
                        actionLabel = if (perms.notificationsGranted) "Notification Settings" else "Allow Notifications",
                        isPrimaryAction = !perms.notificationsGranted,
                        onAction = {
                            if (!perms.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onOpenNotificationSettings()
                            }
                        },
                        testTag = "perm_notifications_btn"
                    )
                }

                // 3. Usage Access
                item {
                    PermissionItemCard(
                        icon = Icons.Outlined.BarChart,
                        title = "Usage Access",
                        requirementTag = "Optional for Screen Time",
                        isGranted = perms.usageAccessGranted,
                        grantedLabel = "Granted",
                        missingLabel = "Not Granted",
                        description = "Reads daily foreground screen time for your monitored social apps via Android UsageStatsManager so your dashboard shows real usage insights.",
                        instructions = "Tap below -> Select Reels Block -> Permit usage access.",
                        actionLabel = if (perms.usageAccessGranted) "Manage Usage Access" else "Grant Usage Access",
                        isPrimaryAction = !perms.usageAccessGranted,
                        onAction = onOpenUsageAccessSettings,
                        testTag = "perm_usage_btn"
                    )
                }

                // 4. Battery Optimization
                item {
                    PermissionItemCard(
                        icon = Icons.Outlined.BatterySaver,
                        title = "Battery Reliability",
                        requirementTag = "Optional",
                        isGranted = perms.batteryUnrestricted,
                        grantedLabel = "Unrestricted",
                        missingLabel = "Optimized",
                        description = "Reels Block is already engineered with 250ms event throttling for ultra-low battery usage. Setting battery usage to Unrestricted prevents aggressive OEM background killing.",
                        instructions = "Tap below to review Android battery optimization settings.",
                        actionLabel = "Battery Settings",
                        isPrimaryAction = false,
                        onAction = onOpenBatterySettings,
                        testTag = "perm_battery_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    requirementTag: String,
    isGranted: Boolean,
    grantedLabel: String,
    missingLabel: String,
    description: String,
    instructions: String,
    actionLabel: String,
    isPrimaryAction: Boolean,
    onAction: () -> Unit,
    testTag: String
) {
    val brand = LocalBrandColors.current
    val statusColor = if (isGranted) brand.shieldActive else brand.warning
    val statusBg = if (isGranted) brand.shieldActiveContainer else brand.warningContainer

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            1.dp,
            if (isGranted) MaterialTheme.colorScheme.outline else brand.warning.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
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
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(9.dp)
                                .size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = requirementTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isGranted) grantedLabel else missingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (isPrimaryAction) {
                Button(
                    onClick = onAction,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Text(actionLabel)
                }
            } else {
                FilledTonalButton(
                    onClick = onAction,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}
