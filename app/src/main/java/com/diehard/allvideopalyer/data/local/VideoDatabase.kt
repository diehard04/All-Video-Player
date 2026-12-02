package com.diehard.allvideopalyer.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [VideoHistoryEntity::class], version = 1, exportSchema = false)
abstract class VideoDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
}
