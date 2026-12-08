package com.yenaly.han1meviewer.SitesHub.RouVideo.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoDatabase
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.local.RouVideoHistoryDao
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoDescriptor
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoImageLoader
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.repository.RouVideoHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RouVideoModule {

    @Provides
    @Singleton
    fun provideRouVideoDatabase(@ApplicationContext context: Context): RouVideoDatabase =
        Room.databaseBuilder(
            context,
            RouVideoDatabase::class.java,
            "rouvideo_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideRouVideoDescriptor(
        imageLoader: dagger.Lazy<RouVideoImageLoader>,
        history: RouVideoHistoryStore,
    ): SiteDescriptor = RouVideoDescriptor.create(imageLoader, history)

    @Provides
    fun provideRouVideoHistoryDao(db: RouVideoDatabase): RouVideoHistoryDao = db.rouVideoHistoryDao()
}
