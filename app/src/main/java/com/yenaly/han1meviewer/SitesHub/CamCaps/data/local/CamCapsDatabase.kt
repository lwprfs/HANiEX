package com.yenaly.han1meviewer.SitesHub.CamCaps.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CamCapsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CamCapsDatabase : RoomDatabase() {
    abstract fun camCapsHistoryDao(): CamCapsHistoryDao

}
