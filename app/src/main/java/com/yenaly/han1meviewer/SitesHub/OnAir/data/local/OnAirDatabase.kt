package com.yenaly.han1meviewer.SitesHub.OnAir.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [OnAirHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OnAirDatabase : RoomDatabase() {

    abstract fun onAirHistoryDao(): OnAirHistoryDao

    companion object {

        fun getInstance(context: Context): OnAirDatabase =
            DatabaseEntryPoint.get(context).onAirDatabase()
    }
}
