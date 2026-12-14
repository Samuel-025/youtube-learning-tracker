package com.youtubelearningtracker.python

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class PythonBridge private constructor(private val python: Python) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        @Volatile private var INSTANCE: PythonBridge? = null

        fun getInstance(context: Context): PythonBridge {
            return INSTANCE ?: synchronized(this) {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(context))
                }
                val instance = PythonBridge(Python.getInstance())
                INSTANCE = instance
                instance
            }
        }
    }

    // ---- Transcript Extraction ----
    suspend fun extractTranscript(videoId: String): TranscriptResult = withContext(Dispatchers.IO) {
        val result = python.getModule("bridge").callAttr("extract_transcript", videoId).toString()
        json.decodeFromString<TranscriptResult>(result)
    }

    suspend fun extractTranscriptFromFile(filePath: String): TranscriptResult = withContext(Dispatchers.IO) {
        val result = python.getModule("bridge").callAttr("extract_transcript_from_file", filePath).toString()
        json.decodeFromString<TranscriptResult>(result)
    }

    // ---- Summarization ----
    suspend fun summarize(transcript: String, title: String, provider: String, apiKey: String): SummaryResult = withContext(Dispatchers.IO) {
        val result = python.getModule("bridge").callAttr("summarize", transcript, title, provider, apiKey).toString()
        json.decodeFromString<SummaryResult>(result)
    }

    // ---- Flashcards ----
    suspend fun generateFlashcards(transcript: String, title: String, provider: String, apiKey: String): List<FlashcardResult>? = withContext(Dispatchers.IO) {
        val result = python.getModule("bridge").callAttr("generate_flashcards", transcript, title, provider, apiKey).toString()
        runCatching { json.decodeFromString<List<FlashcardResult>>(result) }.getOrNull()
            ?: runCatching { json.decodeFromString<FlashcardResult>(result) }.getOrNull()?.let { listOf(it) }
    }

    // ---- Notes ----
    suspend fun generateNotes(transcript: String, title: String, provider: String, apiKey: String): NotesResult = withContext(Dispatchers.IO) {
        val result = python.getModule("bridge").callAttr("generate_notes", transcript, title, provider, apiKey).toString()
        json.decodeFromString<NotesResult>(result)
    }

    // ---- YouTube Metadata ----
    suspend fun fetchVideoMetadata(url: String): VideoMetadataResult = withContext(Dispatchers.IO) {
        val result = python.getModule("bridge").callAttr("fetch_video_metadata", url).toString()
        json.decodeFromString<VideoMetadataResult>(result)
    }

    // ---- Export ----
    suspend fun exportAnki(videoIds: List<String>): String = withContext(Dispatchers.IO) {
        python.getModule("bridge").callAttr("export_anki", videoIds).toString()
    }

    suspend fun exportObsidian(videoIds: List<String>): String = withContext(Dispatchers.IO) {
        python.getModule("bridge").callAttr("export_obsidian", videoIds).toString()
    }

    // ---- Q&A ----
    suspend fun answerQuestion(transcript: String, question: String, title: String, provider: String, apiKey: String): String = withContext(Dispatchers.IO) {
        python.getModule("bridge").callAttr("answer_question", transcript, question, title, provider, apiKey).toString()
    }

    // ---- Settings ----
    suspend fun getSetting(key: String, default: String = ""): String = withContext(Dispatchers.IO) {
        python.getModule("bridge").callAttr("get_setting", key, default).toString()
    }

    suspend fun setSetting(key: String, value: String) = withContext(Dispatchers.IO) {
        python.getModule("bridge").callAttr("set_setting", key, value)
    }
}

@kotlinx.serialization.Serializable
data class TranscriptResult(
    val text: String = "",
    val source: String = "",
    val error: String? = null
)

@kotlinx.serialization.Serializable
data class SummaryResult(
    val bullets: List<String> = emptyList(),
    val paragraph: String = "",
    val error: String? = null
)

@kotlinx.serialization.Serializable
data class FlashcardResult(
    val question: String = "",
    val answer: String = "",
    val timestamp: String = "",
    val error: String? = null
)

@kotlinx.serialization.Serializable
data class NotesResult(
    val notes: List<String> = emptyList(),
    val error: String? = null
)

@kotlinx.serialization.Serializable
data class VideoMetadataResult(
    val videoId: String = "",
    val title: String = "",
    val channel: String = "",
    val thumbnailUrl: String = "",
    val publishedAt: String = "",
    val duration: String = "",
    val durationSec: Int = 0,
    val tags: List<String> = emptyList(),
    val error: String? = null
)
