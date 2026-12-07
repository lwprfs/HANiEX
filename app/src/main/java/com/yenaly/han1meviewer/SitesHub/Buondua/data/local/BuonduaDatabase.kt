package com.yenaly.han1meviewer.SitesHub.Buondua.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [BuonduaHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BuonduaDatabase : RoomDatabase() {
    abstract fun buonduaHistoryDao(): BuonduaHistoryDao

}
