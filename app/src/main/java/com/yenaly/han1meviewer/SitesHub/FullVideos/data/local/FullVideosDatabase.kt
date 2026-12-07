package com.yenaly.han1meviewer.SitesHub.FullVideos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [FullVideosHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FullVideosDatabase : RoomDatabase() {
    abstract fun fullVideosHistoryDao(): FullVideosHistoryDao

    companion object {

        fun getInstance(context: Context): FullVideosDatabase =
            DatabaseEntryPoint.get(context).fullVideosDatabase()
    }
}
