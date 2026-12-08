package com.yenaly.han1meviewer.SitesHub.XHamster.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.XHamster.data.local.XHamsterDatabase
import com.yenaly.han1meviewer.SitesHub.XHamster.data.local.XHamsterHistoryDao
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterDescriptor
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader
import com.yenaly.han1meviewer.SitesHub.XHamster.data.repository.XHamsterHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object XHamsterModule {

    @Provides
    @Singleton
    fun provideXHamsterDatabase(@ApplicationContext context: Context): XHamsterDatabase =
        Room.databaseBuilder(
            context,
            XHamsterDatabase::class.java,
            "xhamster_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideXHamsterDescriptor(
        imageLoader: dagger.Lazy<XHamsterImageLoader>,
        history: XHamsterHistoryStore,
    ): SiteDescriptor = XHamsterDescriptor.create(imageLoader, history)

    @Provides
    fun provideXHamsterHistoryDao(db: XHamsterDatabase): XHamsterHistoryDao = db.xHamsterHistoryDao()
}
