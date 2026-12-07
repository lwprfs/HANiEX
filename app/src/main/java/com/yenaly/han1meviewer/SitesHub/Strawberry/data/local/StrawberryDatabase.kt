package com.yenaly.han1meviewer.SitesHub.Strawberry.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [StrawberryHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StrawberryDatabase : RoomDatabase() {

    abstract fun strawberryHistoryDao(): StrawberryHistoryDao

}
