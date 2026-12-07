package com.yenaly.han1meviewer.SitesHub.HornySimp.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpDatabase
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HornySimpModule {

    @Provides
    @Singleton
    fun provideHornySimpDatabase(@ApplicationContext context: Context): HornySimpDatabase =
        Room.databaseBuilder(
            context,
            HornySimpDatabase::class.java,
            "hornysimp_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideHornySimpHistoryDao(db: HornySimpDatabase): HornySimpHistoryDao = db.hornySimpHistoryDao()
}
