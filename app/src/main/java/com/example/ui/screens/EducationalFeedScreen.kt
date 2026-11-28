package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EducationalVideoItem
import com.example.ui.theme.LocalBrandColors
import com.example.ui.viewmodel.CloudSessionUiState

private val FEED_CATEGORIES = listOf(
    "all" to "All Topics",
    "science_tech" to "Science & Tech",
    "mathematics" to "Mathematics",
    "physics_chemistry" to "Physics & Chemistry",
    "english_learning" to "English Learning",
    "ict" to "ICT",
    "programming_coding" to "Programming",
    "general_knowledge" to "General Knowledge",
    "islamic_education" to "Islamic Education",
    "historical_facts" to "History",
    "career_guidance" to "Career Guidance",
    "competitive_exam" to "Exam Prep"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EducationalFeedScreen(
    uiState: CloudSessionUiState,
    onBack: () -> Unit,
    onToggleLike: (EducationalVideoItem) -> Unit,
    onToggleSave: (EducationalVideoItem) -> Unit
) {
    val context = LocalContext.current
    val brand = LocalBrandColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var savedOnly by remember { mutableStateOf(false) }

    val blockedChannelIdentifiers = remember(uiState.restrictedYouTubeChannels) {
        uiState.restrictedYouTubeChannels.flatMap { ch ->
            listOf(ch.channelId, ch.channelUrl, ch.channelName)
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
        }.toSet()
    }

    val visibleVideos = remember(
        uiState.educationalVideos,
        searchQuery,
        selectedCategory,
        savedOnly,
        blockedChannelIdentifiers
    ) {
        uiState.educationalVideos
            .filter { it.approved }
            .filter { video ->
                val chId = video.channelId.trim().lowercase()
                val chUrl = video.channelUrl.trim().lowercase()
                val chName = video.channelName.trim().lowercase()
                blockedChannelIdentifiers.none { blocked ->
                    (chId.isNotBlank() && chId == blocked) ||
                        (chUrl.isNotBlank() && chUrl.contains(blocked)) ||
                        (chName.isNotBlank() && chName == blocked)
                }
            }
            .filter { selectedCategory == "all" || it.category == selectedCategory }
            .filter { !savedOnly || it.savedByMe }
            .filter {
                searchQuery.isBlank() ||
                    it.title.contains(searchQuery, ignoreCase = true) ||
                    it.channelName.contains(searchQuery, ignoreCase = true)
            }
            .sortedByDescending { it.likesCount }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_edu_feed)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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
                    .widthIn(max = 820.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search approved lectures, math, coding, IELTS...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edu_feed_search")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = savedOnly,
                            onClick = { savedOnly = !savedOnly },
                            label = { Text("Saved") }
                        )
                        FEED_CATEGORIES.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedCategory == id,
                                onClick = { selectedCategory = id },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (uiState.restrictedYouTubeChannels.isNotEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "${uiState.restrictedYouTubeChannels.size} restricted YouTube channels are filtered out of this curated feed. Official YouTube app does not provide a channel-block API, so Shorts protection runs separately via Accessibility.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(visibleVideos, key = { it.id }) { video ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = brand.shieldActive.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.School, contentDescription = null, tint = brand.shieldActive, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = FEED_CATEGORIES.firstOrNull { it.first == video.category }?.second ?: video.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = brand.shieldActive
                                        )
                                    }
                                }
                                Text(
                                    text = video.durationLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = video.channelName.ifBlank { "Hamja Edu Partner" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onToggleLike(video) }) {
                                        Icon(
                                            imageVector = if (video.likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Like video",
                                            tint = if (video.likedByMe) brand.blockBadge else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("${video.likesCount}", style = MaterialTheme.typography.labelMedium)

                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(onClick = { onToggleSave(video) }) {
                                        Icon(
                                            imageVector = if (video.savedByMe) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Save video",
                                            tint = if (video.savedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${video.title} — ${video.videoURL}")
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(share, "Share Educational Video")) }
                                    }) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share video")
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    onClick = {
                                        if (video.videoURL.isNotBlank()) {
                                            val open = Intent(Intent.ACTION_VIEW, Uri.parse(video.videoURL))
                                            runCatching { context.startActivity(open) }
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                        Text("Watch", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
