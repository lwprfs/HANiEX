package com.yenaly.han1meviewer.di

import android.content.Context
import android.content.SharedPreferences
import com.yenaly.han1meviewer.logic.prefs.SettingsAccess
import com.yenaly.han1meviewer.logic.prefs.SettingsSnapshot
import com.yenaly.han1meviewer.logic.prefs.SettingsStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideDefaultSharedPreferences(
        @ApplicationContext context: Context,
    ): SharedPreferences = SettingsStore.sharedPreferencesFor(context)

    @Provides
    @Singleton
    fun provideSettingsAccess(): SettingsAccess = SettingsStore.preferences
}

@dagger.hilt.EntryPoint
@InstallIn(SingletonComponent::class)
interface SettingsEntryPoint {
    fun sharedPreferences(): SharedPreferences
    fun settingsAccess(): SettingsAccess

    companion object {
        fun get(context: Context): SettingsEntryPoint =
            dagger.hilt.android.EntryPointAccessors.fromApplication(
                context.applicationContext, SettingsEntryPoint::class.java
            )

        fun snapshot(): SettingsSnapshot = SettingsStore.snapshot
    }
}
