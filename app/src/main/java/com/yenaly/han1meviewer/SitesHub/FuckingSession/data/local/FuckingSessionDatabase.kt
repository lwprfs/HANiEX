package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [FuckingSessionHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FuckingSessionDatabase : RoomDatabase() {
    abstract fun fuckingSessionHistoryDao(): FuckingSessionHistoryDao

}
