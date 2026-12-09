package com.youtubelearningtracker.python

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PythonBridge private constructor(private val python: Python) {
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
        val extractor = python.getModule("core.transcript_extractor").callAttr("TranscriptExtractor")
        val text = extractor.callAttr("extract", videoId)
        val (transcriptText, source) = python.getModule("core.transcript_extractor").callAttr("TranscriptExtractor").callAttr("extract", videoId).toJavaArray(String::class.java)
        TranscriptResult(transcriptText, source)
    }

    suspend fun extractTranscriptFromFile(filePath: String): TranscriptResult = withContext(Dispatchers.IO) {
        val extractor = python.getModule("core.transcript_extractor").callAttr("TranscriptExtractor")
        val (text, source) = extractor.callAttr("from_file", filePath).toJavaArray(String::class.java)
        TranscriptResult(text, source)
    }

    // ---- Summarization ----
    suspend fun summarize(transcript: String, title: String, provider: String, apiKey: String): SummaryResult = withContext(Dispatchers.IO) {
        val summarizer = python.getModule("core.summarizer").callAttr("Summarizer", provider, apiKey)
        val (bullets, paragraph) = summarizer.callAttr("summarize", transcript, title).toJavaArray(List::class.java, String::class.java)
        SummaryResult(bullets, paragraph)
    }

    suspend fun answerQuestion(transcript: String, question: String, title: String, provider: String, apiKey: String): String = withContext(Dispatchers.IO) {
        val summarizer = python.getModule("core.summarizer").callAttr("Summarizer", provider, apiKey)
        summarizer.callAttr("answer_question", transcript, question, title).toString()
    }

    // ---- Flashcards ----
    suspend fun generateFlashcards(transcript: String, title: String, provider: String, apiKey: String): List<FlashcardResult> = withContext(Dispatchers.IO) {
        val generator = python.getModule("core.notes_generator").callAttr("NotesGenerator", provider, apiKey)
        val flashcards = generator.callAttr("generate_flashcards", transcript, title)
        val list = flashcards.asIterable().map { fc ->
            FlashcardResult(
                fc.getAttr("question").toString(),
                fc.getAttr("answer").toString(),
                fc.getAttr("timestamp").toString()
            )
        }.toList()
        list
    }

    // ---- Notes ----
    suspend fun generateNotes(transcript: String, title: String, provider: String, apiKey: String): NotesResult = withContext(Dispatchers.IO) {
        val generator = python.getModule("core.notes_generator").callAttr("NotesGenerator", provider, apiKey)
        val autoNotes = generator.callAttr("generate_auto_notes", transcript, title)
        val list = autoNotes.asIterable().map { it.toString() }.toList()
        NotesResult(list)
    }

    // ---- YouTube Metadata ----
    suspend fun fetchVideoMetadata(url: String): VideoMetadataResult = withContext(Dispatchers.IO) {
        val fetcher = python.getModule("core.youtube_fetcher").callAttr("YouTubeFetcher")
        val metadata = fetcher.callAttr("fetch_video_metadata", url)
        VideoMetadataResult(
            metadata.getAttr("video_id").toString(),
            metadata.getAttr("title").toString(),
            metadata.getAttr("channel").toString(),
            metadata.getAttr("thumbnail_url").toString(),
            metadata.getAttr("published_at").toString(),
            metadata.getAttr("duration").toString(),
            metadata.getAttr("duration_sec").toString().toIntOrNull() ?: 0,
            metadata.getAttr("tags").asIterable().map { it.toString() }.toList()
        )
    }

    // ---- Export ----
    suspend fun exportAnki(videos: List<String>): String = withContext(Dispatchers.IO) {
        val exporters = python.getModule("core.exporters")
        val storage = python.getModule("core.storage").callAttr("Storage")
        val videoList = videos.map { storage.callAttr("get_video", it) }.filter { it != python.getModule("builtins").getAttr("None") }
        exporters.callAttr("export_anki_csv", videoList).toString()
    }

    suspend fun exportObsidian(videos: List<String>): String = withContext(Dispatchers.IO) {
        val exporters = python.getModule("core.exporters")
        val storage = python.getModule("core.storage").callAttr("Storage")
        val videoList = videos.map { storage.callAttr("get_video", it) }.filter { it != python.getModule("builtins").getAttr("None") }
        exporters.callAttr("export_obsidian_markdown", videoList).toString()
    }

    // ---- Settings ----
    suspend fun getSetting(key: String, default: String = ""): String = withContext(Dispatchers.IO) {
        val store = python.getModule("core.settings_store").callAttr("SettingsStore")
        store.callAttr("get", key, default).toString()
    }

    suspend fun setSetting(key: String, value: String) = withContext(Dispatchers.IO) {
        val store = python.getModule("core.settings_store").callAttr("SettingsStore")
        store.callAttr("set", key, value)
    }
}

data class TranscriptResult(val text: String, val source: String)
data class SummaryResult(val bullets: List<String>, val paragraph: String)
data class FlashcardResult(val question: String, val answer: String, val timestamp: String)
data class NotesResult(val notes: List<String>)
data class VideoMetadataResult(
    val videoId: String,
    val title: String,
    val channel: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val duration: String,
    val durationSec: Int,
    val tags: List<String>
)
