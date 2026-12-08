package com.yenaly.han1meviewer.SitesHub.JavMost.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostDatabase
import com.yenaly.han1meviewer.SitesHub.JavMost.data.local.JavMostHistoryDao
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostDescriptor
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostImageLoader
import com.yenaly.han1meviewer.SitesHub.JavMost.data.repository.JavMostHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object JavMostModule {

    @Provides
    @Singleton
    fun provideJavMostDatabase(@ApplicationContext context: Context): JavMostDatabase =
        Room.databaseBuilder(
            context,
            JavMostDatabase::class.java,
            "javmost_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideJavMostDescriptor(
        imageLoader: dagger.Lazy<JavMostImageLoader>,
        history: JavMostHistoryStore,
    ): SiteDescriptor = JavMostDescriptor.create(imageLoader, history)

    @Provides
    fun provideJavMostHistoryDao(db: JavMostDatabase): JavMostHistoryDao = db.javMostHistoryDao()
}
