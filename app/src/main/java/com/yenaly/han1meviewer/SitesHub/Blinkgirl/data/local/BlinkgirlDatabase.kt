package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [BlinkgirlHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BlinkgirlDatabase : RoomDatabase() {
    abstract fun blinkgirlHistoryDao(): BlinkgirlHistoryDao

    companion object {

        fun getInstance(context: Context): BlinkgirlDatabase =
            DatabaseEntryPoint.get(context).blinkgirlDatabase()
    }
}
