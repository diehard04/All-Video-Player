package com.diehard.allvideopalyer.domain.usecase

import com.diehard.allvideopalyer.domain.model.VideoFolder
import com.diehard.allvideopalyer.domain.repository.VideoRepository
import javax.inject.Inject

class GetVideoFoldersUseCase @Inject constructor(private val repository: VideoRepository) {
    suspend operator fun invoke(): List<VideoFolder> = repository.folders()
}
