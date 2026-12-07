package com.yenaly.han1meviewer.SitesHub.Buondua.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [BuonduaHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BuonduaDatabase : RoomDatabase() {
    abstract fun buonduaHistoryDao(): BuonduaHistoryDao

    companion object {

        fun getInstance(context: Context): BuonduaDatabase =
            DatabaseEntryPoint.get(context).buonduaDatabase()
    }
}
