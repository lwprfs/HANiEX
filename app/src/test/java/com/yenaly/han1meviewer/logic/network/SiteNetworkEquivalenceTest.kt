package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.prefs.SettingsSnapshot
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys as K
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * For every SiteType x every read function of SiteNetworkPrefs: the new implementation
 * (SiteNetworkLogic over a SettingsSnapshot) must return exactly what the old one returned for the
 * same SharedPreferences content.
 *
 * Oracle = [LegacySiteNetworkPrefs], a verbatim copy of the read functions of the pre-change
 * SiteNetworkPrefs, running over [FakeSp] (an in-memory map with SharedPreferences' contains / typed
 * get semantics). This is an in-memory fake, not Robolectric. The setters are covered by key-name
 * equality here and by SettingsStoreCoreTest.
 */
class SiteNetworkEquivalenceTest {

    // ---------------------------------------------------------------- fakes

    private class FakeSp(val map: Map<String, Any>) {
        fun contains(key: String) = map.containsKey(key)
        fun getString(key: String, def: String?): String? = if (key in map) map[key] as String? else def
        fun getInt(key: String, def: Int): Int = if (key in map) map[key] as Int else def
        fun getBoolean(key: String, def: Boolean): Boolean = if (key in map) map[key] as Boolean else def
    }

    private class FakeProfile(private val site: SiteType) : MirrorProfile {
        private val trailingSlash = site.ordinal % 2 == 0
        override val defaultBaseUrl: String get() = normalizeBase("https://${site.name.lowercase()}.example")
        override fun normalizeBase(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            return if (trailingSlash) "$trimmed/" else trimmed
        }
    }

    private val env = object : SiteNetworkEnv {
        override fun profile(site: SiteType): MirrorProfile = FakeProfile(site)
        override fun delegatedMirrorUrl(site: SiteType): String? = when (site) {
            SiteType.ONAIR -> "https://onair-delegated.example/"
            SiteType.STRAWBERRY -> "https://strawberry-delegated.example"
            else -> null
        }
    }

    // ---------------------------------------------------------------- oracle (old code, verbatim)

    private class LegacySiteNetworkPrefs(private val sp: FakeSp, private val env: SiteNetworkEnv) {
        private val SEP = "__"
        private val LAST_HANIME_DOMAIN = "last_hanime_domain"

        fun key(base: String, site: SiteType): String =
            if (site == SiteType.HANIME) base else base + SEP + site.name.lowercase()

        fun mirrorKey(site: SiteType): String = when (site) {
            SiteType.HANIME -> K.DOMAIN_NAME
            SiteType.MISSAV -> "missav_base_url"
            SiteType.HENTAIMAMA -> "hentaimama_base_url"
            SiteType.JAVCHU -> "javchu_base_url"
            else -> "site_base_url" + SEP + site.name.lowercase()
        }

        fun selectedMirrorUrl(site: SiteType): String {
            env.delegatedMirrorUrl(site)?.let { return it } // was: OnAir/Strawberry preference objects
            val profile = env.profile(site)
            var raw = sp.getString(mirrorKey(site), null)
            if (site == SiteType.HANIME && raw != null &&
                raw.toHttpUrlOrNull()?.host.equals("javchu.com", ignoreCase = true)
            ) {
                raw = sp.getString(LAST_HANIME_DOMAIN, null)
            }
            return if (raw.isNullOrBlank()) profile.defaultBaseUrl else profile.normalizeBase(raw)
        }

        fun useCustomMirror(site: SiteType): Boolean =
            sp.getBoolean(key(K.USE_CUSTOM_MIRROR_SITE, site), false)

        fun customMirror(site: SiteType): String =
            sp.getString(key(K.CUSTOM_MIRROR_SITE, site), "").orEmpty()

        fun appendCustomPath(site: SiteType): Boolean =
            sp.getBoolean(key(K.APPEND_CUSTOM_MIRROR_PATH, site), true)

        fun customMirrorHost(site: SiteType): String? {
            if (!useCustomMirror(site)) return null
            return customMirror(site).trim().toHttpUrlOrNull()?.host
        }

        private fun rootOf(url: String): String {
            val parsed = url.toHttpUrlOrNull() ?: return url
            return parsed.newBuilder().encodedPath("/").query(null).fragment(null).build().toString()
        }

        fun baseUrl(site: SiteType): String {
            val custom = customMirror(site).trim()
            if (useCustomMirror(site) && custom.isNotBlank()) {
                val url = if (appendCustomPath(site)) custom else rootOf(custom)
                return env.profile(site).normalizeBase(url)
            }
            return selectedMirrorUrl(site)
        }

