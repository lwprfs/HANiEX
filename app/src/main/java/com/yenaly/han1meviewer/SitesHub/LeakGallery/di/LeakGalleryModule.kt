package com.yenaly.han1meviewer.SitesHub.LeakGallery.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local.LeakGalleryDatabase
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.local.LeakGalleryHistoryDao
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryDescriptor
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryImageLoader
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.repository.LeakGalleryHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LeakGalleryModule {

    @Provides
    @Singleton
    fun provideLeakGalleryDatabase(@ApplicationContext context: Context): LeakGalleryDatabase =
        Room.databaseBuilder(
            context,
            LeakGalleryDatabase::class.java,
            "leakgallery_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideLeakGalleryDescriptor(
        imageLoader: dagger.Lazy<LeakGalleryImageLoader>,
        history: LeakGalleryHistoryStore,
    ): SiteDescriptor = LeakGalleryDescriptor.create(imageLoader, history)

    @Provides
    fun provideLeakGalleryHistoryDao(db: LeakGalleryDatabase): LeakGalleryHistoryDao = db.leakgalleryHistoryDao()
}
