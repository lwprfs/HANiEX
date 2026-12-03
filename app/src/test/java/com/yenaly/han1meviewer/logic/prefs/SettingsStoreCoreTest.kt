package com.yenaly.han1meviewer.logic.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreCoreTest {

    /** In-memory stand-in for SharedPreferences; also records how it was written. */
    class FakeBackend(initial: Map<String, Any> = emptyMap()) : LegacyBackend {
        val data = LinkedHashMap(initial)
        val commits = ArrayList<Boolean>()
        var failNext = false
        override fun apply(changes: Map<String, Any?>, commit: Boolean): Boolean {
            if (failNext) { failNext = false; throw IllegalStateException("disk full") }
            commits += commit
            for ((k, v) in changes) if (v == null) data.remove(k) else data[k] = v
            return true
        }
        override fun readAll(): Map<String, *> = LinkedHashMap(data)
        /** A write that bypasses the setters (preferenceSp / BackupManager). */
        fun rawPut(key: String, value: Any?) { if (value == null) data.remove(key) else data[key] = value }
    }

    private fun core(backend: FakeBackend, seed: SettingsSnapshot = SettingsSnapshot.of(backend.data)) =
        SettingsStoreCore(backend, seed)

    @Test
    fun readYourWritesAndDualWrite() {
        val backend = FakeBackend()
        val core = core(backend)
        val access = SettingsAccess { core }

        access.edit().putInt("proxy_type__thotvid", 2).putString("proxy_ip__thotvid", "1.2.3.4").commit()

        // snapshot reflects the write as soon as the setter returns
        assertEquals(2, access.getInt("proxy_type__thotvid", -9))
        assertTrue(access.contains("proxy_type__thotvid"))
        // and SharedPreferences got the same values, byte-identical key names, with commit honoured
        assertEquals(2, backend.data["proxy_type__thotvid"])
        assertEquals("1.2.3.4", backend.data["proxy_ip__thotvid"])
        assertEquals(listOf(true), backend.commits)

        access.edit().putBoolean("coser_viewer_tap_next", false).apply()
        assertEquals(false, access.getBoolean("coser_viewer_tap_next", true))
        assertEquals(listOf(true, false), backend.commits)
    }

    @Test
    fun removeAndNullRemoveFromBoth() {
        val backend = FakeBackend(mapOf("coser_pref_quality" to "hd", "coser_photo_columns" to 3))
        val core = core(backend)
        val access = SettingsAccess { core }
        access.edit().remove("coser_pref_quality").putString("coser_photo_columns", null).apply()
        assertFalse(access.contains("coser_pref_quality"))
        assertFalse(access.contains("coser_photo_columns"))
        assertTrue(backend.data.isEmpty())
    }

    @Test
    fun unmanagedAndSensitiveKeysReachSharedPreferencesButNeverTheSnapshot() {
        val backend = FakeBackend()
        val core = core(backend)
        val access = SettingsAccess { core }
        access.edit()
            .putString("login_cookie", "a=b")
            .putString("wumaobi_auth_cookies", "x")
            .putString("wumaobi_user_name", "u")
            .putString("some_core_setting", "v")
            .putInt("proxy_type__redgifs", 1)
            .apply()
        // every non-sensitive key is held; cookie / auth keys never are
        assertEquals(
            setOf("wumaobi_user_name", "some_core_setting", "proxy_type__redgifs"),
            core.current.toMap().keys,
        )
        assertEquals(5, backend.data.size) // dual-write is not filtered
    }

    @Test
    fun batchIsPublishedAtOnce() {
        val backend = FakeBackend()
        val core = core(backend)
        val seen = ArrayList<Set<String>>()
        // Reading right after write sees the full trio, never a partial one.
        SettingsAccess { core }.edit()
            .putInt("proxy_type__coser", 1).putString("proxy_ip__coser", "h").putInt("proxy_port__coser", 3)
            .apply()
        seen += core.current.toMap().keys
        assertEquals(setOf("proxy_type__coser", "proxy_ip__coser", "proxy_port__coser"), seen.single())
    }

    @Test
    fun rawWritersAreFoldedInByTheChangeListener() {
        val backend = FakeBackend()
        val core = core(backend)
        backend.rawPut("show_played_indicator", false)
        core.onLegacyKeyChanged("show_played_indicator")
        assertEquals(false, core.current.getBoolean("show_played_indicator", true))

        backend.rawPut("show_played_indicator", null)
        core.onLegacyKeyChanged("show_played_indicator")
        assertFalse("show_played_indicator" in core.current)

        // core settings are held too since Phase 3
        backend.rawPut("download_wifi_only", true)
        core.onLegacyKeyChanged("download_wifi_only")
        assertTrue(core.current.getBoolean("download_wifi_only", false))

        // sensitive key: ignored
        backend.rawPut("login_cookie", "a=b")
        core.onLegacyKeyChanged("login_cookie")
        assertFalse("login_cookie" in core.current)
    }

    @Test
    fun outOfOrderEventsConvergeOnTheCurrentLegacyValue() {
        val backend = FakeBackend()
        val core = core(backend)
        backend.rawPut("supjav_language", "en")
        backend.rawPut("supjav_language", "ja")  // two writes, then the two (late) events
        core.onLegacyKeyChanged("supjav_language")
        core.onLegacyKeyChanged("supjav_language")
        assertEquals("ja", core.current.getString("supjav_language", null))
    }

    @Test
    fun clearedFileEventResyncsEverything() {
        val backend = FakeBackend(mapOf("supjav_language" to "en"))
        val core = core(backend)
        backend.data.clear()
        core.onLegacyKeyChanged(null)
        assertEquals(0, core.current.size)
    }

    @Test
    fun reconcileLetsSharedPreferencesWinOverAStaleSeed() {
        // Seed from a stale DataStore mirror: owns proxy_type__thotvid=1, lacks the value SP has.
        val stale = SettingsSnapshot.of(mapOf("proxy_type__thotvid" to 1, "supjav_language" to "en"))
        val backend = FakeBackend(mapOf("supjav_language" to "ja", "use_doh__coser" to true))
        val core = core(backend, stale)
        assertTrue("proxy_type__thotvid" in core.current) // visible until reconciled
        core.reconcile()
        assertFalse("proxy_type__thotvid" in core.current) // site inherits again, as SP says
        assertEquals("ja", core.current.getString("supjav_language", null))
        assertTrue("use_doh__coser" in core.current)
    }

    @Test
    fun valuesOfUnexpectedTypeKeepKeyPresenceButReadAsDefault() {
        val snap = SettingsSnapshot.of(mapOf("proxy_type__coser" to "oops"))
        assertTrue("proxy_type__coser" in snap)
        assertEquals(5, snap.getInt("proxy_type__coser", 5))
        assertNull(snap.getString("missing", null))
    }

    @Test
    fun snapshotEqualityIsByContent() {
        val a = SettingsSnapshot.of(mapOf("supjav_language" to "en"))
        val b = SettingsSnapshot.of(mapOf("supjav_language" to "en"))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a, a.with(mapOf("supjav_language" to "en")))
    }

    @Test
    fun allValueTypesRoundTripThroughTheSnapshot() {
        val backend = FakeBackend()
        val core = core(backend)
        val access = SettingsAccess { core }
        access.edit()
            .putLong("last_update_popup_time", 5_000_000_000L)
            .putFloat("player_speed", 1.5f)
            .putStringSet("disabled_sites", setOf("COSER", "THOTVID"))
            .putString("site_type", "COSER")
            .apply()
        assertEquals(5_000_000_000L, access.getLong("last_update_popup_time", 0L))
        assertEquals(1.5f, access.getFloat("player_speed", 1f))
        assertEquals(setOf("COSER", "THOTVID"), access.getStringSet("disabled_sites", null))
        assertEquals(setOf("COSER", "THOTVID"), backend.data["disabled_sites"])
        // a wrong-typed read falls back to the default instead of throwing
        assertEquals(7L, access.getLong("site_type", 7L))
    }

    @Test
    fun snapshotIsPublishedBeforeTheBackendSoListenersSeeTheNewValue() {
        var seenByBackend: Any? = "unset"
        lateinit var core: SettingsStoreCore
        val backend = object : LegacyBackend {
            val data = LinkedHashMap<String, Any>()
            override fun apply(changes: Map<String, Any?>, commit: Boolean): Boolean {
                // what a commit()-time change listener would observe
                seenByBackend = core.current.getInt("proxy_type__coser", -1)
                for ((k, v) in changes) if (v == null) data.remove(k) else data[k] = v
                return true
            }
            override fun readAll(): Map<String, *> = LinkedHashMap(data)
        }
        core = SettingsStoreCore(backend, SettingsSnapshot.EMPTY)
        core.write(mapOf("proxy_type__coser" to 3), commit = true)
        assertEquals(3, seenByBackend)
    }

    @Test
    fun aFailingBackendRollsTheSnapshotBack() {
        val backend = FakeBackend(mapOf("supjav_language" to "en"))
        val core = core(backend)
        backend.failNext = true
        try {
            core.write(mapOf("supjav_language" to "ja"), commit = false)
            org.junit.Assert.fail("expected the backend failure to propagate")
        } catch (_: IllegalStateException) {
        }
        assertEquals("en", core.current.getString("supjav_language", null))
    }

    @Test
    fun setsInTheSnapshotAreCopies() {
        val mine = linkedSetOf("a")
        val snap = SettingsSnapshot.EMPTY.with(mapOf("disabled_sites" to mine))
        mine += "b"
        assertEquals(setOf("a"), snap.getStringSet("disabled_sites", null))
    }
}
