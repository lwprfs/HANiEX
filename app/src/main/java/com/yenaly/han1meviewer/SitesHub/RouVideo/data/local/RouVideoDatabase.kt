package com.yenaly.han1meviewer.SitesHub.RouVideo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RouVideoHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RouVideoDatabase : RoomDatabase() {
    abstract fun rouVideoHistoryDao(): RouVideoHistoryDao

}
