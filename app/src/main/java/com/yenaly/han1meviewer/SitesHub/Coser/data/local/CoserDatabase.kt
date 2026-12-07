package com.yenaly.han1meviewer.SitesHub.Coser.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CoserHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CoserDatabase : RoomDatabase() {
    abstract fun coserHistoryDao(): CoserHistoryDao

}
