package com.youtubelearningtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.transform.RoundedCornersTransformation
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.youtubelearningtracker.data.VideoEntity
import com.youtubelearningtracker.viewmodel.VideoViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun LibraryScreen(
    viewModel: VideoViewModel,
    onVideoClick: (VideoEntity) -> Unit,
    onAddClick: () -> Unit,
    onCollectionsClick: () -> Unit,
    onStudyClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val filteredVideos by viewModel.filteredVideos.observeAsState(emptyList())
    val statusFilter by viewModel.statusFilter.observeAsState(null)
    val searchQuery by viewModel.searchQuery.observeAsState("")
    val stats by viewModel.stats.observeAsState(null)
    val allVideos by viewModel.allVideos.observeAsState(emptyList())

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(com.youtubelearningtracker.R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                ),
                actions = {
                    IconButton(onClick = onAddClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Add,
                            contentDescription = stringResource(com.youtubelearningtracker.R.string.save_video)
                        )
                    }
                    IconButton(onClick = onCollectionsClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Folder,
                            contentDescription = stringResource(com.youtubelearningtracker.R.string.collections)
                        )
                    }
                    IconButton(onClick = onStudyClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.School,
                            contentDescription = stringResource(com.youtubelearningtracker.R.string.study)
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Settings,
                            contentDescription = stringResource(com.youtubelearningtracker.R.string.settings)
                        )
                    }
                }
            )

            // Search and filter bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Search field
                androidx.compose.material3.TextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(com.youtubelearningtracker.R.string.search_hint)) },
                    leadingIcon = { Icon(androidx.compose.material.icons.filled.Search, contentDescription = null) },
                    colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )

                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(top = 8.dp))

                // Status filter chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statuses = listOf(
                        null to "All",
                        "saved" to "Saved",
                        "watching" to "Watching",
                        "completed" to "Completed",
                        "dropped" to "Dropped",
                        "rewatch" to "Rewatch"
                    )
                    statuses.forEach { (value, label) ->
                        val isSelected = statusFilter == value
                        androidx.compose.material3.FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setStatusFilter(value) },
                            label = { Text(label) },
                            colors = androidx.compose.material3.FilterChipDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                }
            }

            // Stats row
            stats?.let { s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatChip("Total", s.total.toString(), MaterialTheme.colorScheme.primary)
                    StatChip("Watching", s.watching.toString(), Color(0xFFFF9800))
                    StatChip("Completed", s.completed.toString(), Color(0xFF4CAF50))
                    StatChip("Hours", String.format("%.1f", s.totalWatchHours), Color(0xFF9C27B0))
                }
            }

            // Video list
            if (filteredVideos.isEmpty()) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.VideoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(top = 16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank() || statusFilter != null) "No videos match your filters" else "No videos yet. Tap + to add one!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredVideos) { video ->
                        VideoCard(video = video, onClick = { onVideoClick(video) })
                    }
                }
            }
        }
    }
}

@Composable
fun VideoCard(video: VideoEntity, onClick: () -> Unit) {
    val progress = if (video.durationSec > 0) video.watchProgressSec.toFloat() / video.durationSec else 0f
    val statusColor = when (video.status) {
        "watching" -> MaterialTheme.colorScheme.tertiary
        "completed" -> Color(0xFF4CAF50)
        "dropped" -> Color(0xFF9E9E9E)
        "rewatch" -> Color(0xFF9C27B0)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                coil3.compose.AsyncImage(
                    model = coil3.request.ImageRequest.Builder(LocalContext.current)
                        .data(video.thumbnailUrl)
                        .crossfade(true)
                        .transformations(coil3.transform.RoundedCornersTransformation(8f))
                        .build(),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp, 68.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(start = 12.dp))

                // Title, channel, meta
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = video.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    )
                    Text(
                        text = video.channel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Status badge
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = video.status.uppercase(),
                                color = statusColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // Duration
                        Text(
                            text = formatDuration(video.durationSec),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        // Progress
                        if (video.durationSec > 0) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Favorite icon
                IconButton(onClick = { /* handled by parent */ }) {
                    Icon(
                        imageVector = if (video.isFavorite)
                            androidx.compose.material.icons.filled.Favorite
                        else
                            androidx.compose.material.icons.outlined.Favorite,
                        contentDescription = "Toggle favorite",
                        tint = if (video.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Progress bar
            if (video.durationSec > 0 && progress > 0) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, bottom = 8.dp)) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth(),
                        color = statusColor,
                        trackColor = statusColor.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

@Composable
fun StatChip(label: String, value: String, color: Color) {
    Card(
        modifier = Modifier
            .weight(1f)
            .height(64.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, fontSize = 12.sp, color = color.copy(alpha = 0.8f))
        }
    }
}

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "Live"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    else "${minutes}:${secs.toString().padStart(2, '0')}"
}
