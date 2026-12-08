package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.local.CosplayPornTubeDatabase
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.local.CosplayPornTubeHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CosplayPornTubeModule {

    @Provides
    @Singleton
    fun provideCosplayPornTubeDatabase(@ApplicationContext context: Context): CosplayPornTubeDatabase =
        Room.databaseBuilder(
            context,
            CosplayPornTubeDatabase::class.java,
            "cosplayporntube_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideCosplayPornTubeHistoryDao(db: CosplayPornTubeDatabase): CosplayPornTubeHistoryDao = db.cosplayPornTubeHistoryDao()
}
