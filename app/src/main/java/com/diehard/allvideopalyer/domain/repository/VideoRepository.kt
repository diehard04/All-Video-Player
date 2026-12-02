package com.diehard.allvideopalyer.domain.repository

import com.diehard.allvideopalyer.domain.model.VideoFolder
import com.diehard.allvideopalyer.domain.model.VideoItem

interface VideoRepository {
    suspend fun refreshLibrary()
    suspend fun folders(): List<VideoFolder>
    suspend fun videos(folderId: String? = null): List<VideoItem>
    suspend fun markFolderSeen(folderId: String)
    suspend fun saveProgress(id: Long, positionMs: Long)
    suspend fun deleteRecord(id: Long)
}
