package com.yenaly.han1meviewer.SitesHub.HentaiMama.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaDatabase
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaHistoryDao
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.local.HentaiMamaSeriesDao
import javax.inject.Singleton
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaDescriptor
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaImageLoader

@Module
@InstallIn(SingletonComponent::class)
object HentaiMamaModule {

    @Provides
    @Singleton
    fun provideHentaiMamaDatabase(@ApplicationContext context: Context): HentaiMamaDatabase =
        Room.databaseBuilder(
            context,
            HentaiMamaDatabase::class.java,
            "hentaimama_history.db",
        )
            .addMigrations(HentaiMamaDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideHentaiMamaHistoryDao(db: HentaiMamaDatabase): HentaiMamaHistoryDao = db.historyDao()

    @Provides
    fun provideHentaiMamaSeriesDao(db: HentaiMamaDatabase): HentaiMamaSeriesDao = db.seriesDao()

    @Provides
    @IntoSet
    @Singleton
    fun provideHentaiMamaDescriptor(imageLoader: dagger.Lazy<HentaiMamaImageLoader>): SiteDescriptor = HentaiMamaDescriptor.create(imageLoader)
}
