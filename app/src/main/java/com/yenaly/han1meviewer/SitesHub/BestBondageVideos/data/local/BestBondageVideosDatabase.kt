package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [BestBondageVideosHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BestBondageVideosDatabase : RoomDatabase() {
    abstract fun bestBondageVideosHistoryDao(): BestBondageVideosHistoryDao

}