        fun knownHosts(site: SiteType, defaults: List<String>): Array<String> {
            val current = baseUrl(site).toHttpUrlOrNull()?.host
            return (defaults + listOfNotNull(current)).distinct().toTypedArray()
        }

        fun homeUrl(site: SiteType): String {
            val custom = customMirror(site).trim()
            if (useCustomMirror(site) && custom.isNotBlank()) return custom
            val base = baseUrl(site)
            return if (site == SiteType.JAVCHU) base.trimEnd('/') else base
        }

        fun displayUrl(site: SiteType): String {
            val custom = customMirror(site).trim()
            if (useCustomMirror(site) && custom.isNotBlank()) return "$custom (Custom)"
            return baseUrl(site)
        }

        private fun proxyOwned(site: SiteType): Boolean =
            site == SiteType.HANIME || sp.contains(key(K.PROXY_TYPE, site))

        private fun proxySite(site: SiteType): SiteType =
            if (proxyOwned(site)) site else SiteType.HANIME

        fun isProxyInherited(site: SiteType): Boolean = !proxyOwned(site)

        fun proxyType(site: SiteType): Int =
            sp.getInt(key(K.PROXY_TYPE, proxySite(site)), HProxySelector.TYPE_SYSTEM)

        fun proxyIp(site: SiteType): String =
            sp.getString(key(K.PROXY_IP, proxySite(site)), "").orEmpty()

        fun proxyPort(site: SiteType): Int =
            sp.getInt(key(K.PROXY_PORT, proxySite(site)), -1)

        private fun dohOwned(site: SiteType): Boolean =
            site == SiteType.HANIME || sp.contains(key(K.USE_DOH, site))

        private fun dohSite(site: SiteType): SiteType =
            if (dohOwned(site)) site else SiteType.HANIME

        fun isDohInherited(site: SiteType): Boolean = !dohOwned(site)

        fun useDoH(site: SiteType): Boolean =
            sp.getBoolean(key(K.USE_DOH, dohSite(site)), false)

        fun dohPreset(site: SiteType): String =
            sp.getString(key(K.DOH_PRESET, dohSite(site)), "alidns") ?: "alidns"

        fun dohCustomUrl(site: SiteType): String =
            sp.getString(key(K.DOH_CUSTOM_URL, dohSite(site)), "").orEmpty()

        fun dohBootstrapIps(site: SiteType): String =
            sp.getString(key(K.DOH_BOOTSTRAP_IPS, dohSite(site)), "").orEmpty()

        fun dohTimeoutSeconds(site: SiteType): Int =
            sp.getInt(key(K.DOH_TIMEOUT_SECONDS, dohSite(site)), 10)

        private fun hostsSite(site: SiteType): SiteType =
            if (site == SiteType.JAVCHU && !sp.contains(key(K.USE_BUILT_IN_HOSTS, site)))
                SiteType.HANIME else site

        fun useBuiltInHosts(site: SiteType): Boolean =
            sp.getBoolean(key(K.USE_BUILT_IN_HOSTS, hostsSite(site)), false)

        fun customHostsData(site: SiteType): String =
            sp.getString(key(K.CUSTOM_HOSTS_DATA, hostsSite(site)), "").orEmpty()
    }

    // ---------------------------------------------------------------- comparison

    private val defaults = listOf("a.example", "b.example")

