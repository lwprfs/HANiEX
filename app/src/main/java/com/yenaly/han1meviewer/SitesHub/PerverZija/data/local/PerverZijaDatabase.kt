package com.yenaly.han1meviewer.SitesHub.PerverZija.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PerverZijaHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PerverZijaDatabase : RoomDatabase() {
    abstract fun perverZijaHistoryDao(): PerverZijaHistoryDao

}
