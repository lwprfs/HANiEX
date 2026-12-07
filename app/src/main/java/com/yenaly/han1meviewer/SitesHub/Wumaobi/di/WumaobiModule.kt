package com.yenaly.han1meviewer.SitesHub.Wumaobi.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local.WumaobiDatabase
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.local.WumaobiHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WumaobiModule {

    @Provides
    @Singleton
    fun provideWumaobiDatabase(@ApplicationContext context: Context): WumaobiDatabase =
        Room.databaseBuilder(
            context,
            WumaobiDatabase::class.java,
            "wumaobi_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideWumaobiHistoryDao(db: WumaobiDatabase): WumaobiHistoryDao = db.wumaobiHistoryDao()
}
