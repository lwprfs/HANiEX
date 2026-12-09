package com.yenaly.han1meviewer.SitesHub.Balbums.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsDatabase
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsHistoryDao
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsDescriptor
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsImageLoader
import com.yenaly.han1meviewer.SitesHub.Balbums.data.repository.BalbumsHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BalbumsModule {

    @Provides
    @Singleton
    fun provideBalbumsDatabase(@ApplicationContext context: Context): BalbumsDatabase =
        Room.databaseBuilder(
            context,
            BalbumsDatabase::class.java,
            "balbums_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideBalbumsDescriptor(
        imageLoader: dagger.Lazy<BalbumsImageLoader>,
        history: BalbumsHistoryStore,
    ): SiteDescriptor = BalbumsDescriptor.create(imageLoader, history)

    @Provides
    fun provideBalbumsHistoryDao(db: BalbumsDatabase): BalbumsHistoryDao = db.balbumsHistoryDao()
}
