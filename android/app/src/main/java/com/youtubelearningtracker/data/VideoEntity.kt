package com.youtubelearningtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.youtubelearningtracker.data.converters.Converters
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val videoId: String,
    val url: String,
    val title: String,
    val channel: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val duration: String,
    val durationSec: Int = 0,
    val status: String = "saved",
    val transcriptText: String = "",
    val transcriptSource: String = "",
    val summaryParagraph: String = "",
    @TypeConverters(Converters::class) val summaryBullets: List<String> = emptyList(),
    val manualNotes: String = "",
    @TypeConverters(Converters::class) val autoNotes: List<String> = emptyList(),
    @TypeConverters(Converters::class) val tags: List<String> = emptyList(),
    val watchProgressSec: Int = 0,
    val rating: Int = 0,
    val dueDate: String? = null,
    val addedAt: String = LocalDateTime.now().toString(),
    val updatedAt: String = LocalDateTime.now().toString(),
    @TypeConverters(Converters::class) val flashcards: List<Flashcard> = emptyList(),
    val collectionIds: String = "",
    val isFavorite: Boolean = false,
    val localPath: String = "",
)

@Serializable
data class Flashcard(
    val question: String,
    val answer: String,
    val timestamp: String = ""
)

enum class WatchStatus(val value: String) {
    SAVED("saved"),
    WATCHING("watching"),
    COMPLETED("completed"),
    DROPPED("dropped"),
    REWATCH("rewatch")
}
