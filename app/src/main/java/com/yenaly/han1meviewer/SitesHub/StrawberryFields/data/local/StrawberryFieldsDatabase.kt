package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [StrawberryFieldsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StrawberryFieldsDatabase : RoomDatabase() {
    abstract fun strawberryFieldsHistoryDao(): StrawberryFieldsHistoryDao

}
