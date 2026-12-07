package com.yenaly.han1meviewer.SitesHub.Thotvid.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ThotvidHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ThotvidDatabase : RoomDatabase() {
    abstract fun thotvidHistoryDao(): ThotvidHistoryDao

}
