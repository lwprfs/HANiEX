package com.yenaly.han1meviewer.SitesHub.StrawberryFields.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsDatabase
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsHistoryDao
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsDescriptor
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsImageLoader
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.repository.StrawberryFieldsHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StrawberryFieldsModule {

    @Provides
    @Singleton
    fun provideStrawberryFieldsDatabase(@ApplicationContext context: Context): StrawberryFieldsDatabase =
        Room.databaseBuilder(
            context,
            StrawberryFieldsDatabase::class.java,
            "strawberryfields_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideStrawberryFieldsDescriptor(
        imageLoader: dagger.Lazy<StrawberryFieldsImageLoader>,
        history: StrawberryFieldsHistoryStore,
    ): SiteDescriptor = StrawberryFieldsDescriptor.create(imageLoader, history)

    @Provides
    fun provideStrawberryFieldsHistoryDao(db: StrawberryFieldsDatabase): StrawberryFieldsHistoryDao = db.strawberryFieldsHistoryDao()
}
