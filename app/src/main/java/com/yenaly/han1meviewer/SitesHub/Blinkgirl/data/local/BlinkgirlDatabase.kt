package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BlinkgirlHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BlinkgirlDatabase : RoomDatabase() {
    abstract fun blinkgirlHistoryDao(): BlinkgirlHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: BlinkgirlDatabase? = null

        fun getInstance(context: Context): BlinkgirlDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BlinkgirlDatabase::class.java,
                    "blinkgirl_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
