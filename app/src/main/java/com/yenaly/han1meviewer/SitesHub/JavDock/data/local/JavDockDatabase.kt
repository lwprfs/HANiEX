package com.yenaly.han1meviewer.SitesHub.JavDock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [JavDockHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavDockDatabase : RoomDatabase() {
    abstract fun javDockHistoryDao(): JavDockHistoryDao

}
