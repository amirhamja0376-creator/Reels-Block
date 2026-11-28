package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.admin.data.EducationalVideoItem
import com.example.admin.data.GlobalAdminSettings
import com.example.admin.data.RemoteMotivationalMessage
import com.example.admin.data.StudyScheduleRule
import com.example.admin.ui.viewmodel.AdminSessionViewModel
import com.example.admin.ui.viewmodel.AdminUiState
import com.example.admin.util.DhakaTimeHelper

@Composable
fun AdminStudyScheduleAndContentTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel
) {
    var selectedUid by remember(uiState.allUsers) {
        mutableStateOf(uiState.allUsers.firstOrNull()?.uid.orEmpty())
    }
    var schedDate by remember { mutableStateOf(DhakaTimeHelper.todayDateKey()) }
    var schedTitle by remember { mutableStateOf("Evening Focus Study") }
    var schedStart by remember { mutableStateOf("19:00") }
    var schedEnd by remember { mutableStateOf("21:00") }
    var goalMins by remember { mutableStateOf("90") }

    var msgText by remember { mutableStateOf("") }
    var msgLang by remember { mutableStateOf("bn") }

    var vidTitle by remember { mutableStateOf("") }
    var vidCat by remember { mutableStateOf("science_tech") }
    var vidChannel by remember { mutableStateOf("") }
    var vidUrl by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Assign Study Schedule (Asia/Dhaka)", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = schedDate, onValueChange = { schedDate = it }, label = { Text("Date (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schedTitle, onValueChange = { schedTitle = it }, label = { Text("Session Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = schedStart, onValueChange = { schedStart = it }, label = { Text("Start HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = schedEnd, onValueChange = { schedEnd = it }, label = { Text("End HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = goalMins, onValueChange = { goalMins = it.filter(Char::isDigit) }, label = { Text("Goal (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (selectedUid.isNotBlank()) {
                                viewModel.saveStudySchedule(
                                    selectedUid,
                                    StudyScheduleRule(
                                        dateKey = schedDate.trim(),
                                        title = schedTitle.trim(),
                                        startTime = schedStart.trim(),
                                        endTime = schedEnd.trim(),
                                        goalMinutes = goalMins.toIntOrNull() ?: 60,
                                        restrictAppsDuringStudy = true,
                                        enabled = true
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Assign Study Schedule") }
                }
            }
        }

        item { Text("Motivational Messages Manager", style = MaterialTheme.typography.titleMedium) }
        item {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = msgText, onValueChange = { msgText = it }, label = { Text("New Bengali/English Quote") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = msgLang == "bn", onClick = { msgLang = "bn" }, label = { Text("Bengali") })
                        FilterChip(selected = msgLang == "en", onClick = { msgLang = "en" }, label = { Text("English") })
                    }
                    Button(
                        onClick = {
                            if (msgText.isNotBlank()) {
                                viewModel.saveMotivationalMessage(
                                    RemoteMotivationalMessage(text = msgText.trim(), language = msgLang, active = true)
                                )
                                msgText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Motivational Message") }
                }
            }
        }

        items(uiState.motivationalMessages, key = { it.id }) { m ->
            Card(shape = MaterialTheme.shapes.small, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.text, style = MaterialTheme.typography.bodyMedium)
                        Text("Language: ${m.language.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.deleteMotivationalMessage(m.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete message")
                    }
                }
            }
        }

        item { Text("Educational Videos Approval & Manager", style = MaterialTheme.typography.titleMedium) }
        item {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = vidTitle, onValueChange = { vidTitle = it }, label = { Text("Video Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vidChannel, onValueChange = { vidChannel = it }, label = { Text("Channel Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vidUrl, onValueChange = { vidUrl = it }, label = { Text("Video URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vidCat, onValueChange = { vidCat = it }, label = { Text("Category ID (e.g. mathematics, ict)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (vidTitle.isNotBlank() && vidUrl.isNotBlank()) {
                                viewModel.saveEducationalVideo(
                                    EducationalVideoItem(
                                        title = vidTitle.trim(),
                                        category = vidCat.trim().ifBlank { "science_tech" },
                                        channelName = vidChannel.trim().ifBlank { "Hamja Edu" },
                                        videoURL = vidUrl.trim(),
                                        approved = true
                                    )
                                )
                                vidTitle = ""; vidUrl = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Approve & Add Educational Video") }
                }
            }
        }

        items(uiState.educationalVideos, key = { it.id }) { v ->
            Card(shape = MaterialTheme.shapes.small, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.title, style = MaterialTheme.typography.bodyMedium)
                        Text("${v.channelName} • ${v.category} • ${v.likesCount} likes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.deleteEducationalVideo(v.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete video")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminActivityTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel
) {
    var selectedUid by remember(uiState.allUsers) {
        mutableStateOf(uiState.allUsers.firstOrNull()?.uid.orEmpty())
    }
    LaunchedEffect(selectedUid) {
        if (selectedUid.isNotBlank()) viewModel.inspectUser(selectedUid)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.allUsers.forEach { user ->
                    FilterChip(selected = selectedUid == user.uid, onClick = { selectedUid = user.uid }, label = { Text(user.name.ifBlank { user.email }) })
                }
            }
        }
        if (uiState.selectedUserActivity.isEmpty()) {
            item {
                Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Text("No synced activity logs recorded yet for this user.", modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(uiState.selectedUserActivity, key = { it.dateKey }) { log ->
                Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(DhakaTimeHelper.formatReadableDate(log.dateKey), style = MaterialTheme.typography.titleSmall)
                        Text("Study Focus: ${log.studyMinutes}m • Blocked Events: ${log.restrictionEventsCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Apps: ${log.appUsage.entries.joinToString { "${it.key}: ${it.value}m" }.ifBlank { "No usage recorded" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNotificationsTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel
) {
    var targetUid by remember { mutableStateOf("all") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Send Push & Study Alert Notification", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = targetUid == "all", onClick = { targetUid = "all" }, label = { Text("All Users") })
                uiState.allUsers.forEach { user ->
                    FilterChip(selected = targetUid == user.uid, onClick = { targetUid = user.uid }, label = { Text(user.name.ifBlank { user.email }) })
                }
            }
        }
        item {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notification Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (title.isNotBlank() && body.isNotBlank()) {
                                viewModel.sendNotification(title, body, targetUid)
                                title = ""; body = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Queue FCM Notification") }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel,
    onSignOut: () -> Unit
) {
    val s = uiState.globalAdminSettings
    var strictDefault by remember(s.enforceStrictReelsDefault) { mutableStateOf(s.enforceStrictReelsDefault) }
    var defaultGoal by remember(s.defaultDailyGoalMinutes) { mutableStateOf(s.defaultDailyGoalMinutes.toString()) }
    var banner by remember(s.announcementBanner) { mutableStateOf(s.announcementBanner) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Global Admin Settings", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Firebase Project: guidebookbd • Admin UID: ${uiState.currentUid}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enforce Strict Reels Default", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = strictDefault, onCheckedChange = { strictDefault = it })
                    }
                    OutlinedTextField(
                        value = defaultGoal,
                        onValueChange = { defaultGoal = it.filter(Char::isDigit) },
                        label = { Text("Default Daily Target (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = banner,
                        onValueChange = { banner = it },
                        label = { Text("Global Announcement Banner") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.saveGlobalSettings(
                                GlobalAdminSettings(
                                    enforceStrictReelsDefault = strictDefault,
                                    defaultDailyGoalMinutes = defaultGoal.toIntOrNull() ?: 60,
                                    announcementBanner = banner.trim()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Global Settings") }

                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Sign Out of Admin App") }
                }
            }
        }
    }
}
