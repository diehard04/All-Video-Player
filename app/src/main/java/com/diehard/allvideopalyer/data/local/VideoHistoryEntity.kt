package com.diehard.allvideopalyer.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_history")
data class VideoHistoryEntity(
    @PrimaryKey val mediaStoreId: Long,
    val filePath: String,
    val bucketId: String,
    val bucketName: String,
    val title: String,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val durationMs: Long,
    val lastPlayedPositionMs: Long = 0L,
    val isWatched: Boolean = false,
    val isNewInFolder: Boolean = true,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)
