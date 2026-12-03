package com.yenaly.han1meviewer.logic.prefs

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyKeyMapperTest {

    private val json = Json { encodeDefaults = true; allowSpecialFloatingPointValues = true }

    /** Shape of a real default SharedPreferences file: every supported type, per-site suffixes. */
    private val fixture: Map<String, Any> = linkedMapOf(
        "site_type" to "MISSAV",
        "allow_pip_mode" to true,
        "player_speed" to 1.5f,
        "download_count_limit" to 3,
        "last_update_popup_time" to 1_700_000_000_000L,
        "disabled_sites" to setOf("b", "a", "c"),
        "proxy_type__missav" to 2,
        "proxy_ip__missav" to "127.0.0.1",
        "domain_name" to "hanime1.me",
        "site_base_url__thotvid" to "https://example.org",
        "use_doh__javchu" to false,
    )

    @Test
    fun everyTypeSurvivesJsonRoundTrip() {
        val mirrored = LegacyKeyMapper.snapshotOf(fixture)
        val state = MirrorState(migrated = true, entries = mirrored)
        val decoded = json.decodeFromString(
            MirrorState.serializer(), json.encodeToString(MirrorState.serializer(), state)
        )
        assertEquals(state, decoded)
        assertEquals(fixture, LegacyKeyMapper.toLegacyMap(decoded.entries))
    }

    @Test
    fun keyNamesAreByteIdentical() {
        val keys = LegacyKeyMapper.snapshotOf(fixture).keys
        assertEquals(fixture.keys, keys)
        assertTrue("proxy_type__missav" in keys)
    }

    @Test
    fun runtimeTypesAreKept() {
        val back = LegacyKeyMapper.toLegacyMap(LegacyKeyMapper.snapshotOf(fixture))
        assertTrue(back["allow_pip_mode"] is Boolean)
        assertTrue(back["download_count_limit"] is Int)
        assertTrue(back["last_update_popup_time"] is Long)
        assertTrue(back["player_speed"] is Float)
        assertTrue(back["site_type"] is String)
        assertTrue(back["disabled_sites"] is Set<*>)
    }

    @Test
    fun stringSetOrderDoesNotMatter() {
        val a = LegacyKeyMapper.toMirrorValue(linkedSetOf("x", "y", "z"))
        val b = LegacyKeyMapper.toMirrorValue(linkedSetOf("z", "y", "x"))
        assertEquals(a, b)
    }

    @Test
    fun cookieAndAuthKeysAreNeverMirrored() {
        val sensitive = listOf(
            "cookie", "cf_cookie", "missav_cf_clearance", "hm_cf_token", "hentaimama_auth_cookies",
            "hentaimama_user_name", "rouvideo_user_id", "onair_cookies_raw", "strawberry_cookies_raw",
            "rouvideo_auth_cookies", "xhamster_cookies_v1", "xhamster_user_cache",
            "some_api_token", "login_password",
        )
        sensitive.forEach {
            assertTrue("$it must be sensitive", LegacyKeyMapper.isSensitiveKey(it))
        }
        val snapshot = LegacyKeyMapper.snapshotOf(
            mapOf("cookie" to "a=b", "cf_cookie" to "c=d", "site_type" to "HANIME")
        )
        assertEquals(setOf("site_type"), snapshot.keys)
    }

    @Test
    fun ordinarySettingsAreMirrored() {
        listOf("site_type", "use_dark_mode", "proxy_type__missav", "download_wifi_only", "domain_name",
            "site_base_url__fuckingsession")
            .forEach { assertFalse("$it must be mirrored", LegacyKeyMapper.isSensitiveKey(it)) }
    }

    @Test
    fun unsupportedValuesAreSkipped() {
        assertNull(LegacyKeyMapper.toMirrorValue(null))
        assertNull(LegacyKeyMapper.toMirrorValue(1.5))
        assertEquals(
            setOf("ok"),
            LegacyKeyMapper.snapshotOf(mapOf("ok" to 1, "bad" to 2.5, "nul" to null)).keys
        )
    }

    @Test
    fun unknownTypeTagReadsAsNull() {
        assertNull(LegacyKeyMapper.toLegacyValue(MirrorValue(type = "from_the_future")))
    }
}
