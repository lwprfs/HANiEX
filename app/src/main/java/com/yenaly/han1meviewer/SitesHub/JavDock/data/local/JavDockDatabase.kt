package com.yenaly.han1meviewer.SitesHub.JavDock.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [JavDockHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavDockDatabase : RoomDatabase() {
    abstract fun javDockHistoryDao(): JavDockHistoryDao

    companion object {

        fun getInstance(context: Context): JavDockDatabase =
            DatabaseEntryPoint.get(context).javDockDatabase()
    }
}
