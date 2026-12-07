package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CosplayboobsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CosplayboobsDatabase : RoomDatabase() {
    abstract fun cosplayboobsHistoryDao(): CosplayboobsHistoryDao

}
