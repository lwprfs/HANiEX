package com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [LeakGalleryHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LeakGalleryDatabase : RoomDatabase() {
    abstract fun leakgalleryHistoryDao(): LeakGalleryHistoryDao

}
