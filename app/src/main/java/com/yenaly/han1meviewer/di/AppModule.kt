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

/** Process-wide coroutine scope for singletons; lives as long as the process, never cancelled. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/**
 * Phase 0 plumbing, extended in Phase 3 with the settings bindings. No ViewModel is converted to
 * `@HiltViewModel` (open question 1 of the plan is unanswered; see PHASE2_PHASE3_PHASE4_REPORT.md).
 *
 * `@ApplicationContext Context` is already provided by Hilt itself, so it is intentionally not
 * re-declared here (a second binding would fail with DuplicateBindings).
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * The same object `Preferences.preferenceSp` returns: the default settings file with reads served
     * from the in-memory snapshot (Phase 2/3). Injecting it is equivalent to calling `Preferences`.
     */
    @Provides
    @Singleton
    fun provideDefaultSharedPreferences(
        @ApplicationContext context: Context,
    ): SharedPreferences = SettingsStore.sharedPreferencesFor(context)

    /** Snapshot-shaped reads/edits (same instance everywhere; see [SettingsStore.preferences]). */
    @Provides
    @Singleton
    fun provideSettingsAccess(): SettingsAccess = SettingsStore.preferences
}

/**
 * Phase 3: for components Hilt cannot construct (OkHttp interceptors, cookie jars, `object`s, workers
 * such as `HanimeDownloadManagerV2`, `DownloadRetry`, `HlsResumeStore`): they keep using `Preferences` /
 * `SiteNetworkPrefs`, or reach the same stores through this entry point instead of a constructor.
 *
 * `HanimeDownloadManagerV2` and the other workers are deliberately NOT edited: they already read the
 * snapshot through `Preferences`, and their behaviour (including auto-retry) must not change.
 */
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

        /** Current immutable snapshot; never blocks. */
        fun snapshot(): SettingsSnapshot = SettingsStore.snapshot
    }
}
