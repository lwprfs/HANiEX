package com.yenaly.han1meviewer.SitesHub.SupJav.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SupJavHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SupJavDatabase : RoomDatabase() {
    abstract fun supJavHistoryDao(): SupJavHistoryDao

}
