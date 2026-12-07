package com.yenaly.han1meviewer.SitesHub.PerverZija.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [PerverZijaHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PerverZijaDatabase : RoomDatabase() {
    abstract fun perverZijaHistoryDao(): PerverZijaHistoryDao

    companion object {

        fun getInstance(context: Context): PerverZijaDatabase =
            DatabaseEntryPoint.get(context).perverZijaDatabase()
    }
}
