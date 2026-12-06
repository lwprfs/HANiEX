package com.yenaly.han1meviewer.SitesHub.JavGuru.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [JavGuruHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavGuruDatabase : RoomDatabase() {
    abstract fun javGuruHistoryDao(): JavGuruHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: JavGuruDatabase? = null

        fun getInstance(context: Context): JavGuruDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JavGuruDatabase::class.java,
                    "javguru_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
