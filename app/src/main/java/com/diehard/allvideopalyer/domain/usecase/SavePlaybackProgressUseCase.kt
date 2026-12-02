package com.diehard.allvideopalyer.domain.usecase

import com.diehard.allvideopalyer.domain.repository.VideoRepository
import javax.inject.Inject

class SavePlaybackProgressUseCase @Inject constructor(private val repository: VideoRepository) {
    suspend operator fun invoke(mediaStoreId: Long, positionMs: Long) =
        repository.saveProgress(mediaStoreId, positionMs)
}
