package com.yenaly.han1meviewer.SitesHub.Coomer.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CoomerHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CoomerDatabase : RoomDatabase() {
    abstract fun coomerHistoryDao(): CoomerHistoryDao

}
