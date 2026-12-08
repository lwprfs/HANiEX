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
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeDescriptor
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeImageLoader
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeNetwork
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote.CosplayPornTubeRepo
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.repository.CosplayPornTubeHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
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
    @IntoSet
    @Singleton
    fun provideCosplayPornTubeDescriptor(
        network: dagger.Lazy<CosplayPornTubeNetwork>,
        imageLoader: dagger.Lazy<CosplayPornTubeImageLoader>,
        repo: dagger.Lazy<CosplayPornTubeRepo>,
        history: CosplayPornTubeHistoryStore,
    ): SiteDescriptor = CosplayPornTubeDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun provideCosplayPornTubeHistoryDao(db: CosplayPornTubeDatabase): CosplayPornTubeHistoryDao = db.cosplayPornTubeHistoryDao()
}
