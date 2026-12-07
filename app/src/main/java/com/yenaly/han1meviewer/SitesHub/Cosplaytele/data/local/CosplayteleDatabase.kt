package com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CosplayteleHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CosplayteleDatabase : RoomDatabase() {
    abstract fun cosplayteleHistoryDao(): CosplayteleHistoryDao

}
