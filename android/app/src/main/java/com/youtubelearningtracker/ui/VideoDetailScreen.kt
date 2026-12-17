package com.youtubelearningtracker.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.RoundedCornersTransformation
import com.youtubelearningtracker.data.VideoEntity
import com.youtubelearningtracker.data.WatchStatus
import com.youtubelearningtracker.python.FlashcardResult
import com.youtubelearningtracker.viewmodel.VideoViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoDetailScreen(
    viewModel: VideoViewModel,
    videoId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val video = allVideos.firstOrNull { it.videoId == videoId }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showTranscript by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    var showFlashcards by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var isLoading by remember { mutableStateOf(false) }

    if (video == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val progressPercent = if (video.durationSec > 0) video.watchProgressSec.toFloat() / video.durationSec else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = video.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { viewModel.toggleFavorite(video.videoId) } }) {
                        Icon(
                            imageVector = if (video.isFavorite)
                                Icons.Filled.Favorite
                            else
                                Icons.Outlined.Favorite,
                            contentDescription = "Toggle favorite",
                            tint = if (video.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Video URL", video.url))
                        scope.launch { snackbarHostState.showSnackbar("URL copied!") }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy URL"
                        )
                    }
                    IconButton(onClick = { showExport = true }) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Export"
                        )
                    }
                    IconButton(onClick = { /* delete dialog */ }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            )

            SnackbarHost(snackbarHostState)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        // Thumbnail and header
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(video.thumbnailUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Channel and meta
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = video.channel,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(text = "•", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                                Text(
                                    text = formatDuration(video.durationSec),
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(text = "•", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                                Text(
                                    text = video.status.uppercase(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor(video.status)
                                )
                            }
                        }
                    }

                    item {
                        // Progress slider
                        if (video.durationSec > 0) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Watch Progress", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                    Text(text = "${(progressPercent * 100).toInt()}%", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = progressPercent,
                                    onValueChange = { progress = it },
                                    onValueChangeFinished = {
                                        val newSec = (progress * video.durationSec).toInt()
                                        scope.launch {
                                            val newStatus = viewModel.updateProgress(video.videoId, newSec)
                                            if (newStatus != null) {
                                                snackbarHostState.showSnackbar("Status updated to ${newStatus.uppercase()}!")
                                            }
                                        }
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickProgressButton("0%", 0f, video.durationSec, onClick = { setProgress(it, viewModel, video, snackbarHostState, scope) })
                                    QuickProgressButton("25%", 0.25f, video.durationSec, onClick = { setProgress(it, viewModel, video, snackbarHostState, scope) })
                                    QuickProgressButton("50%", 0.5f, video.durationSec, onClick = { setProgress(it, viewModel, video, snackbarHostState, scope) })
                                    QuickProgressButton("75%", 0.75f, video.durationSec, onClick = { setProgress(it, viewModel, video, snackbarHostState, scope) })
                                    QuickProgressButton("100%", 1f, video.durationSec, onClick = { setProgress(it, viewModel, video, snackbarHostState, scope) })
                                }
                            }
                        }
                    }

                    item {
                        // Action tabs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TabButton("Transcript", showTranscript, Modifier.weight(1f)) { showTranscript = !showTranscript; showSummary = false; showFlashcards = false; showNotes = false }
                            TabButton("Summary", showSummary, Modifier.weight(1f)) { showSummary = !showSummary; showTranscript = false; showFlashcards = false; showNotes = false }
                            TabButton("Flashcards", showFlashcards, Modifier.weight(1f)) { showFlashcards = !showFlashcards; showTranscript = false; showSummary = false; showNotes = false }
                            TabButton("Notes", showNotes, Modifier.weight(1f)) { showNotes = !showNotes; showTranscript = false; showSummary = false; showFlashcards = false }
                        }
                    }

                    if (showTranscript) {
                        item {
                            TranscriptSection(viewModel, video, scope, snackbarHostState)
                        }
                    }
                    if (showSummary) {
                        item {
                            SummarySection(viewModel, video, scope, snackbarHostState)
                        }
                    }
                    if (showFlashcards) {
                        item {
                            FlashcardsSection(viewModel, video, scope, snackbarHostState)
                        }
                    }
                    if (showNotes) {
                        item {
                            NotesSection(viewModel, video, scope, snackbarHostState)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier
            .padding(vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun QuickProgressButton(label: String, fraction: Float, durationSec: Int, modifier: Modifier = Modifier, onClick: (Int) -> Unit) {
    TextButton(
        onClick = { onClick((fraction * durationSec).toInt()) },
        modifier = modifier,
        colors = ButtonDefaults.textButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

fun setProgress(newSec: Int, viewModel: VideoViewModel, video: VideoEntity, snackbarHostState: SnackbarHostState, scope: CoroutineScope) {
    scope.launch {
        val newStatus = viewModel.updateProgress(video.videoId, newSec)
        if (newStatus != null) {
            snackbarHostState.showSnackbar("Status updated to ${newStatus.uppercase()}!")
        }
    }
}

@Composable
fun TranscriptSection(viewModel: VideoViewModel, video: VideoEntity, scope: CoroutineScope, snackbarHostState: SnackbarHostState) {
    var transcriptText by remember { mutableStateOf(video.transcriptText) }
    var transcriptSource by remember { mutableStateOf(video.transcriptSource) }
    var isLoading by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    isLoading = true
                    scope.launch {
                        val result = viewModel.extractTranscript(video.videoId)
                        isLoading = false
                        if (result.error != null) {
                            snackbarHostState.showSnackbar(result.error)
                            return@launch
                        }
                        transcriptText = result.text
                        transcriptSource = result.source
                        if (result.text.isNotBlank()) {
                            val updated = video.copy(
                                transcriptText = result.text,
                                transcriptSource = result.source,
                                updatedAt = kotlinx.datetime.Clock.System.now().toString()
                            )
                            viewModel.updateVideo(updated)
                            snackbarHostState.showSnackbar("Transcript loaded from ${result.source}")
                        } else {
                            snackbarHostState.showSnackbar("No transcript available")
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp)) else Text("Extract Transcript")
            }
        }

        if (transcriptText.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    contentAlignment = Alignment.TopStart
                ) {
                    BasicTextField(
                        value = transcriptText,
                        onValueChange = { transcriptText = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                        singleLine = false,
                        textStyle = TextStyle(fontSize = 14.sp)
                    )
                }
            }
        }
    }
}

@Composable
fun SummarySection(viewModel: VideoViewModel, video: VideoEntity, scope: CoroutineScope, snackbarHostState: SnackbarHostState) {
    var summaryBullets by remember { mutableStateOf(video.summaryBullets) }
    var summaryParagraph by remember { mutableStateOf(video.summaryParagraph) }
    var isLoading by remember { mutableStateOf(false) }
    var provider by remember { mutableStateOf("groq") }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (video.transcriptText.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar("No transcript available") }
                        return@Button
                    }
                    isLoading = true
                    scope.launch {
                        val apiKey = viewModel.getGroqApiKey()
                        val result = viewModel.summarize(video.transcriptText, video.title, provider, apiKey)
                        isLoading = false
                        if (result.error != null) {
                            snackbarHostState.showSnackbar(result.error)
                            return@launch
                        }
                        summaryBullets = result.bullets
                        summaryParagraph = result.paragraph
                        val updated = video.copy(
                            summaryBullets = result.bullets,
                            summaryParagraph = result.paragraph,
                            updatedAt = kotlinx.datetime.Clock.System.now().toString()
                        )
                        viewModel.updateVideo(updated)
                        snackbarHostState.showSnackbar("Summary generated!")
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp)) else Text("Generate Summary")
            }
        }

        if (summaryParagraph.isNotBlank() || summaryBullets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (summaryParagraph.isNotBlank()) {
                        Text(text = "Summary", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = summaryParagraph, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    if (summaryBullets.isNotEmpty()) {
                        Text(text = "Key Points", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        summaryBullets.forEach { bullet ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp).padding(end = 8.dp)
                                )
                                Text(text = bullet, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FlashcardsSection(viewModel: VideoViewModel, video: VideoEntity, scope: CoroutineScope, snackbarHostState: SnackbarHostState) {
    var flashcards by remember(video.videoId) {
        mutableStateOf<List<FlashcardResult>?>(
            video.flashcards.takeIf { it.isNotEmpty() }?.map {
                FlashcardResult(question = it.question, answer = it.answer, timestamp = it.timestamp)
            }
        )
    }
    var isLoading by remember { mutableStateOf(false) }
    var provider by remember { mutableStateOf("groq") }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Button(
            onClick = {
                if (video.transcriptText.isBlank()) {
                    scope.launch { snackbarHostState.showSnackbar("No transcript available") }
                    return@Button
                }
                isLoading = true
                scope.launch {
                    val apiKey = viewModel.getGroqApiKey()
                    val result = viewModel.generateFlashcards(video.transcriptText, video.title, provider, apiKey)
                    isLoading = false
                    if (result == null || result.any { it.error != null }) {
                        val err = result?.firstNotNullOfOrNull { it.error } ?: "Unknown error"
                        snackbarHostState.showSnackbar(err)
                        return@launch
                    }
                    flashcards = result
                    val updated = video.copy(
                        flashcards = result.map { com.youtubelearningtracker.data.Flashcard(it.question, it.answer, it.timestamp) },
                        updatedAt = kotlinx.datetime.Clock.System.now().toString()
                    )
                    viewModel.updateVideo(updated)
                    snackbarHostState.showSnackbar("${result.size} flashcards generated!")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp)) else Text("Generate Flashcards")
        }

        flashcards?.let { cards ->
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cards.forEach { card ->
                    FlashcardCard(card = card)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardCard(card: FlashcardResult) {
    var flipped by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { flipped = !flipped },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!flipped) {
                Text(text = "Q: ${card.question}", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Tap to reveal answer", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(text = "A: ${card.answer}", fontSize = 15.sp)
                if (card.timestamp.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "⏱ ${card.timestamp}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun NotesSection(viewModel: VideoViewModel, video: VideoEntity, scope: CoroutineScope, snackbarHostState: SnackbarHostState) {
    var autoNotes by remember { mutableStateOf(video.autoNotes) }
    var manualNotes by remember { mutableStateOf(video.manualNotes) }
    var isLoading by remember { mutableStateOf(false) }
    var provider by remember { mutableStateOf("groq") }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (video.transcriptText.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar("No transcript available") }
                        return@Button
                    }
                    isLoading = true
                    scope.launch {
                        val apiKey = viewModel.getGroqApiKey()
                        val result = viewModel.generateNotes(video.transcriptText, video.title, provider, apiKey)
                        isLoading = false
                        if (result.error != null) {
                            snackbarHostState.showSnackbar(result.error)
                            return@launch
                        }
                        autoNotes = result.notes
                        val updated = video.copy(
                            autoNotes = result.notes,
                            updatedAt = kotlinx.datetime.Clock.System.now().toString()
                        )
                        viewModel.updateVideo(updated)
                        snackbarHostState.showSnackbar("${result.notes.size} notes generated!")
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp)) else Text("Generate Notes")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Manual notes editor
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            BasicTextField(
                value = manualNotes,
                onValueChange = { manualNotes = it },
                modifier = Modifier.padding(16.dp).fillMaxWidth().heightIn(min = 150.dp),
                singleLine = false,
                textStyle = TextStyle(fontSize = 14.sp)
            )
        }

        if (autoNotes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Auto-generated Notes", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            autoNotes.forEach { note ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(text = note, modifier = Modifier.padding(12.dp), fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun statusColor(status: String): Color = when (status) {
    "watching" -> MaterialTheme.colorScheme.tertiary
    "completed" -> Color(0xFF4CAF50)
    "dropped" -> Color(0xFF9E9E9E)
    "rewatch" -> Color(0xFF9C27B0)
    else -> MaterialTheme.colorScheme.primary
}
