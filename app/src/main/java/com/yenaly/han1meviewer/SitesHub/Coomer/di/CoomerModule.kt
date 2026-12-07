package com.yenaly.han1meviewer.SitesHub.Coomer.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Coomer.data.local.CoomerDatabase
import com.yenaly.han1meviewer.SitesHub.Coomer.data.local.CoomerHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoomerModule {

    @Provides
    @Singleton
    fun provideCoomerDatabase(@ApplicationContext context: Context): CoomerDatabase =
        Room.databaseBuilder(
            context,
            CoomerDatabase::class.java,
            "coomer_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideCoomerHistoryDao(db: CoomerDatabase): CoomerHistoryDao = db.coomerHistoryDao()
}
