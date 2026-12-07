package com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [WumaobiHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WumaobiDatabase : RoomDatabase() {
    abstract fun wumaobiHistoryDao(): WumaobiHistoryDao

    companion object {

        fun getInstance(context: Context): WumaobiDatabase =
            DatabaseEntryPoint.get(context).wumaobiDatabase()
    }
}
