package com.yenaly.han1meviewer.SitesHub.CamCaps.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.local.CamCapsDatabase
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.local.CamCapsHistoryDao
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsDescriptor
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsImageLoader
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.repository.CamCapsHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CamCapsModule {

    @Provides
    @Singleton
    fun provideCamCapsDatabase(@ApplicationContext context: Context): CamCapsDatabase =
        Room.databaseBuilder(
            context,
            CamCapsDatabase::class.java,
            "camcaps_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideCamCapsDescriptor(
        imageLoader: dagger.Lazy<CamCapsImageLoader>,
        history: CamCapsHistoryStore,
    ): SiteDescriptor = CamCapsDescriptor.create(imageLoader, history)

    @Provides
    fun provideCamCapsHistoryDao(db: CamCapsDatabase): CamCapsHistoryDao = db.camCapsHistoryDao()
}
