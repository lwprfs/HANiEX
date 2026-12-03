package com.yenaly.han1meviewer.logic.prefs

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM tests of the drop-in SharedPreferences wrapper behind `Preferences.preferenceSp`. The "real"
 * SharedPreferences is an in-memory fake that implements the interface (no Android runtime needed),
 * wired through a [SettingsStoreCore] exactly like production.
 */
class SnapshotSharedPreferencesTest {

    /** In-memory SharedPreferences with the platform's semantics: typed gets, apply/commit, clear first. */
    class FakeSharedPreferences(initial: Map<String, Any> = emptyMap()) : SharedPreferences {
        val data = LinkedHashMap(initial)
        val listeners = ArrayList<SharedPreferences.OnSharedPreferenceChangeListener>()
        var commits = 0

        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?) = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?) =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int) = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long) = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float) = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean) = data[key] as? Boolean ?: defValue
        override fun contains(key: String?) = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) {
            listeners += l
        }
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) {
            listeners -= l
        }
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            val ops = LinkedHashMap<String, Any?>()
            var clear = false
            override fun putString(k: String?, v: String?) = also { ops[k!!] = v }
            override fun putStringSet(k: String?, v: MutableSet<String>?) = also { ops[k!!] = v }
            override fun putInt(k: String?, v: Int) = also { ops[k!!] = v }
            override fun putLong(k: String?, v: Long) = also { ops[k!!] = v }
            override fun putFloat(k: String?, v: Float) = also { ops[k!!] = v }
            override fun putBoolean(k: String?, v: Boolean) = also { ops[k!!] = v }
            override fun remove(k: String?) = also { ops[k!!] = null }
            override fun clear() = also { clear = true }
            override fun commit(): Boolean { commits++; flush(); return true }
            override fun apply() = flush()
            private fun flush() {
                if (clear) data.clear()
                for ((k, v) in ops) if (v == null) data.remove(k) else data[k] = v
            }
        }
    }

    private class Rig(initial: Map<String, Any> = emptyMap()) {
        val real = FakeSharedPreferences(initial)
        // LegacyBackend over the fake, like SettingsStore.SharedPreferencesBackend
        val backend = object : LegacyBackend {
            override fun apply(changes: Map<String, Any?>, commit: Boolean): Boolean {
                val e = real.edit()
                for ((k, v) in changes) when (v) {
                    null -> e.remove(k)
                    is String -> e.putString(k, v)
                    is Int -> e.putInt(k, v)
                    is Long -> e.putLong(k, v)
                    is Float -> e.putFloat(k, v)
                    is Boolean -> e.putBoolean(k, v)
                    is Set<*> -> e.putStringSet(k, v.filterIsInstance<String>().toMutableSet())
                    else -> error("type")
                }
                return if (commit) e.commit() else { e.apply(); true }
            }
            override fun readAll(): Map<String, *> = real.all
        }
        val core = SettingsStoreCore(backend, SettingsSnapshot.of(real.all))
        val sp = SnapshotSharedPreferences(real) { core }
    }

    @Test
    fun managedReadsComeFromTheSnapshotAndSensitiveReadsFromTheRealFile() {
        val r = Rig(mapOf("use_dark_mode" to "always_on", "cookie" to "a=b", "hentaimama_card_height_multiplier" to 2.5f))
        assertEquals("always_on", r.sp.getString("use_dark_mode", null))
        assertEquals(2.5f, r.sp.getFloat("hentaimama_card_height_multiplier", 1f))
        assertEquals("a=b", r.sp.getString("cookie", null))
        assertFalse("cookie" in r.core.current)
        // a change that bypasses the wrapper is invisible to the snapshot until its listener folds it in
        r.real.data["use_dark_mode"] = "always_off"
        assertEquals("always_on", r.sp.getString("use_dark_mode", null))
        r.core.onLegacyKeyChanged("use_dark_mode")
        assertEquals("always_off", r.sp.getString("use_dark_mode", null))
    }

    @Test
    fun editWritesSnapshotAndRealFileForEveryValueType() {
        val r = Rig()
        r.sp.edit()
            .putString("site_type", "COSER").putInt("download_count_limit", 3)
            .putLong("last_update_popup_time", 9L).putFloat("player_speed", 2f)
            .putBoolean("allow_pip_mode", true).putStringSet("disabled_sites", mutableSetOf("A", "B"))
            .putString("login_cookie", "x=y")
            .apply()
        assertEquals("COSER", r.sp.getString("site_type", null))
        assertEquals(3, r.sp.getInt("download_count_limit", 0))
        assertEquals(9L, r.sp.getLong("last_update_popup_time", 0))
        assertEquals(2f, r.sp.getFloat("player_speed", 0f))
        assertTrue(r.sp.getBoolean("allow_pip_mode", false))
        assertEquals(setOf("A", "B"), r.sp.getStringSet("disabled_sites", null))
        // dual-write: the real file has all of it, including the sensitive key, byte-identical names
        assertEquals("COSER", r.real.data["site_type"])
        assertEquals("x=y", r.real.data["login_cookie"])
        assertEquals(setOf("A", "B"), r.real.data["disabled_sites"])
        assertNull(r.core.current.toMap()["login_cookie"])
    }

    @Test
    fun removeAndNullPutRemove() {
        val r = Rig(mapOf("site_type" to "COSER", "pinned_sites" to "x", "cookie" to "c"))
        r.sp.edit().remove("site_type").putString("pinned_sites", null).remove("cookie").apply()
        assertFalse(r.sp.contains("site_type"))
        assertFalse(r.sp.contains("pinned_sites"))
        assertFalse(r.sp.contains("cookie"))
        assertTrue(r.real.data.isEmpty())
    }

    @Test
    fun clearRunsFirstThenThePutsOfTheSameEditor() {
        val r = Rig(mapOf("site_type" to "COSER", "cookie" to "c", "use_dark_mode" to "x"))
        r.sp.edit().putString("use_dark_mode", "kept").clear().putString("site_type", "HANIME").apply()
        // platform semantics: clear() wins over earlier puts, later puts survive it
        assertEquals(mapOf<String, Any>("site_type" to "HANIME"), r.real.data)
        assertEquals("HANIME", r.sp.getString("site_type", null))
        assertFalse(r.sp.contains("use_dark_mode"))
    }

    @Test
    fun commitReturnsTrueAndHitsTheRealFileSynchronously() {
        val r = Rig()
        assertTrue(r.sp.edit().putInt("proxy_type__coser", 1).commit())
        assertEquals(1, r.real.commits)
        assertTrue(r.sp.edit().commit()) // empty editor
    }

    @Test
    fun getAllIsTheRealFilesContentSoBackupExportIsUnchanged() {
        val initial = mapOf<String, Any>("site_type" to "COSER", "cookie" to "c", "player_speed" to 1.5f)
        val r = Rig(initial)
        assertEquals(initial, r.sp.all)
    }

    @Test
    fun listenersAreForwardedToTheRealFileWithTheSameIdentity() {
        val r = Rig()
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> }
        r.sp.registerOnSharedPreferenceChangeListener(l)
        assertSame(l, r.real.listeners.single())
        r.sp.unregisterOnSharedPreferenceChangeListener(l)
        assertTrue(r.real.listeners.isEmpty())
    }

    @Test
    fun aWrongTypedManagedValueReadsAsDefault() {
        val r = Rig(mapOf("site_type" to 5))
        assertEquals("d", r.sp.getString("site_type", "d"))
        assertTrue(r.sp.contains("site_type"))
    }
}
