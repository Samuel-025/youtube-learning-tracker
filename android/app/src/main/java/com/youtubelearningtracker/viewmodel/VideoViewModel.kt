package com.youtubelearningtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.youtubelearningtracker.data.AppDatabase
import com.youtubelearningtracker.data.VideoEntity
import com.youtubelearningtracker.data.WatchStatus
import com.youtubelearningtracker.python.PythonBridge
import com.youtubelearningtracker.python.FlashcardResult
import com.youtubelearningtracker.python.NotesResult
import com.youtubelearningtracker.python.SummaryResult
import com.youtubelearningtracker.python.TranscriptResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VideoViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val pythonBridge = PythonBridge.getInstance(application)

    // Filter states
    private val _statusFilter = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow<String>("")
    private val _selectedCollection = MutableStateFlow<String?>(null)
    private val _showFavoritesOnly = MutableStateFlow(false)

    val statusFilter = _statusFilter.asStateFlow()
    val searchQuery = _searchQuery.asStateFlow()
    val selectedCollection = _selectedCollection.asStateFlow()
    val showFavoritesOnly = _showFavoritesOnly.asStateFlow()

    // Video lists
    val allVideos = db.videoDao().getAllVideos().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Filtered list shown in the Library (status, search, collection, favorites)
    val videos = combine(
        allVideos, _statusFilter, _searchQuery, _selectedCollection, _showFavoritesOnly
    ) { list, status, query, collection, favOnly ->
        list.filter { v ->
            (status == null || v.status == status) &&
            (query.isBlank() || v.title.contains(query, ignoreCase = true) ||
                v.channel.contains(query, ignoreCase = true)) &&
            (collection == null || ("," + v.collectionIds + ",").contains("," + collection + ",")) &&
            (!favOnly || v.isFavorite)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Collections
    val collections = db.collectionDao().getAllCollections().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setStatusFilter(status: String?) { _statusFilter.value = status }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setSelectedCollection(collectionId: String?) { _selectedCollection.value = collectionId }
    fun setShowFavoritesOnly(show: Boolean) { _showFavoritesOnly.value = show }

    suspend fun getGroqApiKey(): String {
        val raw = pythonBridge.getSetting("groq_api_key", "")
        // bridge.get_setting returns a JSON-encoded string value
        return runCatching {
            kotlinx.serialization.json.Json.decodeFromString<String>(raw)
        }.getOrDefault(raw).trim()
    }

    suspend fun saveGroqApiKey(key: String) {
        pythonBridge.setSetting("groq_api_key", key.trim())
    }

    suspend fun addVideoFromUrl(url: String, apiKey: String?): VideoEntity {
        val metadata = pythonBridge.fetchVideoMetadata(url)
        if (metadata.error != null || metadata.videoId.isEmpty() || metadata.title.isEmpty()) {
            throw IllegalStateException(metadata.error ?: "Invalid video metadata")
        }
        val video = VideoEntity(
            videoId = metadata.videoId,
            url = metadata.videoId.let { "https://www.youtube.com/watch?v=$it" },
            title = metadata.title,
            channel = metadata.channel,
            thumbnailUrl = metadata.thumbnailUrl,
            publishedAt = metadata.publishedAt,
            duration = metadata.duration,
            durationSec = metadata.durationSec,
            tags = metadata.tags
        )
        db.videoDao().insert(video)
        return video
    }

    suspend fun updateVideo(video: VideoEntity) {
        db.videoDao().update(video.copy(updatedAt = kotlinx.datetime.Clock.System.now().toString()))
    }

    suspend fun deleteVideo(videoId: String) {
        db.videoDao().deleteById(videoId)
    }

    suspend fun deleteVideos(videoIds: List<String>) {
        videoIds.forEach { db.videoDao().deleteById(it) }
    }

    suspend fun updateProgress(videoId: String, progressSec: Int): String? {
        val video = db.videoDao().getById(videoId) ?: return null
        val newStatus = applyProgress(video, progressSec)
        val updated = video.copy(
            watchProgressSec = progressSec,
            status = newStatus ?: video.status,
            updatedAt = kotlinx.datetime.Clock.System.now().toString()
        )
        db.videoDao().update(updated)
        return newStatus
    }

    suspend fun toggleFavorite(videoId: String) {
        val video = db.videoDao().getById(videoId) ?: return
        db.videoDao().update(video.copy(isFavorite = !video.isFavorite, updatedAt = kotlinx.datetime.Clock.System.now().toString()))
    }

    suspend fun extractTranscript(videoId: String): TranscriptResult {
        return pythonBridge.extractTranscript(videoId)
    }

    suspend fun summarize(transcript: String, title: String, provider: String, apiKey: String): SummaryResult {
        return pythonBridge.summarize(transcript, title, provider, apiKey)
    }

    suspend fun generateFlashcards(transcript: String, title: String, provider: String, apiKey: String): List<FlashcardResult>? {
        return pythonBridge.generateFlashcards(transcript, title, provider, apiKey)
    }

    suspend fun generateNotes(transcript: String, title: String, provider: String, apiKey: String): NotesResult {
        return pythonBridge.generateNotes(transcript, title, provider, apiKey)
    }

    suspend fun answerQuestion(transcript: String, question: String, title: String, provider: String, apiKey: String): String {
        return pythonBridge.answerQuestion(transcript, question, title, provider, apiKey)
    }

    suspend fun exportAnki(videoIds: List<String>): String {
        return pythonBridge.exportAnki(videoIds)
    }

    suspend fun exportObsidian(videoIds: List<String>): String {
        return pythonBridge.exportObsidian(videoIds)
    }

    // Collection operations
    suspend fun createCollection(name: String, emoji: String): com.youtubelearningtracker.data.CollectionEntity {
        val collection = com.youtubelearningtracker.data.CollectionEntity(
            id = java.util.UUID.randomUUID().toString(),
            name = name,
            emoji = emoji
        )
        db.collectionDao().insert(collection)
        return collection
    }

    suspend fun updateCollection(collection: com.youtubelearningtracker.data.CollectionEntity) {
        db.collectionDao().update(collection.copy(updatedAt = kotlinx.datetime.Clock.System.now().toString()))
    }

    suspend fun deleteCollection(collectionId: String) {
        db.collectionDao().deleteById(collectionId)
    }

    suspend fun addVideoToCollection(videoId: String, collectionId: String) {
        val video = db.videoDao().getById(videoId) ?: return
        val collection = db.collectionDao().getById(collectionId) ?: return
        val videoIds = video.collectionIds.split(",").filter { it.isNotBlank() }.toMutableSet()
        videoIds.add(collectionId)
        db.videoDao().update(video.copy(collectionIds = videoIds.joinToString(","), updatedAt = kotlinx.datetime.Clock.System.now().toString()))
        val collVideoIds = collection.videoIdList().toMutableSet()
        collVideoIds.add(videoId)
        db.collectionDao().update(collection.withVideoIds(collVideoIds.toList()))
    }

    suspend fun removeVideoFromCollection(videoId: String, collectionId: String) {
        val video = db.videoDao().getById(videoId) ?: return
        val collection = db.collectionDao().getById(collectionId) ?: return
        val videoIds = video.collectionIds.split(",").filter { it.isNotBlank() }.toMutableSet()
        videoIds.remove(collectionId)
        db.videoDao().update(video.copy(collectionIds = videoIds.joinToString(","), updatedAt = kotlinx.datetime.Clock.System.now().toString()))
        val collVideoIds = collection.videoIdList().toMutableSet()
        collVideoIds.remove(videoId)
        db.collectionDao().update(collection.withVideoIds(collVideoIds.toList()))
    }

    private fun applyProgress(video: VideoEntity, newSec: Int): String? {
        if (newSec >= video.durationSec && video.durationSec > 0) {
            if (video.status != WatchStatus.COMPLETED.value) {
                return WatchStatus.COMPLETED.value
            }
        } else if (newSec > 0) {
            if (video.status == WatchStatus.SAVED.value || video.status == WatchStatus.COMPLETED.value) {
                return WatchStatus.WATCHING.value
            }
        } else if (newSec == 0) {
            if (video.status == WatchStatus.COMPLETED.value || video.status == WatchStatus.WATCHING.value) {
                return WatchStatus.SAVED.value
            }
        }
        return null
    }
}
