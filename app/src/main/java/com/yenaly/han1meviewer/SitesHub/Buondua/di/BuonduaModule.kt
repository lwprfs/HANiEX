package com.yenaly.han1meviewer.SitesHub.Buondua.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaDatabase
import com.yenaly.han1meviewer.SitesHub.Buondua.data.local.BuonduaHistoryDao
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaDescriptor
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaImageLoader
import com.yenaly.han1meviewer.SitesHub.Buondua.data.repository.BuonduaHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BuonduaModule {

    @Provides
    @Singleton
    fun provideBuonduaDatabase(@ApplicationContext context: Context): BuonduaDatabase =
        Room.databaseBuilder(
            context,
            BuonduaDatabase::class.java,
            "buondua_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideBuonduaDescriptor(
        imageLoader: dagger.Lazy<BuonduaImageLoader>,
        history: BuonduaHistoryStore,
    ): SiteDescriptor = BuonduaDescriptor.create(imageLoader, history)

    @Provides
    fun provideBuonduaHistoryDao(db: BuonduaDatabase): BuonduaHistoryDao = db.buonduaHistoryDao()
}
