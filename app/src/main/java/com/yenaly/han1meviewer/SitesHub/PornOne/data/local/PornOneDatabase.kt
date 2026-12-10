package com.yenaly.han1meviewer.SitesHub.PornOne.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PornOneHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PornOneDatabase : RoomDatabase() {
    abstract fun pornOneHistoryDao(): PornOneHistoryDao

}
