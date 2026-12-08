package com.yenaly.han1meviewer.SitesHub.FullVideos.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.local.FullVideosDatabase
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.local.FullVideosHistoryDao
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosDescriptor
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosImageLoader
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.repository.FullVideosHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FullVideosModule {

    @Provides
    @Singleton
    fun provideFullVideosDatabase(@ApplicationContext context: Context): FullVideosDatabase =
        Room.databaseBuilder(
            context,
            FullVideosDatabase::class.java,
            "fullvideos_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideFullVideosDescriptor(
        imageLoader: dagger.Lazy<FullVideosImageLoader>,
        history: FullVideosHistoryStore,
    ): SiteDescriptor = FullVideosDescriptor.create(imageLoader, history)

    @Provides
    fun provideFullVideosHistoryDao(db: FullVideosDatabase): FullVideosHistoryDao = db.fullVideosHistoryDao()
}
