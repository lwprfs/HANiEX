package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local.CosplayboobsDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.local.CosplayboobsHistoryDao
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsDescriptor
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.repository.CosplayboobsHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CosplayboobsModule {

    @Provides
    @Singleton
    fun provideCosplayboobsDatabase(@ApplicationContext context: Context): CosplayboobsDatabase =
        Room.databaseBuilder(
            context,
            CosplayboobsDatabase::class.java,
            "cosplayboobs_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideCosplayboobsDescriptor(
        imageLoader: dagger.Lazy<CosplayboobsImageLoader>,
        history: CosplayboobsHistoryStore,
    ): SiteDescriptor = CosplayboobsDescriptor.create(imageLoader, history)

    @Provides
    fun provideCosplayboobsHistoryDao(db: CosplayboobsDatabase): CosplayboobsHistoryDao = db.cosplayboobsHistoryDao()
}
