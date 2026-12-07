package com.yenaly.han1meviewer.SitesHub.Coomer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [CoomerHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CoomerDatabase : RoomDatabase() {
    abstract fun coomerHistoryDao(): CoomerHistoryDao

    companion object {

        fun getInstance(context: Context): CoomerDatabase =
            DatabaseEntryPoint.get(context).coomerDatabase()
    }
}
