package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StrawberryFieldsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StrawberryFieldsDatabase : RoomDatabase() {
    abstract fun strawberryFieldsHistoryDao(): StrawberryFieldsHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: StrawberryFieldsDatabase? = null

        fun getInstance(context: Context): StrawberryFieldsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrawberryFieldsDatabase::class.java,
                    "strawberryfields_history.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
