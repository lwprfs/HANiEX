package com.yenaly.han1meviewer.logic.prefs

import com.yenaly.han1meviewer.SiteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsKeysTest {

    private val sites = listOf(
        "Coser", "Coomer", "Cosplaytele", "Cosplayboobs", "HornySimp", "Thotvid", "XXXTube",
        "FullVideos", "FuckingSession", "StrawberryFields", "LeakGallery", "RedGifs", "Wumaobi",
        "SupJav",
    )

    private fun settingsFile(site: String): File {
        val rel = "src/main/java/com/yenaly/han1meviewer/SitesHub/$site/common/${site}Settings.kt"
        // Gradle runs unit tests with the module directory as working directory; accept the repo root too.
        return listOf(File(rel), File("app/$rel")).firstOrNull { it.isFile }
            ?: error("cannot find $rel from ${File(".").absoluteFile}")
    }

    @Test
    fun whitelistMatchesTheKeysDeclaredInTheSixteenSitesSettingsFiles() {
        val declared = sites.flatMap { site ->
            Regex("""const val KEY_\w+\s*=\s*"([^"]+)"""")
                .findAll(settingsFile(site).readText()).map { it.groupValues[1] }.toList()
        }.toSet()
        assertEquals(40, declared.size)
        assertEquals(declared + "show_played_indicator", SettingsKeys.SITE_SETTING_KEYS)
    }

    @Test
    fun siteSettingKeysAreManagedAndNotSensitive() {
        SettingsKeys.SITE_SETTING_KEYS.forEach {
            assertFalse("$it must not be sensitive", LegacyKeyMapper.isSensitiveKey(it))
            assertTrue("$it must be managed", SettingsKeys.isManaged(it))
        }
    }

    @Test
    fun authAndCookieKeysOfTheSixteenSitesAreNeverManaged() {
        listOf(
            "wumaobi_auth_cookies", "wumaobi_user_name", "login_cookie", "cf_cookie",
            "missav_cf_clearance", "rouvideo_user_id", "xhamster_user_cache", "supjav_token",
        ).forEach { assertFalse("$it must not be managed", SettingsKeys.isManaged(it)) }
    }

    @Test
    fun networkKeysFollowTheSuffixRuleForEverySite() {
        for (site in SiteType.entries) {
            for (base in listOf("proxy_type", "proxy_ip", "proxy_port", "use_doh", "doh_preset",
                "doh_custom_url", "doh_bootstrap_ips", "doh_timeout_seconds", "use_built_in_hosts",
                "custom_hosts_data", "use_custom_mirror_site", "custom_mirror_site",
                "append_custom_mirror_path")) {
                val key = SettingsKeys.siteKey(base, site)
                assertTrue("$key must be managed", SettingsKeys.isManaged(key))
                if (site == SiteType.HANIME) assertEquals(base, key) else
                    assertEquals(base + "__" + site.name.lowercase(), key)
            }
            assertTrue(SettingsKeys.isManaged("site_base_url__" + site.name.lowercase()))
        }
        listOf("domain_name", "selectedBaseUrl", "last_hanime_domain", "missav_base_url",
            "hentaimama_base_url", "javchu_base_url").forEach { assertTrue(it, SettingsKeys.isManaged(it)) }
    }

    @Test
    fun unknownSuffixesAndOtherCoreKeysAreNotManaged() {
        assertFalse(SettingsKeys.isManaged("proxy_type__notasite"))
        assertFalse(SettingsKeys.isManaged("proxy_type__"))
        assertFalse(SettingsKeys.isManaged("__coser"))
        assertFalse(SettingsKeys.isManaged("use_dark_mode"))
        assertFalse(SettingsKeys.isManaged("site_type"))
        assertFalse(SettingsKeys.isManaged("download_wifi_only"))
    }
}
