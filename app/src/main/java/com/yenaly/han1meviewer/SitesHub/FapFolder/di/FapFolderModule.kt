package com.yenaly.han1meviewer.SitesHub.FapFolder.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderDatabase
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderHistoryDao
import javax.inject.Singleton
import com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderDescriptor
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
object FapFolderModule {

    @Provides
    @Singleton
    fun provideFapFolderDatabase(@ApplicationContext context: Context): FapFolderDatabase =
        Room.databaseBuilder(
            context,
            FapFolderDatabase::class.java,
            "fapfolder_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideFapFolderHistoryDao(db: FapFolderDatabase): FapFolderHistoryDao = db.fapFolderHistoryDao()

    @Provides
    @IntoSet
    @Singleton
    fun provideFapFolderDescriptor(): SiteDescriptor = FapFolderDescriptor.create()
}
