package com.yenaly.han1meviewer.SitesHub.FuckingSession.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionDatabase
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.local.FuckingSessionHistoryDao
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionDescriptor
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionImageLoader
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.repository.FuckingSessionHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FuckingSessionModule {

    @Provides
    @Singleton
    fun provideFuckingSessionDatabase(@ApplicationContext context: Context): FuckingSessionDatabase =
        Room.databaseBuilder(
            context,
            FuckingSessionDatabase::class.java,
            "fuckingsession_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideFuckingSessionDescriptor(
        imageLoader: dagger.Lazy<FuckingSessionImageLoader>,
        history: FuckingSessionHistoryStore,
    ): SiteDescriptor = FuckingSessionDescriptor.create(imageLoader, history)

    @Provides
    fun provideFuckingSessionHistoryDao(db: FuckingSessionDatabase): FuckingSessionHistoryDao = db.fuckingSessionHistoryDao()
}
