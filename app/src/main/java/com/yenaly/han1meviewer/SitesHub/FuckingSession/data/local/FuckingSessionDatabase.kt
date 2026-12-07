package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [FuckingSessionHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FuckingSessionDatabase : RoomDatabase() {
    abstract fun fuckingSessionHistoryDao(): FuckingSessionHistoryDao

    companion object {

        fun getInstance(context: Context): FuckingSessionDatabase =
            DatabaseEntryPoint.get(context).fuckingSessionDatabase()
    }
}
