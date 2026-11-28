package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.StudyScheduleRule
import com.example.data.model.TrackedAppCatalog
import com.example.ui.theme.LocalBrandColors
import com.example.ui.viewmodel.CloudSessionUiState
import com.example.util.DhakaTimeHelper
import kotlin.math.max

@Composable
fun AccountSyncStatusBar(
    cloudState: CloudSessionUiState,
    onOpenProfile: () -> Unit
) {
    val brand = LocalBrandColors.current
    val profile = cloudState.userProfile
    val isSuspended = profile?.isSuspended == true || cloudState.cachedPolicy.isSuspended

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onOpenProfile)
                .testTag("dashboard_account_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        if (!profile?.photoURL.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoURL,
                                contentDescription = "User profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = profile?.name?.ifBlank { cloudState.currentEmail }
                                ?: cloudState.currentEmail.ifBlank { "Signed-In User" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isSuspended) "Account Suspended" else "Cloud Sync Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSuspended) brand.warning else brand.shieldActive
                            )
                            Text(
                                text = "• ${cloudState.cachedPolicy.studyStreakDays}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (isSuspended) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = brand.warningContainer,
                border = BorderStroke(1.dp, brand.warning.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = brand.warning
                    )
                    Text(
                        text = "Your account has been suspended by the Hamja Edu Admin. Distracting apps are strictly restricted until reinstated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AssignedAppLimitsCard(
    cloudState: CloudSessionUiState,
    onOpenPermissions: () -> Unit
) {
    val brand = LocalBrandColors.current
    val limits = cloudState.effectiveAppLimits
    val deviceUsage = cloudState.deviceUsageByApp
    val today = remember { DhakaTimeHelper.todayDateKey() }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Time Limits & Remaining",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Schedule for $today (Asia/Dhaka)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (deviceUsage.isEmpty()) {
                    TextButton(
                        onClick = onOpenPermissions,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Usage Access")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TrackedAppCatalog.targets.forEach { target ->
                    val rule = limits[target.id]
                    val usedMins = max(rule?.usedMinutes ?: 0, deviceUsage[target.id] ?: 0)
                    val isUnlimited = rule == null || rule.unlimited
                    val allowedMins = rule?.allowedMinutes ?: 0
                    val remaining = if (isUnlimited) Int.MAX_VALUE else (allowedMins - usedMins).coerceAtLeast(0)
                    val exhausted = !isUnlimited && usedMins >= allowedMins
                    val windowInfo = if (rule != null && rule.startTime.isNotBlank() && rule.endTime.isNotBlank()) {
                        " (${rule.startTime}–${rule.endTime})"
                    } else {
                        ""
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${target.displayName}$windowInfo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    isUnlimited -> "${usedMins}m used • Unlimited"
                                    exhausted -> "${usedMins}/${allowedMins}m • Limit Reached"
                                    else -> "${remaining}m left (${usedMins}/${allowedMins}m)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    exhausted -> brand.warning
                                    !isUnlimited && remaining <= 5 -> brand.warning
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        val progress = when {
                            isUnlimited -> 0.08f
                            allowedMins <= 0 -> 1f
                            else -> (usedMins.toFloat() / allowedMins.toFloat()).coerceIn(0f, 1f)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = if (exhausted) brand.warning else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudyScheduleInfoCard(
    cloudState: CloudSessionUiState,
    onSaveStudySchedule: (StudyScheduleRule) -> Unit
) {
    val brand = LocalBrandColors.current
    val today = remember { DhakaTimeHelper.todayDateKey() }
    val todaySchedule = cloudState.studySchedules[today]
    var showScheduleDialog by remember { mutableStateOf(false) }

    if (showScheduleDialog) {
        StudyScheduleEditorDialog(
            dateKey = today,
            existing = todaySchedule,
            onDismiss = { showScheduleDialog = false },
            onSave = { rule ->
                onSaveStudySchedule(rule)
                showScheduleDialog = false
            }
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.shieldActive.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = brand.shieldActive,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Date-Wise Study Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$today (Asia/Dhaka) • ${cloudState.cachedPolicy.studyStreakDays}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.shieldActive
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showScheduleDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_study_schedule_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditCalendar,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Schedule")
                }
            }

            if (todaySchedule != null && todaySchedule.enabled) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = todaySchedule.title,
                                style = MaterialTheme.typography.labelLarge
                            )
                            val windowText = if (todaySchedule.startTime.isNotBlank() && todaySchedule.endTime.isNotBlank()) {
                                "${todaySchedule.startTime} – ${todaySchedule.endTime} Dhaka"
                            } else {
                                "Active today"
                            }
                            Text(
                                text = "$windowText • Distracting apps restricted: ${if (todaySchedule.restrictAppsDuringStudy) "Yes" else "No"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "No study window scheduled yet for today. Tap Schedule or wait for an Admin assignment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CloudShortcutsAndQuoteSection(
    cloudState: CloudSessionUiState,
    onOpenEduFeed: () -> Unit,
    onOpenWebsiteBlocker: () -> Unit,
    onPreviewMotivational: () -> Unit
) {
    val brand = LocalBrandColors.current
    val remoteMessages = cloudState.motivationalMessages.filter { it.active }
    var quoteIndex by remember(remoteMessages.size) { mutableStateOf(0) }
    val activeQuote = remoteMessages.getOrNull(quoteIndex)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onOpenEduFeed)
                    .testTag("shortcut_edu_feed")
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
                            color = brand.shieldActive.copy(alpha = 0.14f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OndemandVideo,
                                contentDescription = null,
                                tint = brand.shieldActive,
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
                    Text(
                        text = "Educational Reels",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${cloudState.educationalVideos.size} curated lessons",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.shieldActive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onOpenWebsiteBlocker)
                    .testTag("shortcut_website_blocker")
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
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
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
                    Text(
                        text = "Website & YT Rules",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val vpnText = if (cloudState.isVpnRunning) {
                        "VPN On • ${cloudState.blockedWebsites.count { it.enabled }} sites"
                    } else {
                        "${cloudState.blockedWebsites.count { it.enabled }} blocked sites"
                    }
                    Text(
                        text = vpnText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cloudState.isVpnRunning) brand.shieldActive else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Hamja Edu Daily Motivation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row {
                        if (remoteMessages.size > 1) {
                            TextButton(
                                onClick = { quoteIndex = (quoteIndex + 1) % remoteMessages.size }
                            ) {
                                Text("Next")
                            }
                        }
                        TextButton(onClick = onPreviewMotivational) {
                            Text("Focus Screen")
                        }
                    }
                }
                Text(
                    text = activeQuote?.text
                        ?: "সময় নষ্ট করো না, এখন পড়াশোনায় মনোযোগ দাও। নিজের ভবিষ্যতের জন্য আজ থেকেই ফোকাস ধরে রাখো।",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!activeQuote?.supportingText.isNullOrBlank()) {
                    Text(
                        text = activeQuote!!.supportingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyScheduleEditorDialog(
    dateKey: String,
    existing: StudyScheduleRule?,
    onDismiss: () -> Unit,
    onSave: (StudyScheduleRule) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "Evening Focus Study") }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "19:00") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "21:00") }
    var restrictApps by remember { mutableStateOf(existing?.restrictAppsDuringStudy ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Study Schedule ($dateKey)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Study Session Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = restrictApps,
                        onCheckedChange = { restrictApps = it }
                    )
                    Text(
                        text = "Restrict distracting apps during this window",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        StudyScheduleRule(
                            dateKey = dateKey,
                            title = title.ifBlank { "Focused Study" },
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            goalMinutes = 60,
                            restrictAppsDuringStudy = restrictApps,
                            enabled = true
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
