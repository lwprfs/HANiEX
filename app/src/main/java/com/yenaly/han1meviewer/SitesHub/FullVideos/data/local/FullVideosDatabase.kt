package com.yenaly.han1meviewer.SitesHub.FullVideos.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [FullVideosHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FullVideosDatabase : RoomDatabase() {
    abstract fun fullVideosHistoryDao(): FullVideosHistoryDao

}
