package com.yenaly.han1meviewer.SitesHub.AzNude.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [AzNudeHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AzNudeDatabase : RoomDatabase() {
    abstract fun azNudeHistoryDao(): AzNudeHistoryDao

}
