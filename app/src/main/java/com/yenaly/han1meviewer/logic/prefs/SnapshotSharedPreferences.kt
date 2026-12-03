package com.yenaly.han1meviewer.logic.prefs

import android.content.SharedPreferences

class SnapshotSharedPreferences(
    private val delegate: SharedPreferences,
    private val core: () -> SettingsStoreCore,
) : SharedPreferences {

    private fun managed(key: String?): Boolean = key != null && SettingsKeys.isManaged(key)

    override fun getAll(): MutableMap<String, *> = delegate.all

    override fun getString(key: String?, defValue: String?): String? =
        if (managed(key)) core().current.getString(key!!, defValue) else delegate.getString(key, defValue)

    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        if (managed(key)) {
            core().current.getStringSet(key!!, defValues)?.let { it.toMutableSet() }
        } else {
            delegate.getStringSet(key, defValues)
        }

    override fun getInt(key: String?, defValue: Int): Int =
        if (managed(key)) core().current.getInt(key!!, defValue) else delegate.getInt(key, defValue)

    override fun getLong(key: String?, defValue: Long): Long =
        if (managed(key)) core().current.getLong(key!!, defValue) else delegate.getLong(key, defValue)

    override fun getFloat(key: String?, defValue: Float): Float =
        if (managed(key)) core().current.getFloat(key!!, defValue) else delegate.getFloat(key, defValue)

    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
        if (managed(key)) core().current.getBoolean(key!!, defValue) else delegate.getBoolean(key, defValue)

    override fun contains(key: String?): Boolean =
        if (managed(key)) key!! in core().current else delegate.contains(key)

    override fun edit(): SharedPreferences.Editor = SnapshotEditor()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = delegate.registerOnSharedPreferenceChangeListener(listener)

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = delegate.unregisterOnSharedPreferenceChangeListener(listener)

    private inner class SnapshotEditor : SharedPreferences.Editor {
        private val changes = LinkedHashMap<String, Any?>()
        private var clearFirst = false

        override fun putString(key: String?, value: String?) = also { record(key, value) }
        override fun putStringSet(key: String?, values: MutableSet<String>?) =
            also { record(key, values?.let { LinkedHashSet(it) }) }
        override fun putInt(key: String?, value: Int) = also { record(key, value) }
        override fun putLong(key: String?, value: Long) = also { record(key, value) }
        override fun putFloat(key: String?, value: Float) = also { record(key, value) }
        override fun putBoolean(key: String?, value: Boolean) = also { record(key, value) }
        override fun remove(key: String?) = also { record(key, null) }

        override fun clear() = also {
            clearFirst = true
            changes.clear()
        }

        private fun record(key: String?, value: Any?) {
            if (key != null) changes[key] = value
        }

        private fun merged(): Map<String, Any?> {
            if (!clearFirst) return LinkedHashMap(changes)
            val all = LinkedHashMap<String, Any?>()
            for (key in core().legacyKeys()) all[key] = null
            all.putAll(changes)
            return all
        }

        override fun commit(): Boolean {
            val batch = merged()
            if (batch.isEmpty()) return true
            return core().write(batch, commit = true)
        }

        override fun apply() {
            val batch = merged()
            if (batch.isEmpty()) return
            core().write(batch, commit = false)
        }
    }
}
