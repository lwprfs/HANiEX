package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [StrawberryFieldsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StrawberryFieldsDatabase : RoomDatabase() {
    abstract fun strawberryFieldsHistoryDao(): StrawberryFieldsHistoryDao

    companion object {

        fun getInstance(context: Context): StrawberryFieldsDatabase =
            DatabaseEntryPoint.get(context).strawberryFieldsDatabase()
    }
}
