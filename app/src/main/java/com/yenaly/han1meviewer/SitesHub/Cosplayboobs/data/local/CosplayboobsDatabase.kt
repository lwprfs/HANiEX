package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CosplayboobsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CosplayboobsDatabase : RoomDatabase() {
    abstract fun cosplayboobsHistoryDao(): CosplayboobsHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: CosplayboobsDatabase? = null

        fun getInstance(context: Context): CosplayboobsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CosplayboobsDatabase::class.java,
                    "cosplayboobs_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
