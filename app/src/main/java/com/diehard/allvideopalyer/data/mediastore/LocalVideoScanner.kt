package com.diehard.allvideopalyer.data.mediastore

import android.content.ContentResolver
import android.provider.MediaStore
import com.diehard.allvideopalyer.data.local.VideoHistoryEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalVideoScanner @Inject constructor(private val resolver: ContentResolver) {
    fun scan(): List<VideoHistoryEntity> {
        val videos = mutableListOf<VideoHistoryEntity>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED
        )
        val sort = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val cursor = resolver.query(collection, projection, null, null, sort)
            ?: throw IllegalStateException("MediaStore did not return a video cursor")
        cursor.use {
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
            val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                val bucketId = if (bucketCol >= 0) it.getString(bucketCol) else null
                val path = if (dataCol >= 0) it.getString(dataCol).orEmpty() else ""
                videos += VideoHistoryEntity(
                    mediaStoreId = id,
                    filePath = path,
                    bucketId = bucketId ?: "unknown",
                    bucketName = if (bucketNameCol >= 0) it.getString(bucketNameCol) ?: "Videos" else "Videos",
                    title = it.getString(titleCol) ?: "Video",
                    sizeBytes = it.getLong(sizeCol),
                    dateAddedSeconds = it.getLong(addedCol),
                    durationMs = it.getLong(durationCol)
                )
            }
        }
        return videos
    }
}
