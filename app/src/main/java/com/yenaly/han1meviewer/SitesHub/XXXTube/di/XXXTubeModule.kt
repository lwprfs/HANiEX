package com.yenaly.han1meviewer.SitesHub.XXXTube.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.local.XXXTubeDatabase
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.local.XXXTubeHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object XXXTubeModule {

    @Provides
    @Singleton
    fun provideXXXTubeDatabase(@ApplicationContext context: Context): XXXTubeDatabase =
        Room.databaseBuilder(
            context,
            XXXTubeDatabase::class.java,
            "xxxtube_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideXXXTubeHistoryDao(db: XXXTubeDatabase): XXXTubeHistoryDao = db.xxxTubeHistoryDao()
}