    private fun assertEquivalent(label: String, fixture: Map<String, Any>) {
        val old = LegacySiteNetworkPrefs(FakeSp(fixture), env)
        val snap = SettingsSnapshot.of(fixture)
        // The snapshot must not lose any key the rules read.
        for (site in SiteType.entries) {
            fun <T> same(fn: String, expected: T, actual: T) =
                assertEquals("$label | $site.$fn", expected, actual)
            same("selectedMirrorUrl", old.selectedMirrorUrl(site), SiteNetworkLogic.selectedMirrorUrl(snap, env, site))
            same("useCustomMirror", old.useCustomMirror(site), SiteNetworkLogic.useCustomMirror(snap, site))
            same("customMirror", old.customMirror(site), SiteNetworkLogic.customMirror(snap, site))
            same("appendCustomPath", old.appendCustomPath(site), SiteNetworkLogic.appendCustomPath(snap, site))
            same("customMirrorHost", old.customMirrorHost(site), SiteNetworkLogic.customMirrorHost(snap, site))
            same("baseUrl", old.baseUrl(site), SiteNetworkLogic.baseUrl(snap, env, site))
            same("knownHosts", old.knownHosts(site, defaults).toList(),
                SiteNetworkLogic.knownHosts(snap, env, site, defaults).toList())
            same("homeUrl", old.homeUrl(site), SiteNetworkLogic.homeUrl(snap, env, site))
            same("displayUrl", old.displayUrl(site), SiteNetworkLogic.displayUrl(snap, env, site))
            same("isProxyInherited", old.isProxyInherited(site), SiteNetworkLogic.isProxyInherited(snap, site))
            same("proxyType", old.proxyType(site), SiteNetworkLogic.proxyType(snap, site))
            same("proxyIp", old.proxyIp(site), SiteNetworkLogic.proxyIp(snap, site))
            same("proxyPort", old.proxyPort(site), SiteNetworkLogic.proxyPort(snap, site))
            same("isDohInherited", old.isDohInherited(site), SiteNetworkLogic.isDohInherited(snap, site))
            same("useDoH", old.useDoH(site), SiteNetworkLogic.useDoH(snap, site))
            same("dohPreset", old.dohPreset(site), SiteNetworkLogic.dohPreset(snap, site))
            same("dohCustomUrl", old.dohCustomUrl(site), SiteNetworkLogic.dohCustomUrl(snap, site))
            same("dohBootstrapIps", old.dohBootstrapIps(site), SiteNetworkLogic.dohBootstrapIps(snap, site))
            same("dohTimeoutSeconds", old.dohTimeoutSeconds(site), SiteNetworkLogic.dohTimeoutSeconds(snap, site))
            same("useBuiltInHosts", old.useBuiltInHosts(site), SiteNetworkLogic.useBuiltInHosts(snap, site))
            same("customHostsData", old.customHostsData(site), SiteNetworkLogic.customHostsData(snap, site))
            // key naming used by every setter
            for (base in listOf(K.PROXY_TYPE, K.USE_DOH, K.USE_BUILT_IN_HOSTS, K.CUSTOM_HOSTS_DATA)) {
                same("key($base)", old.key(base, site), SiteNetworkLogic.key(base, site))
            }
            same("mirrorKey", old.mirrorKey(site), SiteNetworkLogic.mirrorKey(site))
        }
    }

    // ---------------------------------------------------------------- fixtures

    private val booleanBases = listOf(
        K.USE_CUSTOM_MIRROR_SITE, K.APPEND_CUSTOM_MIRROR_PATH, K.USE_DOH, K.USE_BUILT_IN_HOSTS,
    )
    private val intBases = listOf(K.PROXY_TYPE, K.PROXY_PORT, K.DOH_TIMEOUT_SECONDS)
    private val stringBases = listOf(
        K.CUSTOM_MIRROR_SITE, K.PROXY_IP, K.DOH_PRESET, K.DOH_CUSTOM_URL, K.DOH_BOOTSTRAP_IPS,
        K.CUSTOM_HOSTS_DATA,
    )
    private val strings = listOf(
        "", " ", "alidns", "1.2.3.4", "https://custom.example/path/x?q=1#frag", "https://javchu.com/home",
        "https://b.example", "https://b.example/", "not a url", "  https://c.example/a  ", "a=b,c=d",
    )
    private val ints = listOf(-1, 0, 1, 2, 3, 7, 70, 8080)

    private fun allKeysOf(site: SiteType): List<Pair<String, Char>> {
        val result = ArrayList<Pair<String, Char>>()
        fun add(base: String, t: Char) =
            result.add((if (site == SiteType.HANIME) base else base + "__" + site.name.lowercase()) to t)
        booleanBases.forEach { add(it, 'b') }
        intBases.forEach { add(it, 'i') }
        stringBases.forEach { add(it, 's') }
        result.add(SiteNetworkLogic.mirrorKey(site) to 's')
        if (site == SiteType.HANIME) {
            result.add("last_hanime_domain" to 's')
            result.add(K.SELECTED_BASE_URL to 's')
        }
        return result
    }

    private fun randomFixture(random: Random, density: Double): Map<String, Any> {
        val map = LinkedHashMap<String, Any>()
        for (site in SiteType.entries) {
            for ((key, type) in allKeysOf(site)) {
                if (random.nextDouble() > density) continue
                map[key] = when (type) {
                    'b' -> random.nextBoolean()
                    'i' -> ints[random.nextInt(ints.size)]
                    else -> strings[random.nextInt(strings.size)]
                }
            }
        }
        return map
    }

    // ---------------------------------------------------------------- tests

    @Test
    fun emptyFixture() = assertEquivalent("empty", emptyMap())

