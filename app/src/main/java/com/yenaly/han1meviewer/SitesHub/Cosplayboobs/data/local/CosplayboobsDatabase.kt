package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [CosplayboobsHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CosplayboobsDatabase : RoomDatabase() {
    abstract fun cosplayboobsHistoryDao(): CosplayboobsHistoryDao

    companion object {

        fun getInstance(context: Context): CosplayboobsDatabase =
            DatabaseEntryPoint.get(context).cosplayboobsDatabase()
    }
}
