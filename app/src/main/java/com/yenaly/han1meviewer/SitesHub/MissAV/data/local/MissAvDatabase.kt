package com.yenaly.han1meviewer.SitesHub.MissAV.data.local
import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.di.DatabaseEntryPoint
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [MissAvHistoryEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class MissAvDatabase : RoomDatabase() {
    abstract fun missAvHistoryDao(): MissAvHistoryDao

    companion object {

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE missav_watch_history ADD COLUMN playCount INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE missav_watch_history ADD COLUMN isPlayed INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE missav_watch_history ADD COLUMN lastPlayedDate INTEGER"
                )
            }
        }

        fun getInstance(context: Context): MissAvDatabase =
            DatabaseEntryPoint.get(context).missAvDatabase()
    }
}
