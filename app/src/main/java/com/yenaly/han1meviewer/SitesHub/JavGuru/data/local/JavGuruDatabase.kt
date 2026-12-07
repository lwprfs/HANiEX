package com.yenaly.han1meviewer.SitesHub.JavGuru.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [JavGuruHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavGuruDatabase : RoomDatabase() {
    abstract fun javGuruHistoryDao(): JavGuruHistoryDao

}
