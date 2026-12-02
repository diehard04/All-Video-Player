package com.diehard.allvideopalyer.di

import android.content.Context
import androidx.room.Room
import com.diehard.allvideopalyer.data.local.VideoDao
import com.diehard.allvideopalyer.data.local.VideoDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VideoDatabase =
        Room.databaseBuilder(context, VideoDatabase::class.java, "video_history.db").build()

    @Provides
    fun provideVideoDao(database: VideoDatabase): VideoDao = database.videoDao()
}
