package com.yenaly.han1meviewer.SitesHub.XXXTube.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [XXXTubeHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XXXTubeDatabase : RoomDatabase() {
    abstract fun xxxTubeHistoryDao(): XXXTubeHistoryDao

    companion object {

        fun getInstance(context: Context): XXXTubeDatabase =
            DatabaseEntryPoint.get(context).xXXTubeDatabase()
    }
}
