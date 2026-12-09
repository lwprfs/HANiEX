package com.yenaly.han1meviewer.SitesHub.Balbums.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [BalbumsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BalbumsDatabase : RoomDatabase() {
    abstract fun balbumsHistoryDao(): BalbumsHistoryDao

}
