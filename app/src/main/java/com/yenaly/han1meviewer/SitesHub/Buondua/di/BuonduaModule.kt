package com.yenaly.han1meviewer.SitesHub.Buondua.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaDatabase
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BuonduaModule {

    @Provides
    @Singleton
    fun provideBuonduaDatabase(@ApplicationContext context: Context): BuonduaDatabase =
        Room.databaseBuilder(
            context,
            BuonduaDatabase::class.java,
            "buondua_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideBuonduaHistoryDao(db: BuonduaDatabase): BuonduaHistoryDao = db.buonduaHistoryDao()
}
