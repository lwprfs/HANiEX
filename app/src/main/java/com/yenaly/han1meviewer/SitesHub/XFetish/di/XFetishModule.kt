package com.yenaly.han1meviewer.SitesHub.XFetish.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.XFetish.data.local.XFetishDatabase
import com.yenaly.han1meviewer.SitesHub.XFetish.data.local.XFetishHistoryDao
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishDescriptor
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishImageLoader
import com.yenaly.han1meviewer.SitesHub.XFetish.data.repository.XFetishHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object XFetishModule {

    @Provides
    @Singleton
    fun provideXFetishDatabase(@ApplicationContext context: Context): XFetishDatabase =
        Room.databaseBuilder(
            context,
            XFetishDatabase::class.java,
            "xfetish_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideXFetishDescriptor(
        imageLoader: dagger.Lazy<XFetishImageLoader>,
        history: XFetishHistoryStore,
    ): SiteDescriptor = XFetishDescriptor.create(imageLoader, history)

    @Provides
    fun provideXFetishHistoryDao(db: XFetishDatabase): XFetishHistoryDao = db.xfetishHistoryDao()
}
