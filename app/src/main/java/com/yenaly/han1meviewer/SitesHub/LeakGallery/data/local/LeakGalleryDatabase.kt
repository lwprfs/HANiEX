package com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [LeakGalleryHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LeakGalleryDatabase : RoomDatabase() {
    abstract fun leakgalleryHistoryDao(): LeakGalleryHistoryDao

    companion object {

        fun getInstance(context: Context): LeakGalleryDatabase =
            DatabaseEntryPoint.get(context).leakGalleryDatabase()
    }
}
