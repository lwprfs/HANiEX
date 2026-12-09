package com.yenaly.han1meviewer.sites

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class SiteRegistryModule {

    @Multibinds
    abstract fun siteDescriptors(): Set<SiteDescriptor>
}
