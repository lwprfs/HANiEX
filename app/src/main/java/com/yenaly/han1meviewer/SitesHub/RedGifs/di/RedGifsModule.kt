package com.yenaly.han1meviewer.SitesHub.RedGifs.di

import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsDescriptor
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

/** RedGifs has no database; this module only contributes its registry descriptor. */
@Module
@InstallIn(SingletonComponent::class)
object RedGifsModule {

    @Provides
    @IntoSet
    @Singleton
    fun provideRedGifsDescriptor(
        imageLoader: dagger.Lazy<RedGifsImageLoader>,
    ): SiteDescriptor = RedGifsDescriptor.create(imageLoader)
}
