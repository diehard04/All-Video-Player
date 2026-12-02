package com.diehard.allvideopalyer.domain.model

data class VideoItem(
    val id: Long,
    val title: String,
    val uri: String,
    val folderId: String,
    val folderName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAddedSeconds: Long,
    val lastPlayedPositionMs: Long = 0L,
    val isWatched: Boolean = false,
    val isNewInFolder: Boolean = true
)

data class VideoFolder(
    val id: String,
    val name: String,
    val videoCount: Int,
    val newVideoCount: Int
)
