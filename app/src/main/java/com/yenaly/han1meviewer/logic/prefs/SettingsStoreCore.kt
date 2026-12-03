package com.yenaly.han1meviewer.logic.prefs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface LegacyBackend {
    fun apply(changes: Map<String, Any?>, commit: Boolean): Boolean

    fun readAll(): Map<String, *>
}

class SettingsEditor internal constructor(
    private val sink: (Map<String, Any?>, Boolean) -> Unit,
) {
    internal val changes = LinkedHashMap<String, Any?>()

    fun putString(key: String, value: String?): SettingsEditor = also { changes[key] = value }
    fun putInt(key: String, value: Int): SettingsEditor = also { changes[key] = value }
    fun putLong(key: String, value: Long): SettingsEditor = also { changes[key] = value }
    fun putFloat(key: String, value: Float): SettingsEditor = also { changes[key] = value }
    fun putBoolean(key: String, value: Boolean): SettingsEditor = also { changes[key] = value }
    fun putStringSet(key: String, value: Set<String>?): SettingsEditor =
        also { changes[key] = value?.let { LinkedHashSet(it) } }
    fun remove(key: String): SettingsEditor = also { changes[key] = null }

    fun apply() = sink(changes, false)

    fun commit() = sink(changes, true)
}

class SettingsAccess internal constructor(private val core: () -> SettingsStoreCore) {
    fun contains(key: String): Boolean = key in core().current
    fun getString(key: String, default: String?): String? = core().current.getString(key, default)
    fun getInt(key: String, default: Int): Int = core().current.getInt(key, default)
    fun getBoolean(key: String, default: Boolean): Boolean = core().current.getBoolean(key, default)
    fun getLong(key: String, default: Long): Long = core().current.getLong(key, default)
    fun getFloat(key: String, default: Float): Float = core().current.getFloat(key, default)
    fun getStringSet(key: String, default: Set<String>?): Set<String>? =
        core().current.getStringSet(key, default)
    fun edit(): SettingsEditor = SettingsEditor { changes, commit -> core().write(changes, commit) }
}

class SettingsStoreCore(
    private val backend: LegacyBackend,
    initial: SettingsSnapshot,
) {
    private val lock = Any()
    private val state = MutableStateFlow(initial)

    val snapshot: StateFlow<SettingsSnapshot> get() = state
    val current: SettingsSnapshot get() = state.value

    fun write(changes: Map<String, Any?>, commit: Boolean): Boolean {
        if (changes.isEmpty()) return true
        val copy = LinkedHashMap(changes)
        synchronized(lock) {
            val before = state.value
            val managed = copy.filterKeys { SettingsKeys.isManaged(it) }
            state.value = before.with(managed)
            try {
                return backend.apply(copy, commit)
            } catch (t: Throwable) {
                state.value = before
                throw t
            }
        }
    }

    fun legacyKeys(): Set<String> = backend.readAll().keys

    fun legacyAll(): Map<String, *> = backend.readAll()

    fun onLegacyKeyChanged(key: String?) {
        if (key == null) {
            reconcile()
            return
        }
        if (!SettingsKeys.isManaged(key)) return
        synchronized(lock) {
            state.value = state.value.with(mapOf(key to backend.readAll()[key]))
        }
    }

    fun reconcile() {
        synchronized(lock) {
            state.value = SettingsSnapshot.of(backend.readAll())
        }
    }
}
