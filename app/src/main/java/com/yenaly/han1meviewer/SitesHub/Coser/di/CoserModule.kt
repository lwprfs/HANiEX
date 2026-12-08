package com.yenaly.han1meviewer.SitesHub.Coser.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Coser.data.local.CoserDatabase
import com.yenaly.han1meviewer.SitesHub.Coser.data.local.CoserHistoryDao
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserDescriptor
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserImageLoader
import com.yenaly.han1meviewer.SitesHub.Coser.data.repository.CoserHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoserModule {

    @Provides
    @Singleton
    fun provideCoserDatabase(@ApplicationContext context: Context): CoserDatabase =
        Room.databaseBuilder(
            context,
            CoserDatabase::class.java,
            "coser_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideCoserDescriptor(
        imageLoader: dagger.Lazy<CoserImageLoader>,
        history: CoserHistoryStore,
    ): SiteDescriptor = CoserDescriptor.create(imageLoader, history)

    @Provides
    fun provideCoserHistoryDao(db: CoserDatabase): CoserHistoryDao = db.coserHistoryDao()
}
