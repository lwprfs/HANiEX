package com.yenaly.han1meviewer.SitesHub.OnAir.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [OnAirHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OnAirDatabase : RoomDatabase() {

    abstract fun onAirHistoryDao(): OnAirHistoryDao

}
