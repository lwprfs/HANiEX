package com.yenaly.han1meviewer.SitesHub.XHamster.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [XHamsterHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XHamsterDatabase : RoomDatabase() {
    abstract fun xHamsterHistoryDao(): XHamsterHistoryDao

    companion object {

        fun getInstance(context: Context): XHamsterDatabase =
            DatabaseEntryPoint.get(context).xHamsterDatabase()
    }
}
