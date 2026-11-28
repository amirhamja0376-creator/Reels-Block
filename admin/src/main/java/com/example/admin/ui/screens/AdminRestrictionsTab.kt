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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.admin.data.BlockedWebsiteRule
import com.example.admin.data.RestrictedYouTubeChannel
import com.example.admin.ui.viewmodel.AdminSessionViewModel
import com.example.admin.ui.viewmodel.AdminUiState
import com.example.admin.util.DhakaTimeHelper

@Composable
fun AdminYouTubeRestrictionsTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel
) {
    var selectedUid by remember(uiState.allUsers) {
        mutableStateOf(uiState.allUsers.firstOrNull()?.uid.orEmpty())
    }
    var channelName by remember { mutableStateOf("") }
    var channelUrl by remember { mutableStateOf("") }
    var channelId by remember { mutableStateOf("") }

    LaunchedEffect(selectedUid) {
        if (selectedUid.isNotBlank()) viewModel.inspectUser(selectedUid)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Target User", style = MaterialTheme.typography.titleSmall)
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
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Technical Scope: Official YouTube app does not expose a channel-level block API. Channels restricted here are strictly hidden from this user's in-app Reels Block Educational Feed, while YouTube Shorts remains blocked via Accessibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Restrict YouTube Channel", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = channelName,
                        onValueChange = { channelName = it },
                        label = { Text("Channel Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = channelUrl,
                        onValueChange = { channelUrl = it },
                        label = { Text("Channel URL (e.g. youtube.com/@name)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = channelId,
                        onValueChange = { channelId = it },
                        label = { Text("Channel ID (e.g. UC...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (selectedUid.isNotBlank() && (channelName.isNotBlank() || channelUrl.isNotBlank() || channelId.isNotBlank())) {
                                viewModel.addYouTubeChannel(
                                    selectedUid,
                                    RestrictedYouTubeChannel(
                                        channelName = channelName.trim(),
                                        channelUrl = channelUrl.trim(),
                                        channelId = channelId.trim()
                                    )
                                )
                                channelName = ""; channelUrl = ""; channelId = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Restricted Channel")
                    }
                }
            }
        }

        items(uiState.selectedUserYouTube, key = { it.id }) { ch ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.channelName.ifBlank { ch.channelId }, style = MaterialTheme.typography.titleSmall)
                        Text(ch.channelUrl.ifBlank { ch.channelId }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.removeYouTubeChannel(selectedUid, ch.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Remove channel")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminWebsiteBlockerTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel
) {
    var selectedUid by remember(uiState.allUsers) {
        mutableStateOf(uiState.allUsers.firstOrNull()?.uid.orEmpty())
    }
    var domain by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("permanent") }
    var dateKey by remember { mutableStateOf(DhakaTimeHelper.todayDateKey()) }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }

    LaunchedEffect(selectedUid) {
        if (selectedUid.isNotBlank()) viewModel.inspectUser(selectedUid)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Target User", style = MaterialTheme.typography.titleSmall)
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
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add / Edit Blocked Website", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = domain,
                        onValueChange = { domain = it },
                        label = { Text("Domain (e.g. facebook.com, tiktok.com)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("permanent" to "Permanent", "date_specific" to "Date", "scheduled" to "Scheduled")
                            .forEach { (k, label) ->
                                FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(label) })
                            }
                    }
                    if (mode != "permanent") {
                        OutlinedTextField(
                            value = dateKey,
                            onValueChange = { dateKey = it },
                            label = { Text("Date (yyyy-MM-dd Dhaka)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start HH:mm") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End HH:mm") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (selectedUid.isNotBlank() && domain.isNotBlank()) {
                                viewModel.saveWebsite(
                                    selectedUid,
                                    BlockedWebsiteRule(
                                        domain = domain.trim(),
                                        mode = mode,
                                        dateKey = if (mode == "permanent") "" else dateKey.trim(),
                                        startTime = if (mode == "permanent") "" else startTime.trim(),
                                        endTime = if (mode == "permanent") "" else endTime.trim(),
                                        enabled = true
                                    )
                                )
                                domain = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Assign Blocked Website")
                    }
                }
            }
        }

        items(uiState.selectedUserWebsites, key = { it.id }) { site ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(site.domain, style = MaterialTheme.typography.titleSmall)
                        Text("${site.mode} ${site.dateKey} ${site.startTime}-${site.endTime}".trim(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.deleteWebsite(selectedUid, site.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Remove website")
                    }
                }
            }
        }
    }
}
