package com.diehard.allvideopalyer.domain.usecase

import com.diehard.allvideopalyer.domain.repository.VideoRepository
import javax.inject.Inject

class RefreshLibraryUseCase @Inject constructor(private val repository: VideoRepository) {
    suspend operator fun invoke() = repository.refreshLibrary()
}
