package com.yenaly.han1meviewer.SitesHub.AzNude.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.AzNude.data.local.AzNudeDatabase
import com.yenaly.han1meviewer.SitesHub.AzNude.data.local.AzNudeHistoryDao
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeDescriptor
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeImageLoader
import com.yenaly.han1meviewer.SitesHub.AzNude.data.repository.AzNudeHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AzNudeModule {

    @Provides
    @Singleton
    fun provideAzNudeDatabase(@ApplicationContext context: Context): AzNudeDatabase =
        Room.databaseBuilder(
            context,
            AzNudeDatabase::class.java,
            "aznude_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideAzNudeDescriptor(
        imageLoader: dagger.Lazy<AzNudeImageLoader>,
        history: AzNudeHistoryStore,
    ): SiteDescriptor = AzNudeDescriptor.create(imageLoader, history)

    @Provides
    fun provideAzNudeHistoryDao(db: AzNudeDatabase): AzNudeHistoryDao = db.azNudeHistoryDao()
}
