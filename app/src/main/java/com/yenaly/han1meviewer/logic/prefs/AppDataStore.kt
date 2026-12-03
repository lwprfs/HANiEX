package com.yenaly.han1meviewer.logic.prefs

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/**
 * Phase 1 of docs/MIGRATION_PLAN.md: a DataStore **beside** SharedPreferences.
 *
 * SharedPreferences stays the source of truth (every `Preferences.*` getter, raw `preferenceSp`
 * access, `SiteNetworkPrefs` and `BackupManager` keep reading and writing it unchanged). This
 * store is a non-destructive, one-way mirror of it:
 *
 * - On every start the whole default SharedPreferences file is copied into the mirror
 *   (`settings_migrated_v1` is set once that has happened). Because it is repeated each start, a
 *   rollback to an older APK followed by an upgrade cannot leave stale data behind.
 * - A change listener then mirrors every later write, including raw `preferenceSp` writers and
 *   `BackupManager` imports, so nothing has to be changed at the 600+ call sites.
 * - Cookie / token / login keys are never copied (see [LegacyKeyMapper.isSensitiveKey]).
 *
 * Nothing blocks: [init] only registers the listener and starts background work, so cold start
 * does not wait for DataStore. Reads moving from SharedPreferences to this store is a later phase.
 */
object AppDataStore {

    private const val TAG = "AppDataStore"
    private const val FILE_NAME = "legacy_prefs_mirror.json"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var store: DataStore<MirrorState>? = null

    // SharedPreferences keeps listeners in a WeakHashMap, so a strong reference is required.
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    /** Thread-safe and idempotent. Call from the main process only. */
    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        val appContext = context.applicationContext ?: context
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        val file = appContext.dataStoreFile(FILE_NAME)
        val dataStore = DataStoreFactory.create(
            serializer = MirrorSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler { MirrorState() },
            produceFile = { file },
        )
        store = dataStore

        val changeListener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            onPreferenceChanged(dataStore, sp, key)
        }
        listener = changeListener
        prefs.registerOnSharedPreferenceChangeListener(changeListener)

        launchFullSync(dataStore, prefs)
    }

    /**
     * Debug / recovery action from the plan (section 5): clears `settings_migrated_v1` and the
     * mirrored entries and rebuilds them from SharedPreferences. The mirror never owns data (it is
     * rebuilt from SharedPreferences on every start anyway), so this is always safe.
     */
    suspend fun resetMigrationFlag(context: Context) {
        val dataStore = store ?: return
        dataStore.updateData { MirrorState() }
        launchFullSync(dataStore, PreferenceManager.getDefaultSharedPreferences(context.applicationContext))
    }

    /** The mirrored settings. Null before [init] (or in a non-main process). */
    val data: Flow<MirrorState>?
        get() = store?.data

    /** Current mirror content, or null before [init]. */
    suspend fun read(): MirrorState? = store?.data?.first()

    private fun launchFullSync(dataStore: DataStore<MirrorState>, prefs: SharedPreferences) {
        scope.launch {
            try {
                dataStore.updateData { old ->
                    val next = MirrorState(
                        migrated = true,
                        entries = LegacyKeyMapper.snapshotOf(prefs.all),
                    )
                    if (next == old) old else next
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Full sync SharedPreferences -> DataStore failed", e)
            }
        }
    }

    private fun onPreferenceChanged(
        dataStore: DataStore<MirrorState>,
        prefs: SharedPreferences,
        key: String?,
    ) {
        // key == null: the file was cleared, resync everything.
        if (key == null) {
            launchFullSync(dataStore, prefs)
            return
        }
        if (!LegacyKeyMapper.isMirrored(key)) return
        scope.launch {
            try {
                dataStore.updateData { old ->
                    // The value is read when the update runs, not when the event fired, so
                    // out-of-order coroutines still converge on the current SharedPreferences value.
                    val value = LegacyKeyMapper.toMirrorValue(prefs.all[key])
                    val entries = LinkedHashMap(old.entries)
                    if (value == null) entries.remove(key) else entries[key] = value
                    if (entries == old.entries) old else old.copy(entries = entries)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Mirroring preference change failed", e)
            }
        }
    }
}

private object MirrorSerializer : Serializer<MirrorState> {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        allowSpecialFloatingPointValues = true
    }

    override val defaultValue: MirrorState = MirrorState()

    override suspend fun readFrom(input: InputStream): MirrorState = try {
        json.decodeFromString(MirrorState.serializer(), input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        // DataStore contract: unparsable content is a CorruptionException, which the
        // corruptionHandler turns into an empty mirror (it is rebuilt from SharedPreferences).
        throw CorruptionException("Mirror file could not be parsed", e)
    }

    override suspend fun writeTo(t: MirrorState, output: OutputStream) {
        withContext(Dispatchers.IO) {
            output.write(json.encodeToString(MirrorState.serializer(), t).encodeToByteArray())
            output.flush()
        }
    }
}
