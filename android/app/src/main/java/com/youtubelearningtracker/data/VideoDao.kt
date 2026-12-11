package com.youtubelearningtracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(videos: List<VideoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(video: VideoEntity)

    @Update
    suspend fun update(video: VideoEntity)

    @Delete
    suspend fun delete(video: VideoEntity)

    @Query("DELETE FROM videos WHERE videoId = :videoId")
    suspend fun deleteById(videoId: String): Int

    @Query("DELETE FROM videos")
    suspend fun deleteAll()

    @Query("SELECT * FROM videos ORDER BY updatedAt DESC")
    fun getAllVideos(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE videoId = :videoId")
    suspend fun getById(videoId: String): VideoEntity?

    @Query("SELECT * FROM videos WHERE status = :status ORDER BY updatedAt DESC")
    fun getByStatus(status: String): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE title LIKE '%' || :query || '%' OR channel LIKE '%' || :query || '%' OR manualNotes LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchVideos(query: String): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE ',' || collectionIds || ',' LIKE '%,' || :collectionId || ',%' ORDER BY updatedAt DESC")
    fun getByCollection(collectionId: String): Flow<List<VideoEntity>>

    @Query("SELECT COUNT(*) FROM videos WHERE status = :status")
    suspend fun countByStatus(status: String): Int

    @Query("SELECT * FROM videos WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun getFavorites(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE dueDate IS NOT NULL AND dueDate != '' ORDER BY dueDate ASC")
    fun getWithDueDates(): Flow<List<VideoEntity>>
}
