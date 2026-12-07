package com.yenaly.han1meviewer.SitesHub.MissAV.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvDatabase
import com.yenaly.han1meviewer.SitesHub.MissAV.data.local.MissAvHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MissAVModule {

    @Provides
    @Singleton
    fun provideMissAvDatabase(@ApplicationContext context: Context): MissAvDatabase =
        Room.databaseBuilder(
            context,
            MissAvDatabase::class.java,
            "missav_history.db",
        )
            .addMigrations(MissAvDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideMissAvHistoryDao(db: MissAvDatabase): MissAvHistoryDao = db.missAvHistoryDao()
}
