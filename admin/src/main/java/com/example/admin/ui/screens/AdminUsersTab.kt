package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.admin.data.FirebaseUserProfile
import com.example.admin.ui.theme.LocalBrandColors
import com.example.admin.ui.viewmodel.AdminSessionViewModel
import com.example.admin.ui.viewmodel.AdminUiState
import com.example.admin.util.DhakaTimeHelper

@Composable
fun AdminUsersTab(
    uiState: AdminUiState,
    viewModel: AdminSessionViewModel,
    selectedUserUid: String?,
    onSelectUser: (String?) -> Unit,
    onJumpToLimitsForUser: (String) -> Unit
) {
    val brand = LocalBrandColors.current
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("all") }

    val selectedUser = remember(uiState.allUsers, selectedUserUid) {
        uiState.allUsers.firstOrNull { it.uid == selectedUserUid }
    }

    if (selectedUser != null) {
        LaunchedEffect(selectedUser.uid) {
            viewModel.inspectUser(selectedUser.uid)
        }
        AdminIndividualUserScreen(
            user = selectedUser,
            uiState = uiState,
            onBack = { onSelectUser(null) },
            onUpdateStatus = { status -> viewModel.updateUserStatus(selectedUser.uid, status) },
            onEditLimits = { onJumpToLimitsForUser(selectedUser.uid) },
            onResetUsage = { appId ->
                viewModel.resetAppUsage(selectedUser.uid, DhakaTimeHelper.todayDateKey(), appId)
            }
        )
        return
    }

    val filteredUsers = remember(uiState.allUsers, search, filterStatus) {
        uiState.allUsers.filter { user ->
            val matchesFilter = when (filterStatus) {
                "active" -> !user.isSuspended
                "suspended" -> user.isSuspended
                else -> true
            }
            val matchesQuery = search.isBlank() ||
                user.name.contains(search, ignoreCase = true) ||
                user.email.contains(search, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search users by name or email...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All (${uiState.allUsers.size})", "active" to "Active", "suspended" to "Suspended")
                    .forEach { (key, label) ->
                        FilterChip(
                            selected = filterStatus == key,
                            onClick = { filterStatus = key },
                            label = { Text(label) }
                        )
                    }
            }
        }

        items(filteredUsers, key = { it.uid }) { user ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectUser(user.uid) }
                    .testTag("admin_user_card_${user.uid}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                    ) {
                        if (user.photoURL.isNotBlank()) {
                            AsyncImage(
                                model = user.photoURL,
                                contentDescription = user.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name.ifBlank { "Unnamed User" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "UID: ${user.uid.take(10)}... • ${user.role}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val pillColor = if (user.isSuspended) brand.blockBadge else brand.shieldActive
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = pillColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (user.isSuspended) "Suspended" else "Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = pillColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminIndividualUserScreen(
    user: FirebaseUserProfile,
    uiState: AdminUiState,
    onBack: () -> Unit,
    onUpdateStatus: (String) -> Unit,
    onEditLimits: () -> Unit,
    onResetUsage: (String) -> Unit
) {
    val brand = LocalBrandColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to users")
                }
                Text("User Management", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(user.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text("UID: ${user.uid}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Registered: ${DhakaTimeHelper.formatDateTimeDhaka(user.createdAt)}", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${user.status.uppercase()} • Role: ${user.role.uppercase()}", style = MaterialTheme.typography.labelMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (user.isSuspended) {
                            Button(
                                onClick = { onUpdateStatus("active") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore Account")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onUpdateStatus("suspended") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.blockBadge),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Suspend")
                            }
                        }

                        Button(onClick = onEditLimits, modifier = Modifier.weight(1f)) {
                            Text("Edit Limits")
                        }
                    }
                }
            }
        }

        item {
            Text("Assigned App Limits (Today Dhaka)", style = MaterialTheme.typography.titleMedium)
        }

        items(uiState.selectedUserLimits.values.toList(), key = { it.appId }) { rule ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(rule.displayName, style = MaterialTheme.typography.titleSmall)
                        val limitLabel = if (rule.unlimited) "Unlimited" else "${rule.usedMinutes}/${rule.allowedMinutes}m"
                        Text("$limitLabel (${rule.limitType})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onResetUsage(rule.appId) }) {
                        Text("Reset Usage")
                    }
                }
            }
        }

        item {
            Text(
                text = "Blocked Websites (${uiState.selectedUserWebsites.size}) • YouTube Channels (${uiState.selectedUserYouTube.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (uiState.selectedUserActivity.isNotEmpty()) {
            item { Text("Recent Activity Logs", style = MaterialTheme.typography.titleMedium) }
            items(uiState.selectedUserActivity.take(7), key = { it.dateKey }) { log ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(DhakaTimeHelper.formatReadableDate(log.dateKey), style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Study: ${log.studyMinutes}m • Restrictions: ${log.restrictionEventsCount} • App usage: ${log.appUsage.entries.joinToString { "${it.key}:${it.value}m" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
