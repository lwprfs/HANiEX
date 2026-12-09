package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CandidShinyHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CandidShinyDatabase : RoomDatabase() {
    abstract fun candidShinyHistoryDao(): CandidShinyHistoryDao

}
