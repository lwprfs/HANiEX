package com.yenaly.han1meviewer.logic.prefs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The legacy store the snapshot is written through to (SharedPreferences in production). */
interface LegacyBackend {
    /**
     * Applies [changes] (a null value removes the key). [commit] = synchronous disk write.
     * Returns the result of `commit()`; always true for an asynchronous apply.
     */
    fun apply(changes: Map<String, Any?>, commit: Boolean): Boolean

    /** Current content of the whole legacy file. */
    fun readAll(): Map<String, *>
}

/**
 * SharedPreferences-like editor. Nothing is written until [apply] / [commit]; both write the
 * whole batch at once.
 */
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

    /** Snapshot updated now, SharedPreferences written asynchronously. */
    fun apply() = sink(changes, false)

    /** Snapshot updated now, SharedPreferences written synchronously. */
    fun commit() = sink(changes, true)
}

/** Same read API as the SharedPreferences calls the migrated code used, served from the snapshot. */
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

/**
 * Platform-free heart of the settings snapshot, so its rules are unit-testable on the JVM.
 *
 * - Reads ([current], [snapshot]) are lock-free and never block.
 * - Read-your-writes: [write] publishes the new snapshot and then writes the legacy backend, both
 *   under one lock (rolled back if the backend throws), so the snapshot reflects every setter call
 *   as soon as it returns, and already when a SharedPreferences change listener runs.
 * - Raw writers that bypass the setters (`Preferences.preferenceSp`, BackupManager import) are
 *   folded in through [onLegacyKeyChanged]; the legacy value is read again when the event runs, so
 *   out-of-order events converge on the current legacy value.
 * - [reconcile] makes the legacy store win over whatever the snapshot was seeded from.
 */
class SettingsStoreCore(
    private val backend: LegacyBackend,
    initial: SettingsSnapshot,
) {
    private val lock = Any()
    private val state = MutableStateFlow(initial)

    val snapshot: StateFlow<SettingsSnapshot> get() = state
    val current: SettingsSnapshot get() = state.value

    /**
     * Publishes [changes] to the snapshot, then writes them (all keys, sensitive ones too) to the
     * legacy backend, under one lock.
     *
     * The snapshot is published **first** on purpose: with `commit()` on the main thread
     * SharedPreferences notifies its change listeners before `commit` returns, and a listener that
     * reads the settings back must already see the new value. If the backend throws, the snapshot is
     * rolled back so it never diverges from the legacy file.
     *
     * Returns the backend's commit result (true for an asynchronous write).
     */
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

    /** Keys currently present in the legacy file (for `SharedPreferences.Editor.clear()`). */
    fun legacyKeys(): Set<String> = backend.readAll().keys

    /** The legacy file's own view (what `SharedPreferences.getAll()` returns). */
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
