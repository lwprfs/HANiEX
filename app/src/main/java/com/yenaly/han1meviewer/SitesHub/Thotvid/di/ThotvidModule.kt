package com.yenaly.han1meviewer.SitesHub.Thotvid.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.local.ThotvidDatabase
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.local.ThotvidHistoryDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ThotvidModule {

    @Provides
    @Singleton
    fun provideThotvidDatabase(@ApplicationContext context: Context): ThotvidDatabase =
        Room.databaseBuilder(
            context,
            ThotvidDatabase::class.java,
            "thotvid_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideThotvidHistoryDao(db: ThotvidDatabase): ThotvidHistoryDao = db.thotvidHistoryDao()
}
