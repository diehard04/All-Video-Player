package com.diehard.allvideopalyer.domain.usecase

import com.diehard.allvideopalyer.domain.model.VideoItem
import com.diehard.allvideopalyer.domain.repository.VideoRepository
import javax.inject.Inject

class GetVideosByFolderUseCase @Inject constructor(private val repository: VideoRepository) {
    suspend operator fun invoke(folderId: String? = null): List<VideoItem> = repository.videos(folderId)
}
