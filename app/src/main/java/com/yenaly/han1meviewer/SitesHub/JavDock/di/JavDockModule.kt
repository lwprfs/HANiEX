package com.yenaly.han1meviewer.SitesHub.JavDock.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.JavDock.data.local.JavDockDatabase
import com.yenaly.han1meviewer.SitesHub.JavDock.data.local.JavDockHistoryDao
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockDescriptor
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockImageLoader
import com.yenaly.han1meviewer.SitesHub.JavDock.data.repository.JavDockHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object JavDockModule {

    @Provides
    @Singleton
    fun provideJavDockDatabase(@ApplicationContext context: Context): JavDockDatabase =
        Room.databaseBuilder(
            context,
            JavDockDatabase::class.java,
            "javdock_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideJavDockDescriptor(
        imageLoader: dagger.Lazy<JavDockImageLoader>,
        history: JavDockHistoryStore,
    ): SiteDescriptor = JavDockDescriptor.create(imageLoader, history)

    @Provides
    fun provideJavDockHistoryDao(db: JavDockDatabase): JavDockHistoryDao = db.javDockHistoryDao()
}
