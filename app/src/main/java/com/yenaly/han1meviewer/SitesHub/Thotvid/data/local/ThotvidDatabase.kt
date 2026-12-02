package com.yenaly.han1meviewer.SitesHub.Thotvid.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ThotvidHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ThotvidDatabase : RoomDatabase() {
    abstract fun thotvidHistoryDao(): ThotvidHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ThotvidDatabase? = null

        fun getInstance(context: Context): ThotvidDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ThotvidDatabase::class.java,
                    "thotvid_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
