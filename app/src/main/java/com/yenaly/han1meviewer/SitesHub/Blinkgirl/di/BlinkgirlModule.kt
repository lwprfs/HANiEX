package com.yenaly.han1meviewer.SitesHub.Blinkgirl.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlDatabase
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryDao
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlDescriptor
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository.BlinkgirlHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BlinkgirlModule {

    @Provides
    @Singleton
    fun provideBlinkgirlDatabase(@ApplicationContext context: Context): BlinkgirlDatabase =
        Room.databaseBuilder(
            context,
            BlinkgirlDatabase::class.java,
            "blinkgirl_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideBlinkgirlDescriptor(
        imageLoader: dagger.Lazy<BlinkgirlImageLoader>,
        history: BlinkgirlHistoryStore,
    ): SiteDescriptor = BlinkgirlDescriptor.create(imageLoader, history)

    @Provides
    fun provideBlinkgirlHistoryDao(db: BlinkgirlDatabase): BlinkgirlHistoryDao = db.blinkgirlHistoryDao()
}
