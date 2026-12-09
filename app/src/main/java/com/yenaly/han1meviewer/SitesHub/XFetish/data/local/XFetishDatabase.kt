package com.yenaly.han1meviewer.SitesHub.XFetish.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [XFetishHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XFetishDatabase : RoomDatabase() {
    abstract fun xfetishHistoryDao(): XFetishHistoryDao

}
