package com.yenaly.han1meviewer.logic.prefs

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.preference.PreferenceManager
import com.yenaly.han1meviewer.util.applicationContext as appContextHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Phase 2 / 3: the synchronous, in-memory settings snapshot (all non-sensitive keys).
 *
 * SharedPreferences is still the source of truth and every setter still writes it (dual-write), so
 * rolling back to the previous APK sees current values. The DataStore mirror of Phase 1 is fed by
 * the SharedPreferences change listener, so one setter call reaches: snapshot (immediately) ->
 * SharedPreferences (apply / commit) -> DataStore mirror (asynchronously).
 *
 * Startup (see [init]): the snapshot is seeded from the DataStore mirror with a hard
 * [STARTUP_TIMEOUT_MS] limit on the calling thread; on timeout, failure, a mirror that was never
 * completed (`settings_migrated_v1` unset) or a missing store it is built from SharedPreferences
 * instead, which is what every `Preferences.*` read did before. Right after, a background
 * [SettingsStoreCore.reconcile] lets SharedPreferences win over the mirror, so a stale mirror
 * (rollback, restore) is only visible for the first few milliseconds.
 *
 * Reads before [init] (a non-main process, early callers) lazily initialise from SharedPreferences.
 */
object SettingsStore {

    private const val TAG = "SettingsStore"

    /** Longest the starting thread waits for DataStore before using SharedPreferences. */
    const val STARTUP_TIMEOUT_MS = 150L

    /**
     * true: seed from DataStore (the plan's target). false: always seed from SharedPreferences.
     * A single switch to fall back if the DataStore start-up path ever measures badly.
     */
    private const val SEED_FROM_DATASTORE = true

    enum class Source { DATASTORE, SHARED_PREFERENCES }

    /** What the last start-up did, for measurement (logcat tag `SettingsStore`). */
    data class StartupReport(
        val source: Source,
        val elapsedMillis: Long,
        val datastoreSkippedBecause: String?,
        val managedKeys: Int,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var core: SettingsStoreCore? = null

    // SharedPreferences keeps listeners in a WeakHashMap, so a strong reference is required.
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    @Volatile
    var startupReport: StartupReport? = null
        private set

    /** SharedPreferences-shaped reads and edits served from the snapshot. */
    val preferences: SettingsAccess = SettingsAccess { ensureCore() }

    // The real default SharedPreferences, kept for the wrapper below (sensitive keys, getAll, listeners).
    @Volatile
    private var legacyPrefs: SharedPreferences? = null

    /**
     * The default settings file as a [SharedPreferences] whose reads come from the snapshot
     * (Phase 2 steps 2-6 / Phase 3). `Preferences.preferenceSp` returns this, which moves every raw
     * call site over without editing it. Sensitive keys pass through to the real file.
     */
    val sharedPreferences: SharedPreferences by lazy {
        ensureCore()
        SnapshotSharedPreferences(checkNotNull(legacyPrefs)) { ensureCore() }
    }

    /** Same as [sharedPreferences], for callers that run before `applicationContext` is set (attachBaseContext). */
    fun sharedPreferencesFor(context: Context): SharedPreferences {
        ensureCore(context)
        return sharedPreferences
    }

    val snapshot: SettingsSnapshot get() = ensureCore().current

    val flow: StateFlow<SettingsSnapshot> get() = ensureCore().snapshot

    /** Call from `Application.onCreate` after [AppDataStore.init]. Idempotent. */
    fun init(context: Context) {
        ensureCore(context)
    }

    /** Batched write: snapshot now, SharedPreferences (apply or commit), DataStore via the mirror. */
    fun write(commit: Boolean = false, block: SettingsEditor.() -> Unit) {
        val editor = preferences.edit()
        editor.block()
        if (commit) editor.commit() else editor.apply()
    }

    private fun ensureCore(context: Context? = null): SettingsStoreCore =
        core ?: synchronized(this) {
            core ?: build(context?.applicationContext ?: context ?: appContextHolder).also { core = it }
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
                    withTimeoutOrNull(STARTUP_TIMEOUT_MS) { AppDataStore.read() }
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

        // SharedPreferences wins over the mirror; also closes the gap between reading and registering.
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
}
