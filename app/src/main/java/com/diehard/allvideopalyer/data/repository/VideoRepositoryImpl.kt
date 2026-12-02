package com.diehard.allvideopalyer.data.repository

import com.diehard.allvideopalyer.data.local.VideoDao
import com.diehard.allvideopalyer.data.local.VideoHistoryEntity
import com.diehard.allvideopalyer.data.mediastore.LocalVideoScanner
import com.diehard.allvideopalyer.domain.model.VideoFolder
import com.diehard.allvideopalyer.domain.model.VideoItem
import com.diehard.allvideopalyer.domain.repository.VideoRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class VideoRepositoryImpl @Inject constructor(
    private val dao: VideoDao,
    private val scanner: LocalVideoScanner
) : VideoRepository {
    override suspend fun refreshLibrary() = withContext(Dispatchers.IO) {
        val scanned = scanner.scan()
        dao.insertNew(scanned)
        scanned.forEach { video ->
            dao.updateScannedMetadata(
                video.mediaStoreId, video.filePath, video.bucketId, video.bucketName,
                video.title, video.sizeBytes, video.dateAddedSeconds, video.durationMs
            )
        }
        val scannedIds = scanned.map { it.mediaStoreId }
        if (scannedIds.isEmpty()) dao.deleteAll() else dao.deleteMissing(scannedIds)
    }

    override suspend fun folders(): List<VideoFolder> = withContext(Dispatchers.IO) {
        dao.getAll().groupBy { it.bucketId }.map { (id, videos) ->
            VideoFolder(id, videos.first().bucketName, videos.size, videos.count { it.isNewInFolder })
        }.sortedBy { it.name.lowercase() }
    }

    override suspend fun videos(folderId: String?): List<VideoItem> = withContext(Dispatchers.IO) {
        dao.getAll().asSequence()
            .filter { folderId == null || it.bucketId == folderId }
            .map { it.toDomain() }
            .sortedBy { it.title.lowercase() }
            .toList()
    }

    override suspend fun markFolderSeen(folderId: String) = withContext(Dispatchers.IO) { dao.markFolderSeen(folderId) }

    override suspend fun saveProgress(id: Long, positionMs: Long) = withContext(Dispatchers.IO) {
        dao.saveProgress(id, positionMs.coerceAtLeast(0L))
    }

    override suspend fun deleteRecord(id: Long) = withContext(Dispatchers.IO) { dao.deleteById(id) }

    private fun VideoHistoryEntity.toDomain() = VideoItem(
        id = mediaStoreId, title = title, uri = "content://media/external/video/media/$mediaStoreId",
        folderId = bucketId, folderName = bucketName, sizeBytes = sizeBytes,
        durationMs = durationMs, dateAddedSeconds = dateAddedSeconds,
        lastPlayedPositionMs = lastPlayedPositionMs, isWatched = isWatched,
        isNewInFolder = isNewInFolder
    )
}
