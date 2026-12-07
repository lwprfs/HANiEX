package com.yenaly.han1meviewer.SitesHub.PerverZija.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.local.PerverZijaDatabase
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.local.PerverZijaHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PerverZijaModule {

    @Provides
    @Singleton
    fun providePerverZijaDatabase(@ApplicationContext context: Context): PerverZijaDatabase =
        Room.databaseBuilder(
            context,
            PerverZijaDatabase::class.java,
            "perverzija_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun providePerverZijaHistoryDao(db: PerverZijaDatabase): PerverZijaHistoryDao = db.perverZijaHistoryDao()
}
