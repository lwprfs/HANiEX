package com.yenaly.han1meviewer.SitesHub.SupJav.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.SupJav.data.local.SupJavDatabase
import com.yenaly.han1meviewer.SitesHub.SupJav.data.local.SupJavHistoryDao
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavDescriptor
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavImageLoader
import com.yenaly.han1meviewer.SitesHub.SupJav.data.repository.SupJavHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SupJavModule {

    @Provides
    @Singleton
    fun provideSupJavDatabase(@ApplicationContext context: Context): SupJavDatabase =
        Room.databaseBuilder(
            context,
            SupJavDatabase::class.java,
            "supjav_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideSupJavDescriptor(
        imageLoader: dagger.Lazy<SupJavImageLoader>,
        history: SupJavHistoryStore,
    ): SiteDescriptor = SupJavDescriptor.create(imageLoader, history)

    @Provides
    fun provideSupJavHistoryDao(db: SupJavDatabase): SupJavHistoryDao = db.supJavHistoryDao()
}
