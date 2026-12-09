package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local.BestBondageVideosDatabase
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local.BestBondageVideosHistoryDao
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosDescriptor
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosImageLoader
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.repository.BestBondageVideosHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BestBondageVideosModule {

    @Provides
    @Singleton
    fun provideBestBondageVideosDatabase(@ApplicationContext context: Context): BestBondageVideosDatabase =
        Room.databaseBuilder(
            context,
            BestBondageVideosDatabase::class.java,
            "bestbondagevideos_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideBestBondageVideosDescriptor(
        imageLoader: dagger.Lazy<BestBondageVideosImageLoader>,
        history: BestBondageVideosHistoryStore,
    ): SiteDescriptor = BestBondageVideosDescriptor.create(imageLoader, history)

    @Provides
    fun provideBestBondageVideosHistoryDao(db: BestBondageVideosDatabase): BestBondageVideosHistoryDao = db.bestBondageVideosHistoryDao()
}
