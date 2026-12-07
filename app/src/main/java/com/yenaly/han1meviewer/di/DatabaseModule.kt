package com.yenaly.han1meviewer.di

import android.content.Context
import androidx.room.Room
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDao
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDatabase
import com.yenaly.han1meviewer.logic.dao.DownloadDatabase
import com.yenaly.han1meviewer.logic.dao.DownloadGroupDao
import com.yenaly.han1meviewer.logic.dao.HKeyframeDao
import com.yenaly.han1meviewer.logic.dao.HanimeAdvancedSearchHistoryDao
import com.yenaly.han1meviewer.logic.dao.HistoryDatabase
import com.yenaly.han1meviewer.logic.dao.MiscellanyDatabase
import com.yenaly.han1meviewer.logic.dao.SearchHistoryDao
import com.yenaly.han1meviewer.logic.dao.SideDishDao
import com.yenaly.han1meviewer.logic.dao.WatchHistoryDao
import com.yenaly.han1meviewer.logic.dao.download.DownloadCategoryDao
import com.yenaly.han1meviewer.logic.dao.download.HanimeDownloadDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Core (non-site) Room databases. Names, versions, migrations and fallbacks are unchanged. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideHistoryDatabase(@ApplicationContext context: Context): HistoryDatabase =
        Room.databaseBuilder(
            context,
            HistoryDatabase::class.java,
            "history.db"
        ).addMigrations(
            HistoryDatabase.Migration1To2,
            HistoryDatabase.Migration2To3,
            HistoryDatabase.Migration3To4,
            HistoryDatabase.Migration4To5
        ).build()

    @Provides
    @Singleton
    fun provideDownloadDatabase(@ApplicationContext context: Context): DownloadDatabase =
        Room.databaseBuilder(
            context,
            DownloadDatabase::class.java,
            "download.db"
        ).addMigrations(
            DownloadDatabase.Migration1To2,
            DownloadDatabase.Migration2To3,
            DownloadDatabase.Migration3To4,
            DownloadDatabase.Migration4To5
        ).build()

    @Provides
    @Singleton
    fun provideCheckInRecordDatabase(@ApplicationContext context: Context): CheckInRecordDatabase =
        Room.databaseBuilder(
            context,
            CheckInRecordDatabase::class.java,
            "check_in_records"
        )
            .addMigrations(
                CheckInRecordDatabase.MIGRATION_1_2,
                CheckInRecordDatabase.MIGRATION_2_3,
                CheckInRecordDatabase.MIGRATION_3_4
            )
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    @Singleton
    fun provideMiscellanyDatabase(@ApplicationContext context: Context): MiscellanyDatabase =
        Room.databaseBuilder(
            context,
            MiscellanyDatabase::class.java,
            "miscellany.db"
        ).build()

    @Provides
    fun provideSearchHistoryDao(db: HistoryDatabase): SearchHistoryDao = db.searchHistory

    @Provides
    fun provideWatchHistoryDao(db: HistoryDatabase): WatchHistoryDao = db.watchHistory

    @Provides
    fun provideHanimeAdvancedSearchHistoryDao(db: HistoryDatabase): HanimeAdvancedSearchHistoryDao =
        db.hanimeAdvancedSearchHistory

    @Provides
    fun provideHanimeDownloadDao(db: DownloadDatabase): HanimeDownloadDao = db.hanimeDownloadDao

    @Provides
    fun provideDownloadCategoryDao(db: DownloadDatabase): DownloadCategoryDao = db.downloadCategoryDao

    @Provides
    fun provideDownloadGroupDao(db: DownloadDatabase): DownloadGroupDao = db.downloadGroupDao

    @Provides
    fun provideCheckInRecordDao(db: CheckInRecordDatabase): CheckInRecordDao = db.checkInDao()

    @Provides
    fun provideSideDishDao(db: CheckInRecordDatabase): SideDishDao = db.sideDishDao()

    @Provides
    fun provideHKeyframeDao(db: MiscellanyDatabase): HKeyframeDao = db.hKeyframeDao
}
