package com.yenaly.han1meviewer.logic.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsBackupRoundTripTest {

    private val previousExport: Map<String, Any> = linkedMapOf(
        "site_type" to "COSER",
        "use_dark_mode" to 2,
        "last_update_popup_time" to 1_700_000_000_000L,
        "player_speed" to 1.5f,
        "disabled_sites" to setOf("b", "a"),
        "proxy_type" to 2, "proxy_ip" to "9.9.9.9", "proxy_port" to 7,
        "proxy_type__thotvid" to 1, "proxy_ip__thotvid" to "1.1.1.1", "proxy_port__thotvid" to 9,
        "use_doh__coser" to true, "doh_preset__coser" to "cloudflare",
        "doh_timeout_seconds__coser" to 20,
        "use_built_in_hosts__javchu" to false,
        "site_base_url__coser" to "https://coser.example/",
        "domain_name" to "https://hanime1.me/", "selectedBaseUrl" to "https://hanime1.me/",
        "last_hanime_domain" to "https://hanime1.me",
        "coser_pref_quality" to "hd", "coser_photo_columns" to 3, "coser_viewer_tap_next" to false,
        "supjav_server_order" to "a,b", "supjav_auto_fallback" to false,
        "redgifs_verified_only" to false, "show_played_indicator" to false,
    )

    @Test
    fun importThenExportGivesIdenticalFlatSettings() {
        val backend = SettingsStoreCoreTest.FakeBackend()
        val core = SettingsStoreCore(backend, SettingsSnapshot.EMPTY)

        previousExport.forEach { (k, v) -> backend.rawPut(k, v) }
        previousExport.keys.forEach { core.onLegacyKeyChanged(it) }

        assertEquals(previousExport, backend.data)
        val managed = previousExport.filterKeys { SettingsKeys.isManaged(it) }
        assertEquals(managed, core.current.toMap())
    }

    @Test
    fun importThenMirrorMappingIsLossless() {
        val mirrored = LegacyKeyMapper.snapshotOf(previousExport)
        assertEquals(previousExport, LegacyKeyMapper.toLegacyMap(mirrored))
    }

    @Test
    fun exportAfterANewFormatWriteEqualsTheOldFormatWrite() {
        val backend = SettingsStoreCoreTest.FakeBackend()
        val core = SettingsStoreCore(backend, SettingsSnapshot.EMPTY)
        SettingsAccess { core }.edit()
            .putInt("proxy_type__thotvid", 1).putString("proxy_ip__thotvid", "1.1.1.1")
            .putInt("proxy_port__thotvid", 9)
            .putBoolean("use_doh__coser", true).putString("doh_preset__coser", "cloudflare")
            .putString("doh_custom_url__coser", "").putString("doh_bootstrap_ips__coser", "")
            .putInt("doh_timeout_seconds__coser", 20)
            .commit()
        val expected = linkedMapOf<String, Any>(
            "proxy_type__thotvid" to 1, "proxy_ip__thotvid" to "1.1.1.1", "proxy_port__thotvid" to 9,
            "use_doh__coser" to true, "doh_preset__coser" to "cloudflare",
            "doh_custom_url__coser" to "", "doh_bootstrap_ips__coser" to "",
            "doh_timeout_seconds__coser" to 20,
        )
        assertEquals(expected, backend.data)
        assertEquals(expected, core.current.toMap())
    }
}
