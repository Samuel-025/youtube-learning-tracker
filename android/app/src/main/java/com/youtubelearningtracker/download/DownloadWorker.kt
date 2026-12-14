package com.youtubelearningtracker.download

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.youtubelearningtracker.data.AppDatabase
import com.youtubelearningtracker.data.VideoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val videoId = inputData.getString("video_id") ?: return@withContext Result.failure()
        val mode = inputData.getString("mode") ?: "video_720"
        val apiKey = inputData.getString("api_key")

        val db = AppDatabase.getDatabase(applicationContext)
        val video = db.videoDao().getById(videoId) ?: return@withContext Result.failure()

        // Initialize Python if not started
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(applicationContext))
        }
        val python = Python.getInstance()

        try {
            val downloaderModule = python.getModule("core.downloader")
            val downloaderClass = downloaderModule.callAttr("Downloader")
            val downloader = downloaderClass.callAttr("__call__", applicationContext.filesDir.absolutePath + "/downloads")

            // Call the download method - matches Python signature: download(video_id: str, mode: DownloadMode = "audio")
            val localPath = downloader.callAttr("download", video.videoId, mode).toString()

            if (localPath.isNotBlank()) {
                // Update video with local path
                val updatedVideo = video.copy(
                    localPath = localPath,
                    updatedAt = Clock.System.now().toString()
                )
                db.videoDao().update(updatedVideo)
                Result.success()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            Log.e("DownloadWorker", "Download failed for $videoId", e)
            Result.failure()
        }
    }
}
