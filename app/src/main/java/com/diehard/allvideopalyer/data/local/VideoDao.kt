package com.diehard.allvideopalyer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM video_history ORDER BY title COLLATE NOCASE")
    fun observeVideos(): Flow<List<VideoHistoryEntity>>

    @Query("SELECT * FROM video_history")
    suspend fun getAll(): List<VideoHistoryEntity>

    @Query("SELECT * FROM video_history WHERE mediaStoreId = :id LIMIT 1")
    suspend fun getById(id: Long): VideoHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(videos: List<VideoHistoryEntity>)

    @Query("""UPDATE video_history SET filePath=:path, bucketId=:bucketId, bucketName=:bucketName,
        title=:title, sizeBytes=:size, dateAddedSeconds=:dateAdded, durationMs=:duration
        WHERE mediaStoreId=:id""")
    suspend fun updateScannedMetadata(
        id: Long, path: String, bucketId: String, bucketName: String,
        title: String, size: Long, dateAdded: Long, duration: Long
    )

    @Query("""UPDATE video_history SET lastPlayedPositionMs=:position,
        isWatched=CASE WHEN durationMs > 0 AND :position >= durationMs * 0.9 THEN 1 ELSE isWatched END,
        lastUpdatedTimestamp=:updated WHERE mediaStoreId=:id""")
    suspend fun saveProgress(id: Long, position: Long, updated: Long = System.currentTimeMillis())

    @Query("UPDATE video_history SET isNewInFolder=0 WHERE bucketId=:bucketId")
    suspend fun markFolderSeen(bucketId: String)

    @Query("DELETE FROM video_history WHERE mediaStoreId=:id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM video_history WHERE mediaStoreId NOT IN (:ids)")
    suspend fun deleteMissing(ids: List<Long>)

    @Query("DELETE FROM video_history")
    suspend fun deleteAll()
}
