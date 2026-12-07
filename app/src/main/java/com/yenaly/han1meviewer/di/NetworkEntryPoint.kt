package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HanimeNetwork
import com.yenaly.han1meviewer.logic.network.ServiceCreator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for the legacy static accessors on [ServiceCreator] and [HanimeNetwork]'s companions.
 * Remove together with those companions once every caller is constructor-injected.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface NetworkEntryPoint {
    fun serviceCreator(): ServiceCreator
    fun hanimeNetwork(): HanimeNetwork

    companion object {
        fun get(context: Context): NetworkEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                NetworkEntryPoint::class.java,
            )
    }
}
