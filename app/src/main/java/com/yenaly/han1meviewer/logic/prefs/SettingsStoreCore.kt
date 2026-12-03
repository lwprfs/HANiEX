package com.yenaly.han1meviewer.logic.prefs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The legacy store the snapshot is written through to (SharedPreferences in production). */
interface LegacyBackend {
    /** Applies [changes] (a null value removes the key). [commit] = synchronous disk write. */
    fun apply(changes: Map<String, Any?>, commit: Boolean)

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
    fun putBoolean(key: String, value: Boolean): SettingsEditor = also { changes[key] = value }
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
    fun edit(): SettingsEditor = SettingsEditor { changes, commit -> core().write(changes, commit) }
}

/**
 * Platform-free heart of the settings snapshot, so its rules are unit-testable on the JVM.
 *
 * - Reads ([current], [snapshot]) are lock-free and never block.
 * - Read-your-writes: [write] first writes the legacy backend, then publishes the new snapshot,
 *   both under one lock, so the snapshot reflects every setter call as soon as it returns.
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

    fun write(changes: Map<String, Any?>, commit: Boolean) {
        if (changes.isEmpty()) return
        val copy = LinkedHashMap(changes)
        synchronized(lock) {
            backend.apply(copy, commit)
            val managed = copy.filterKeys { SettingsKeys.isManaged(it) }
            state.value = state.value.with(managed)
        }
    }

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
