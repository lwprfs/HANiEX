package com.yenaly.han1meviewer.SitesHub.HornySimp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [HornySimpHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HornySimpDatabase : RoomDatabase() {
    abstract fun hornySimpHistoryDao(): HornySimpHistoryDao

    companion object {

        fun getInstance(context: Context): HornySimpDatabase =
            DatabaseEntryPoint.get(context).hornySimpDatabase()
    }
}
