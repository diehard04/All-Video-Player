package com.diehard.allvideopalyer.domain.usecase

import com.diehard.allvideopalyer.domain.repository.VideoRepository
import javax.inject.Inject

class MarkFolderSeenUseCase @Inject constructor(private val repository: VideoRepository) {
    suspend operator fun invoke(folderId: String) = repository.markFolderSeen(folderId)
}
