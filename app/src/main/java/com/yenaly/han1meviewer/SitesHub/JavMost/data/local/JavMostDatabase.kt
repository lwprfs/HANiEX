package com.yenaly.han1meviewer.SitesHub.JavMost.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [JavMostHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavMostDatabase : RoomDatabase() {
    abstract fun javMostHistoryDao(): JavMostHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: JavMostDatabase? = null

        fun getInstance(context: Context): JavMostDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JavMostDatabase::class.java,
                    "javmost_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
