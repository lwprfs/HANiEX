package com.yenaly.han1meviewer.SitesHub.JavMost.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostDatabase
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object JavMostModule {

    @Provides
    @Singleton
    fun provideJavMostDatabase(@ApplicationContext context: Context): JavMostDatabase =
        Room.databaseBuilder(
            context,
            JavMostDatabase::class.java,
            "javmost_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideJavMostHistoryDao(db: JavMostDatabase): JavMostHistoryDao = db.javMostHistoryDao()
}
