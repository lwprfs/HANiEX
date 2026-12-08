package com.yenaly.han1meviewer.sites

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

/** Declares the (possibly empty) set that every site module adds its descriptor to. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SiteRegistryModule {

    @Multibinds
    abstract fun siteDescriptors(): Set<SiteDescriptor>
}
