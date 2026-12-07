package com.yenaly.han1meviewer.SitesHub.Thotvid.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [ThotvidHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ThotvidDatabase : RoomDatabase() {
    abstract fun thotvidHistoryDao(): ThotvidHistoryDao

    companion object {

        fun getInstance(context: Context): ThotvidDatabase =
            DatabaseEntryPoint.get(context).thotvidDatabase()
    }
}
