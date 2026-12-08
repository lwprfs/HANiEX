package com.yenaly.han1meviewer.SitesHub.Cosplaytele.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local.CosplayteleDatabase
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.local.CosplayteleHistoryDao
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleDescriptor
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleImageLoader
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.repository.CosplayteleHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CosplayteleModule {

    @Provides
    @Singleton
    fun provideCosplayteleDatabase(@ApplicationContext context: Context): CosplayteleDatabase =
        Room.databaseBuilder(
            context,
            CosplayteleDatabase::class.java,
            "cosplaytele_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideCosplayteleDescriptor(
        imageLoader: dagger.Lazy<CosplayteleImageLoader>,
        history: CosplayteleHistoryStore,
    ): SiteDescriptor = CosplayteleDescriptor.create(imageLoader, history)

    @Provides
    fun provideCosplayteleHistoryDao(db: CosplayteleDatabase): CosplayteleHistoryDao = db.cosplayteleHistoryDao()
}
