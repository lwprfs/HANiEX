package com.yenaly.han1meviewer.SitesHub.HornySimp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [HornySimpHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HornySimpDatabase : RoomDatabase() {
    abstract fun hornySimpHistoryDao(): HornySimpHistoryDao

}
