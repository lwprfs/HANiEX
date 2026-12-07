package com.yenaly.han1meviewer.SitesHub.JavGuru.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruDatabase
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.local.JavGuruHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object JavGuruModule {

    @Provides
    @Singleton
    fun provideJavGuruDatabase(@ApplicationContext context: Context): JavGuruDatabase =
        Room.databaseBuilder(
            context,
            JavGuruDatabase::class.java,
            "javguru_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideJavGuruHistoryDao(db: JavGuruDatabase): JavGuruHistoryDao = db.javGuruHistoryDao()
}
