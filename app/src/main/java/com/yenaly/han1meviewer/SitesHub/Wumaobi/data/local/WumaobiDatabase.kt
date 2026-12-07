package com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [WumaobiHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WumaobiDatabase : RoomDatabase() {
    abstract fun wumaobiHistoryDao(): WumaobiHistoryDao

}
