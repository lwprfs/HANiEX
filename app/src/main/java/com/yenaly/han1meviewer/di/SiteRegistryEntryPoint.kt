package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** Bridge for [com.yenaly.han1meviewer.sites.SiteRegistry], which is used from non-injected code. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SiteRegistryEntryPoint {

    fun siteDescriptors(): Set<@JvmSuppressWildcards SiteDescriptor>

    companion object {
        fun get(context: Context): SiteRegistryEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SiteRegistryEntryPoint::class.java,
            )
    }
}
