package com.yenaly.han1meviewer.SitesHub.PerverZija.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PerverZijaHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PerverZijaDatabase : RoomDatabase() {
    abstract fun perverZijaHistoryDao(): PerverZijaHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: PerverZijaDatabase? = null

        fun getInstance(context: Context): PerverZijaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PerverZijaDatabase::class.java,
                    "perverzija_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
