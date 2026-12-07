package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for the legacy static accessors on the companions of [SettingsStore] and [Preferences].
 * Remove together with those companions once every caller is constructor-injected.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface CoreEntryPoint {
    fun settingsStore(): SettingsStore
    fun preferences(): Preferences

    companion object {
        fun get(context: Context): CoreEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                CoreEntryPoint::class.java,
            )
    }
}
