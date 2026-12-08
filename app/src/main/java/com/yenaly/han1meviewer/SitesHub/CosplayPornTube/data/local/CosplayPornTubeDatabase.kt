package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CosplayPornTubeHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CosplayPornTubeDatabase : RoomDatabase() {
    abstract fun cosplayPornTubeHistoryDao(): CosplayPornTubeHistoryDao

}
