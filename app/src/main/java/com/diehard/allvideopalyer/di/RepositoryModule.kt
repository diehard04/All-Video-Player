package com.diehard.allvideopalyer.di

import com.diehard.allvideopalyer.data.repository.VideoRepositoryImpl
import com.diehard.allvideopalyer.domain.repository.VideoRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindVideoRepository(implementation: VideoRepositoryImpl): VideoRepository
}
