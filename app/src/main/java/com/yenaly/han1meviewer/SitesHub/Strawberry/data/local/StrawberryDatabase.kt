package com.yenaly.han1meviewer.SitesHub.Strawberry.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [StrawberryHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StrawberryDatabase : RoomDatabase() {

    abstract fun strawberryHistoryDao(): StrawberryHistoryDao

    companion object {

        fun getInstance(context: Context): StrawberryDatabase =
            DatabaseEntryPoint.get(context).strawberryDatabase()
    }
}