    @Test
    fun hanimeOnlyProxyIsInheritedBySitesWithoutOwnKey() {
        val f = mapOf(
            K.PROXY_TYPE to 2, K.PROXY_IP to "9.9.9.9", K.PROXY_PORT to 7,
            K.USE_DOH to true, K.DOH_PRESET to "cloudflare",
        )
        assertEquivalent("hanime-only", f)
        // spot-check the rule itself, not just old == new
        val snap = SettingsSnapshot.of(f)
        assertTrue(SiteNetworkLogic.isProxyInherited(snap, SiteType.THOTVID))
        assertEquals(2, SiteNetworkLogic.proxyType(snap, SiteType.THOTVID))
        assertEquals(true, SiteNetworkLogic.useDoH(snap, SiteType.COSER))
    }

    @Test
    fun siteOwningProxyKeyDoesNotInherit() {
        val f = mapOf(
            K.PROXY_TYPE to 2, K.PROXY_IP to "9.9.9.9", K.PROXY_PORT to 7,
            "proxy_type__thotvid" to 1,
        )
        assertEquivalent("owns-proxy", f)
        val snap = SettingsSnapshot.of(f)
        assertEquals(false, SiteNetworkLogic.isProxyInherited(snap, SiteType.THOTVID))
        assertEquals(1, SiteNetworkLogic.proxyType(snap, SiteType.THOTVID))
        assertEquals("", SiteNetworkLogic.proxyIp(snap, SiteType.THOTVID)) // ip comes from its own (absent) key
    }

    @Test
    fun javchuHostsInheritUntilItsOwnKeyExists() {
        val inherit = mapOf(K.USE_BUILT_IN_HOSTS to true, K.CUSTOM_HOSTS_DATA to "h")
        assertEquivalent("javchu-inherit", inherit)
        assertEquals(true, SiteNetworkLogic.useBuiltInHosts(SettingsSnapshot.of(inherit), SiteType.JAVCHU))
        val own = inherit + ("use_built_in_hosts__javchu" to false)
        assertEquivalent("javchu-own", own)
        assertEquals(false, SiteNetworkLogic.useBuiltInHosts(SettingsSnapshot.of(own), SiteType.JAVCHU))
        // every other site owns its hosts: never inherits
        assertEquals(false, SiteNetworkLogic.useBuiltInHosts(SettingsSnapshot.of(inherit), SiteType.COSER))
    }

    @Test
    fun hanimeJavchuDomainFallsBackToLastHanimeDomain() {
        val f = mapOf(K.DOMAIN_NAME to "https://javchu.com/", "last_hanime_domain" to "https://hanime1.me")
        assertEquivalent("javchu.com redirect", f)
        assertEquals(
            "https://hanime1.me/",
            SiteNetworkLogic.selectedMirrorUrl(SettingsSnapshot.of(f), env, SiteType.HANIME)
        )
        // no fallback value: default base url
        assertEquivalent("javchu.com no fallback", mapOf(K.DOMAIN_NAME to "https://javchu.com/"))
    }

    @Test
    fun onAirAndStrawberryUseTheirDelegatedMirror() {
        val f = mapOf("site_base_url__onair" to "https://ignored.example", "site_base_url__strawberry" to "https://x.example")
        assertEquivalent("delegated", f)
        val snap = SettingsSnapshot.of(f)
        assertEquals("https://onair-delegated.example/", SiteNetworkLogic.selectedMirrorUrl(snap, env, SiteType.ONAIR))
    }

    @Test
    fun customMirrorVariants() {
        for (append in listOf(true, false)) for (enabled in listOf(true, false)) for (url in strings) {
            val f = mapOf(
                K.USE_CUSTOM_MIRROR_SITE to enabled, K.CUSTOM_MIRROR_SITE to url,
                K.APPEND_CUSTOM_MIRROR_PATH to append,
                "use_custom_mirror_site__coser" to enabled, "custom_mirror_site__coser" to url,
                "append_custom_mirror_path__coser" to append,
            )
            assertEquivalent("custom $enabled/$append/$url", f)
        }
    }

    @Test
    fun randomFixturesAcrossAllSitesAndFunctions() {
        val random = Random(20260312)
        repeat(300) { i ->
            val density = listOf(0.1, 0.35, 0.7, 1.0)[i % 4]
            assertEquivalent("random#$i(d=$density)", randomFixture(random, density))
        }
    }

    @Test
    fun snapshotKeepsEveryNetworkKeyThatTheRulesRead() {
        // If SettingsKeys.isManaged dropped a network key, "key present" (inheritance) would change.
        val random = Random(7)
        val f = randomFixture(random, 1.0)
        val snap = SettingsSnapshot.of(f)
        assertEquals(f.keys, snap.toMap().keys)
    }
}
