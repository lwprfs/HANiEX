package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [BlinkgirlHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BlinkgirlDatabase : RoomDatabase() {
    abstract fun blinkgirlHistoryDao(): BlinkgirlHistoryDao

}
