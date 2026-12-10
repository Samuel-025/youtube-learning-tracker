package com.youtubelearningtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.youtubelearningtracker.data.AppDatabase
import com.youtubelearningtracker.data.VideoEntity
import com.youtubelearningtracker.data.WatchStatus
import com.youtubelearningtracker.python.PythonBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asLiveData
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class VideoViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val pythonBridge = PythonBridge.getInstance(application)

    // Filter states
    private val _statusFilter = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow<String>("")
    private val _selectedCollection = MutableStateFlow<String?>(null)
    private val _showFavoritesOnly = MutableStateFlow(false)

    val statusFilter: LiveData<String?> = _statusFilter.asLiveData()
    val searchQuery: LiveData<String> = _searchQuery.asLiveData()
    val selectedCollection: LiveData<String?> = _selectedCollection.asLiveData()
    val showFavoritesOnly: LiveData<Boolean> = _showFavoritesOnly.asLiveData()

    // Video lists
    val allVideos = db.videoDao().getAllVideos().asLiveData()
    val favorites = db.videoDao().getFavorites().asLiveData()
    val videosWithDueDates = db.videoDao().getWithDueDates().asLiveData()

    // Filtered videos combining all filters
    val filteredVideos = combine(
        allVideos,
        _statusFilter.distinctUntilChanged(),
        _searchQuery.distinctUntilChanged(),
        _selectedCollection.distinctUntilChanged(),
        _showFavoritesOnly.distinctUntilChanged()
    ) { videos, status, query, collection, favoritesOnly ->
        videos.filter { video ->
            val statusMatch = status == null || video.status == status
            val queryMatch = query.isBlank() ||
                    video.title.contains(query, true) ||
                    video.channel.contains(query, true) ||
                    video.manualNotes.contains(query, true) ||
                    video.tags.any { it.contains(query, true) } ||
                    video.summaryParagraph.contains(query, true) ||
                    video.summaryBullets.any { it.contains(query, true) } ||
                    video.autoNotes.any { it.contains(query, true) }
            val collectionMatch = collection == null || video.collectionIds.contains(collection)
            val favoriteMatch = !favoritesOnly || video.isFavorite
            statusMatch && queryMatch && collectionMatch && favoriteMatch
        }
    }.distinctUntilChanged().asLiveData()

    // Stats
    val stats = combine(allVideos) { videos ->
        VideoStats(
            total = videos.size,
            saved = videos.count { it.status == WatchStatus.SAVED.value },
            watching = videos.count { it.status == WatchStatus.WATCHING.value },
            completed = videos.count { it.status == WatchStatus.COMPLETED.value },
            dropped = videos.count { it.status == WatchStatus.DROPPED.value },
            rewatch = videos.count { it.status == WatchStatus.REWATCH.value },
            totalWatchHours = videos.sumOf { it.watchProgressSec } / 3600.0,
            favoriteCount = videos.count { it.isFavorite }
        )
    }.asLiveData()

    // Collections
    val collections = db.collectionDao().getAllCollections().asLiveData()

    fun setStatusFilter(status: String?) { _statusFilter.value = status }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setSelectedCollection(collectionId: String?) { _selectedCollection.value = collectionId }
    fun setShowFavoritesOnly(show: Boolean) { _showFavoritesOnly.value = show }

    suspend fun addVideoFromUrl(url: String, apiKey: String?): VideoEntity {
        val metadata = pythonBridge.fetchVideoMetadata(url)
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

    suspend fun extractTranscript(videoId: String): PythonBridge.TranscriptResult {
        return pythonBridge.extractTranscript(videoId)
    }

    suspend fun summarize(transcript: String, title: String, provider: String, apiKey: String): PythonBridge.SummaryResult {
        return pythonBridge.summarize(transcript, title, provider, apiKey)
    }

    suspend fun generateFlashcards(transcript: String, title: String, provider: String, apiKey: String): List<PythonBridge.FlashcardResult> {
        return pythonBridge.generateFlashcards(transcript, title, provider, apiKey)
    }

    suspend fun generateNotes(transcript: String, title: String, provider: String, apiKey: String): PythonBridge.NotesResult {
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
    suspend fun createCollection(name: String, emoji: String): CollectionEntity {
        val collection = CollectionEntity(
            id = java.util.UUID.randomUUID().toString(),
            name = name,
            emoji = emoji
        )
        db.collectionDao().insert(collection)
        return collection
    }

    suspend fun updateCollection(collection: CollectionEntity) {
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
        val celebration: String? = null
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
        // Never auto-transition DROPPED or REWATCH on partial progress
        return celebration
    }
}

data class VideoStats(
    val total: Int,
    val saved: Int,
    val watching: Int,
    val completed: Int,
    val dropped: Int,
    val rewatch: Int,
    val totalWatchHours: Double,
    val favoriteCount: Int
)
