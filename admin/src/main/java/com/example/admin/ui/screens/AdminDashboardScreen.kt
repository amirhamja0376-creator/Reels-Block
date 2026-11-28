package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.admin.ui.theme.LocalBrandColors
import com.example.admin.ui.viewmodel.AdminSessionViewModel
import com.example.admin.ui.viewmodel.AdminUiState

enum class AdminNavSection(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Outlined.Dashboard),
    ALL_USERS("All Users", Icons.Outlined.Group),
    APP_TIME_CONTROL("App Time Control", Icons.Outlined.CalendarMonth),
    YOUTUBE_RESTRICTIONS("YouTube Restrictions", Icons.Outlined.OndemandVideo),
    WEBSITE_BLOCKER("Website Blocker", Icons.Outlined.Language),
    STUDY_SCHEDULE("Study Schedule", Icons.Outlined.School),
    USER_ACTIVITY("User Activity", Icons.Outlined.BarChart),
    NOTIFICATIONS("Notifications", Icons.Outlined.Notifications),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

@Composable
fun AdminDashboardScreen(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel
) {
    var activeSection by remember { mutableStateOf(AdminNavSection.DASHBOARD) }
    var selectedUserUid by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusFeedback) {
        val msg = uiState.statusFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
            Column(
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Reels Block Admin",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Hamja Edu • Verified Custom Claim (${uiState.currentEmail})",
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalBrandColors.current.shieldActive
                            )
                        }
                    }

                    IconButton(
                        onClick = viewModel::signOut,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_sign_out_icon")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out"
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminNavSection.entries.forEach { section ->
                        FilterChip(
                            selected = activeSection == section,
                            onClick = { activeSection = section },
                            leadingIcon = {
                                Icon(
                                    imageVector = section.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(section.label) },
                            modifier = Modifier.testTag("admin_tab_${section.name.lowercase()}")
                        )
                    }
                }

                when (activeSection) {
                    AdminNavSection.DASHBOARD -> AdminOverviewTab(
                        uiState = uiState,
                        onNavigateSection = { activeSection = it }
                    )
                    AdminNavSection.ALL_USERS -> AdminUsersTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        selectedUserUid = selectedUserUid,
                        onSelectUser = { selectedUserUid = it },
                        onJumpToLimitsForUser = { uid ->
                            selectedUserUid = uid
                            activeSection = AdminNavSection.APP_TIME_CONTROL
                        }
                    )
                    AdminNavSection.APP_TIME_CONTROL -> AdminLimitsCalendarTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        initialTargetUid = selectedUserUid
                    )
                    AdminNavSection.YOUTUBE_RESTRICTIONS -> AdminYouTubeRestrictionsTab(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AdminNavSection.WEBSITE_BLOCKER -> AdminWebsiteBlockerTab(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AdminNavSection.STUDY_SCHEDULE -> AdminStudyScheduleAndContentTab(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AdminNavSection.USER_ACTIVITY -> AdminActivityTab(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AdminNavSection.NOTIFICATIONS -> AdminNotificationsTab(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AdminNavSection.SETTINGS -> AdminSettingsTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onSignOut = viewModel::signOut
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    uiState: AdminUiState,
    onNavigateSection: (AdminNavSection) -> Unit
) {
    val stats = uiState.adminStats
    val brand = LocalBrandColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val emeraldColor = brand.shieldActive
    val crimsonColor = brand.blockBadge

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Total Users", stats.totalUsers.toString(), primaryColor, Modifier.weight(1f))
                StatTile("Active Users", stats.activeUsers.toString(), emeraldColor, Modifier.weight(1f))
                StatTile("Suspended", stats.suspendedUsers.toString(), crimsonColor, Modifier.weight(1f))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Restricted App Rules", stats.totalRestrictedApps.toString(), brand.warning, Modifier.weight(1f))
                StatTile("Blocked Websites", stats.totalBlockedWebsites.toString(), primaryColor, Modifier.weight(1f))
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Live Enforcement Breakdown (guidebookbd)", style = MaterialTheme.typography.titleMedium)
                    val values = listOf(
                        stats.totalUsers.toFloat(),
                        stats.activeUsers.toFloat(),
                        stats.suspendedUsers.toFloat(),
                        stats.totalRestrictedApps.toFloat(),
                        stats.totalBlockedWebsites.toFloat()
                    )
                    val maxV = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                        val barW = size.width / 8f
                        val gap = (size.width - barW * values.size) / (values.size + 1)
                        val colors = listOf(primaryColor, emeraldColor, crimsonColor, brand.warning, primaryColor)
                        values.forEachIndexed { idx, v ->
                            val x = gap + idx * (barW + gap)
                            val h = (size.height * (v / maxV)).coerceAtLeast(6.dp.toPx())
                            drawRoundRect(
                                color = colors[idx],
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf("Users", "Active", "Susp.", "Limits", "Sites").forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Admin Actions", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onNavigateSection(AdminNavSection.ALL_USERS) }) { Text("Manage Users") }
                        TextButton(onClick = { onNavigateSection(AdminNavSection.APP_TIME_CONTROL) }) { Text("App Calendar") }
                        TextButton(onClick = { onNavigateSection(AdminNavSection.NOTIFICATIONS) }) { Text("Push Alert") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
