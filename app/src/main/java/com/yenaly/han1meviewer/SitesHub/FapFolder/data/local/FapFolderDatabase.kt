package com.yenaly.han1meviewer.SitesHub.FapFolder.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [FapFolderHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FapFolderDatabase : RoomDatabase() {

    abstract fun fapFolderHistoryDao(): FapFolderHistoryDao

}
