package com.yenaly.han1meviewer.SitesHub.XXXTube.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [XXXTubeHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XXXTubeDatabase : RoomDatabase() {
    abstract fun xxxTubeHistoryDao(): XXXTubeHistoryDao

}
