package com.youtubelearningtracker

import android.app.Application
import com.youtubelearningtracker.data.AppDatabase
import com.youtubelearningtracker.python.PythonBridge

class YouTubeLearningTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize Room database
        AppDatabase.getDatabase(this)
        // Pre-warm Python bridge with app files dir for settings storage
        PythonBridge.getInstance(this)
    }
}
