package com.youtubelearningtracker.data.converters

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: String?): List<String> {
        return value?.let { json.decodeFromString<List<String>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toStringList(list: List<String>?): String {
        return list?.let { json.encodeToString(it) } ?: "[]"
    }

    @TypeConverter
    fun fromFlashcardList(value: String?): List<com.youtubelearningtracker.data.Flashcard> {
        return value?.let { json.decodeFromString<List<com.youtubelearningtracker.data.Flashcard>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toFlashcardList(list: List<com.youtubelearningtracker.data.Flashcard>?): String {
        return list?.let { json.encodeToString(it) } ?: "[]"
    }
}
