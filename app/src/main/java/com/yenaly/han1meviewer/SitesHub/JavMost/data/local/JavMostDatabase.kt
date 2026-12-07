package com.yenaly.han1meviewer.SitesHub.JavMost.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [JavMostHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavMostDatabase : RoomDatabase() {
    abstract fun javMostHistoryDao(): JavMostHistoryDao

    companion object {

        fun getInstance(context: Context): JavMostDatabase =
            DatabaseEntryPoint.get(context).javMostDatabase()
    }
}
