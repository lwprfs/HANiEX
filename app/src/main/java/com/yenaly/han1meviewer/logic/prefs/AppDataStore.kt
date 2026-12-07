package com.yenaly.han1meviewer.logic.prefs

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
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

@Singleton
class AppDataStore @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var store: DataStore<MirrorState>? = null

    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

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

    suspend fun resetMigrationFlag(context: Context) {
        val dataStore = store ?: return
        dataStore.updateData { MirrorState() }
        launchFullSync(dataStore, PreferenceManager.getDefaultSharedPreferences(context.applicationContext))
    }

    val data: Flow<MirrorState>?
        get() = store?.data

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
        if (key == null) {
            launchFullSync(dataStore, prefs)
            return
        }
        if (!LegacyKeyMapper.isMirrored(key)) return
        scope.launch {
            try {
                dataStore.updateData { old ->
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

    companion object {
        private const val TAG = "AppDataStore"
        private const val FILE_NAME = "legacy_prefs_mirror.json"
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): AppDataStore = SiteObjectsEntryPoint.get(applicationContext).appDataStore()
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
        throw CorruptionException("Mirror file could not be parsed", e)
    }

    override suspend fun writeTo(t: MirrorState, output: OutputStream) {
        withContext(Dispatchers.IO) {
            output.write(json.encodeToString(MirrorState.serializer(), t).encodeToByteArray())
            output.flush()
        }
    }
}
