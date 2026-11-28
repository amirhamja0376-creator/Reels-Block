package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.admin.data.AppTimeLimitRule
import com.example.admin.data.TrackedAppCatalog
import com.example.admin.ui.viewmodel.AdminSessionViewModel
import com.example.admin.ui.viewmodel.AdminUiState
import com.example.admin.util.DhakaTimeHelper

@Composable
fun AdminLimitsCalendarTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel,
    initialTargetUid: String?
) {
    var selectedUid by remember(initialTargetUid, uiState.allUsers) {
        mutableStateOf(
            initialTargetUid?.takeIf { id -> uiState.allUsers.any { it.uid == id } }
                ?: uiState.allUsers.firstOrNull()?.uid.orEmpty()
        )
    }

    val (initYear, initMonth) = remember { DhakaTimeHelper.currentYearMonthDhaka() }
    var calYear by remember { mutableStateOf(initYear) }
    var calMonth by remember { mutableStateOf(initMonth) }
    var selectedDateKey by remember { mutableStateOf(DhakaTimeHelper.todayDateKey()) }
    var scheduleScope by remember { mutableStateOf("date_specific") }

    LaunchedEffect(selectedUid) {
        if (selectedUid.isNotBlank()) {
            viewModel.inspectUser(selectedUid)
        }
    }

    val effectiveScheduleKey = when (scheduleScope) {
        "daily_default" -> "daily_default"
        "weekly" -> DhakaTimeHelper.dayOfWeekKey(selectedDateKey)
        else -> selectedDateKey
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Target User", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.allUsers.forEach { user ->
                    FilterChip(
                        selected = selectedUid == user.uid,
                        onClick = { selectedUid = user.uid },
                        label = { Text(user.name.ifBlank { user.email.substringBefore("@") }) }
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (calMonth == 0) {
                                calMonth = 11; calYear--
                            } else calMonth--
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(DhakaTimeHelper.monthTitle(calYear, calMonth), style = MaterialTheme.typography.titleMedium)
                            Text("Timezone: Asia/Dhaka", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            if (calMonth == 11) {
                                calMonth = 0; calYear++
                            } else calMonth++
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val grid = remember(calYear, calMonth) { DhakaTimeHelper.monthDaysGrid(calYear, calMonth) }
                    grid.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 0 until 7) {
                                val dateKey = week.getOrNull(i)
                                if (dateKey == null) {
                                    Box(modifier = Modifier.weight(1f).padding(6.dp))
                                } else {
                                    val isSelected = selectedDateKey == dateKey
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 2.dp)
                                            .clickable { selectedDateKey = dateKey }
                                    ) {
                                        Text(
                                            text = dateKey.takeLast(2).trimStart('0'),
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "date_specific" to "Date ($selectedDateKey)",
                            "weekly" to "Weekly",
                            "daily_default" to "Daily Default"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = scheduleScope == key,
                                onClick = { scheduleScope = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        items(TrackedAppCatalog.targets, key = { it.id }) { target ->
            val currentRule = uiState.selectedUserLimits[target.id] ?: AppTimeLimitRule(
                appId = target.id,
                displayName = target.displayName,
                unlimited = true
            )
            var allowedMinsText by remember(selectedUid, effectiveScheduleKey, currentRule.allowedMinutes) {
                mutableStateOf(if (currentRule.allowedMinutes > 0) currentRule.allowedMinutes.toString() else "30")
            }
            var unlimited by remember(selectedUid, effectiveScheduleKey, currentRule.unlimited) {
                mutableStateOf(currentRule.unlimited)
            }
            var startTime by remember(selectedUid, effectiveScheduleKey, currentRule.startTime) {
                mutableStateOf(currentRule.startTime)
            }
            var endTime by remember(selectedUid, effectiveScheduleKey, currentRule.endTime) {
                mutableStateOf(currentRule.endTime)
            }

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(target.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Today used: ${currentRule.usedMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Unlimited", style = MaterialTheme.typography.labelMedium)
                            Switch(checked = unlimited, onCheckedChange = { unlimited = it })
                        }
                    }

                    if (!unlimited) {
                        OutlinedTextField(
                            value = allowedMinsText,
                            onValueChange = { allowedMinsText = it.filter(Char::isDigit) },
                            label = { Text("Allowed Minutes") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start (HH:mm)") },
                            placeholder = { Text("08:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End (HH:mm)") },
                            placeholder = { Text("22:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (selectedUid.isNotBlank()) {
                                    viewModel.saveAppLimit(
                                        targetUid = selectedUid,
                                        scheduleKey = effectiveScheduleKey,
                                        rule = AppTimeLimitRule(
                                            appId = target.id,
                                            displayName = target.displayName,
                                            allowedMinutes = allowedMinsText.toIntOrNull() ?: 30,
                                            usedMinutes = currentRule.usedMinutes,
                                            unlimited = unlimited,
                                            limitType = if (unlimited) "unlimited" else scheduleScope,
                                            startTime = startTime.trim(),
                                            endTime = endTime.trim(),
                                            lastResetDate = selectedDateKey
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Limit")
                        }
                        OutlinedButton(
                            onClick = {
                                if (selectedUid.isNotBlank()) {
                                    viewModel.resetAppUsage(selectedUid, selectedDateKey, target.id)
                                }
                            }
                        ) {
                            Text("Reset Usage")
                        }
                    }
                }
            }
        }
    }
}
