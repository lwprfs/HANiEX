package com.yenaly.han1meviewer.SitesHub.HornySimp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HornySimpHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HornySimpDatabase : RoomDatabase() {
    abstract fun hornySimpHistoryDao(): HornySimpHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: HornySimpDatabase? = null

        fun getInstance(context: Context): HornySimpDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HornySimpDatabase::class.java,
                    "hornysimp_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
