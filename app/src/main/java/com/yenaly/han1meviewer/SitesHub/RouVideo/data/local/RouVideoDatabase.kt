package com.yenaly.han1meviewer.SitesHub.RouVideo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [RouVideoHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RouVideoDatabase : RoomDatabase() {
    abstract fun rouVideoHistoryDao(): RouVideoHistoryDao

    companion object {

        fun getInstance(context: Context): RouVideoDatabase =
            DatabaseEntryPoint.get(context).rouVideoDatabase()
    }
}
