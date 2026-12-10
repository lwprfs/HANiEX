package com.yenaly.han1meviewer.SitesHub.PornOne.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.PornOne.data.local.PornOneDatabase
import com.yenaly.han1meviewer.SitesHub.PornOne.data.local.PornOneHistoryDao
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneDescriptor
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneImageLoader
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneNetwork
import com.yenaly.han1meviewer.SitesHub.PornOne.data.remote.PornOneRepo
import com.yenaly.han1meviewer.SitesHub.PornOne.data.repository.PornOneHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PornOneModule {

    @Provides
    @Singleton
    fun providePornOneDatabase(@ApplicationContext context: Context): PornOneDatabase =
        Room.databaseBuilder(
            context,
            PornOneDatabase::class.java,
            "pornone_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun providePornOneDescriptor(
        network: dagger.Lazy<PornOneNetwork>,
        imageLoader: dagger.Lazy<PornOneImageLoader>,
        repo: dagger.Lazy<PornOneRepo>,
        history: PornOneHistoryStore,
    ): SiteDescriptor = PornOneDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun providePornOneHistoryDao(db: PornOneDatabase): PornOneHistoryDao = db.pornOneHistoryDao()
}
