package com.yenaly.han1meviewer.SitesHub.CandidShiny.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.local.CandidShinyDatabase
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.local.CandidShinyHistoryDao
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyDescriptor
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyImageLoader
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.repository.CandidShinyHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CandidShinyModule {

    @Provides
    @Singleton
    fun provideCandidShinyDatabase(@ApplicationContext context: Context): CandidShinyDatabase =
        Room.databaseBuilder(
            context,
            CandidShinyDatabase::class.java,
            "candidshiny_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideCandidShinyDescriptor(
        imageLoader: dagger.Lazy<CandidShinyImageLoader>,
        history: CandidShinyHistoryStore,
    ): SiteDescriptor = CandidShinyDescriptor.create(imageLoader, history)

    @Provides
    fun provideCandidShinyHistoryDao(db: CandidShinyDatabase): CandidShinyHistoryDao = db.candidShinyHistoryDao()
}
