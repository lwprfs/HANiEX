package com.yenaly.han1meviewer.SitesHub.Strawberry.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryDatabase
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryHistoryDao
import javax.inject.Singleton
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryDescriptor
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
object StrawberryModule {

    @Provides
    @Singleton
    fun provideStrawberryDatabase(@ApplicationContext context: Context): StrawberryDatabase =
        Room.databaseBuilder(
            context,
            StrawberryDatabase::class.java,
            "strawberry_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideStrawberryHistoryDao(db: StrawberryDatabase): StrawberryHistoryDao = db.strawberryHistoryDao()

    @Provides
    @IntoSet
    @Singleton
    fun provideStrawberryDescriptor(): SiteDescriptor = StrawberryDescriptor.create()
}
