package com.yenaly.han1meviewer.SitesHub.XHamster.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [XHamsterHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XHamsterDatabase : RoomDatabase() {
    abstract fun xHamsterHistoryDao(): XHamsterHistoryDao

}
