package com.youtubelearningtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String = "📁",
    val videoIds: String = "",
    val createdAt: String = LocalDateTime.now().toString(),
    val updatedAt: String = LocalDateTime.now().toString()
) {
    fun videoIdList(): List<String> = videoIds.split(",").filter { it.isNotBlank() }
    fun withVideoIds(ids: List<String>) = copy(videoIds = ids.joinToString(","))
}
