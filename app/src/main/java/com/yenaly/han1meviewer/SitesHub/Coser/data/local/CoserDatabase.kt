package com.yenaly.han1meviewer.SitesHub.Coser.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [CoserHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CoserDatabase : RoomDatabase() {
    abstract fun coserHistoryDao(): CoserHistoryDao

    companion object {

        fun getInstance(context: Context): CoserDatabase =
            DatabaseEntryPoint.get(context).coserDatabase()
    }
}
