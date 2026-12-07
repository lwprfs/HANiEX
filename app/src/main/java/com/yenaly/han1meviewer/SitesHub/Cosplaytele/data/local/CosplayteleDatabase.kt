package com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint

@Database(
    entities = [CosplayteleHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CosplayteleDatabase : RoomDatabase() {
    abstract fun cosplayteleHistoryDao(): CosplayteleHistoryDao

    companion object {

        fun getInstance(context: Context): CosplayteleDatabase =
            DatabaseEntryPoint.get(context).cosplayteleDatabase()
    }
}
