package com.yenaly.han1meviewer.SitesHub.OnAir.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirDatabase
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirHistoryDao
import javax.inject.Singleton
import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirDescriptor
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
object OnAirModule {

    @Provides
    @Singleton
    fun provideOnAirDatabase(@ApplicationContext context: Context): OnAirDatabase =
        Room.databaseBuilder(
            context,
            OnAirDatabase::class.java,
            "onair_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideOnAirHistoryDao(db: OnAirDatabase): OnAirHistoryDao = db.onAirHistoryDao()

    @Provides
    @IntoSet
    @Singleton
    fun provideOnAirDescriptor(): SiteDescriptor = OnAirDescriptor.create()
}
