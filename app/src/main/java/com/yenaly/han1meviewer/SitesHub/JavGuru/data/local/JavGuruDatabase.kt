package com.yenaly.han1meviewer.SitesHub.JavGuru.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [JavGuruHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JavGuruDatabase : RoomDatabase() {
    abstract fun javGuruHistoryDao(): JavGuruHistoryDao

    companion object {

        fun getInstance(context: Context): JavGuruDatabase =
            DatabaseEntryPoint.get(context).javGuruDatabase()
    }
}
