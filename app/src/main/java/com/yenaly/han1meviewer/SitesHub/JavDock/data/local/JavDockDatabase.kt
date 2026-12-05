package com.yenaly.han1meviewer.SitesHub.JavDock.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [JavDockHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavDockDatabase : RoomDatabase() {
    abstract fun javDockHistoryDao(): JavDockHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: JavDockDatabase? = null

        fun getInstance(context: Context): JavDockDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JavDockDatabase::class.java,
                    "javdock_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
