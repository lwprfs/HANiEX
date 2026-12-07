package com.yenaly.han1meviewer.SitesHub.SupJav.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [SupJavHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SupJavDatabase : RoomDatabase() {
    abstract fun supJavHistoryDao(): SupJavHistoryDao

    companion object {

        fun getInstance(context: Context): SupJavDatabase =
            DatabaseEntryPoint.get(context).supJavDatabase()
    }
}
