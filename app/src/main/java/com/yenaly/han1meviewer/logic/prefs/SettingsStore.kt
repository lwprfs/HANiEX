package com.yenaly.han1meviewer.logic.prefs

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.preference.PreferenceManager
import com.yenaly.han1meviewer.di.CoreEntryPoint
import com.yenaly.han1meviewer.util.applicationContext as appContextHolder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import dagger.Lazy

@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val appDataStore: Lazy<AppDataStore>,
) {

    enum class Source { DATASTORE, SHARED_PREFERENCES }

    data class StartupReport(
        val source: Source,
        val elapsedMillis: Long,
        val datastoreSkippedBecause: String?,
        val managedKeys: Int,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var core: SettingsStoreCore? = null

    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    @Volatile
    var startupReport: StartupReport? = null
        private set

    val preferences: SettingsAccess = SettingsAccess { ensureCore() }

    @Volatile
    private var legacyPrefs: SharedPreferences? = null

    val sharedPreferences: SharedPreferences by lazy {
        ensureCore()
        SnapshotSharedPreferences(checkNotNull(legacyPrefs)) { ensureCore() }
    }

    fun sharedPreferencesFor(context: Context): SharedPreferences {
        ensureCore(context)
        return sharedPreferences
    }

    val snapshot: SettingsSnapshot get() = ensureCore().current

    val flow: StateFlow<SettingsSnapshot> get() = ensureCore().snapshot

    fun init(context: Context) {
        ensureCore(context)
    }

    fun write(commit: Boolean = false, block: SettingsEditor.() -> Unit) {
        val editor = preferences.edit()
        editor.block()
        if (commit) editor.commit() else editor.apply()
    }

    private fun ensureCore(context: Context? = null): SettingsStoreCore =
        core ?: synchronized(this) {
            core ?: build(context?.applicationContext ?: context ?: appContext).also { core = it }
        }

    private fun build(context: Context): SettingsStoreCore {
        val started = System.nanoTime()
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        legacyPrefs = prefs

        var seed: SettingsSnapshot? = null
        var skipped: String? = null
        if (SEED_FROM_DATASTORE) {
            try {
                val state = runBlocking(Dispatchers.IO) {
                    withTimeoutOrNull(STARTUP_TIMEOUT_MS) { appDataStore.get().read() }
                }
                when {
                    state == null -> skipped = "timeout (${STARTUP_TIMEOUT_MS} ms) or store not initialised"
                    !state.migrated -> skipped = "mirror not completed yet"
                    else -> seed = SettingsSnapshot.of(LegacyKeyMapper.toLegacyMap(state.entries))
                }
            } catch (e: Exception) {
                skipped = "failed: $e"
                Log.w(TAG, "DataStore seed failed, using SharedPreferences", e)
            }
        } else {
            skipped = "disabled"
        }

        val source = if (seed != null) Source.DATASTORE else Source.SHARED_PREFERENCES
        val initial = seed ?: SettingsSnapshot.of(prefs.all)
        val created = SettingsStoreCore(SharedPreferencesBackend(prefs), initial)

        val changeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            created.onLegacyKeyChanged(key)
        }
        listener = changeListener
        prefs.registerOnSharedPreferenceChangeListener(changeListener)

        scope.launch { created.reconcile() }

        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        startupReport = StartupReport(source, elapsedMs, skipped, initial.size)
        Log.i(TAG, "snapshot ready from $source in $elapsedMs ms (${initial.size} keys); datastore skipped: $skipped")
        return created
    }

    private class SharedPreferencesBackend(private val prefs: SharedPreferences) : LegacyBackend {

        override fun apply(changes: Map<String, Any?>, commit: Boolean): Boolean {
            val editor = prefs.edit()
            for ((key, value) in changes) {
                when (value) {
                    null -> editor.remove(key)
                    is String -> editor.putString(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    else -> throw IllegalArgumentException(
                        "Unsupported value type ${value::class.java.name} for key $key"
                    )
                }
            }
            return if (commit) editor.commit() else { editor.apply(); true }
        }

        override fun readAll(): Map<String, *> = prefs.all
    }

    /**
     * Legacy static access for code that cannot be constructor-injected yet (`Preferences`,
     * `AppLocale`, per-site settings objects). All state lives in the Hilt singleton; remove once
     * callers inject [SettingsStore].
     */
    companion object {
        private const val TAG = "SettingsStore"

        const val STARTUP_TIMEOUT_MS = 150L

        private const val SEED_FROM_DATASTORE = true

        fun get(context: Context? = null): SettingsStore =
            CoreEntryPoint.get(context?.applicationContext ?: appContextHolder).settingsStore()

        val startupReport: StartupReport? get() = get().startupReport

        val preferences: SettingsAccess get() = get().preferences

        val sharedPreferences: SharedPreferences get() = get().sharedPreferences

        fun sharedPreferencesFor(context: Context): SharedPreferences =
            get(context).sharedPreferencesFor(context)

        val snapshot: SettingsSnapshot get() = get().snapshot

        val flow: StateFlow<SettingsSnapshot> get() = get().flow

        fun init(context: Context) = get(context).init(context)

        fun write(commit: Boolean = false, block: SettingsEditor.() -> Unit) =
            get().write(commit, block)
    }
}
