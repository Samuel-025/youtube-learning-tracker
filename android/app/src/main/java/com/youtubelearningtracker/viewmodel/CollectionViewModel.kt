package com.youtubelearningtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.youtubelearningtracker.data.AppDatabase
import com.youtubelearningtracker.data.CollectionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)

    val allCollections = db.collectionDao().getAllCollections().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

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

    suspend fun getCollection(collectionId: String): CollectionEntity? {
        return db.collectionDao().getById(collectionId)
    }
}
