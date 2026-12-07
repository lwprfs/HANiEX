package com.yenaly.han1meviewer.SitesHub.FapFolder.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [FapFolderHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FapFolderDatabase : RoomDatabase() {

    abstract fun fapFolderHistoryDao(): FapFolderHistoryDao

    companion object {

        fun getInstance(context: Context): FapFolderDatabase =
            DatabaseEntryPoint.get(context).fapFolderDatabase()
    }
}
