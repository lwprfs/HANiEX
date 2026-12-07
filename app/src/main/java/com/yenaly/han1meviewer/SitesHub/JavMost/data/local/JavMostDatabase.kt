package com.yenaly.han1meviewer.SitesHub.JavMost.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [JavMostHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavMostDatabase : RoomDatabase() {
    abstract fun javMostHistoryDao(): JavMostHistoryDao

}
