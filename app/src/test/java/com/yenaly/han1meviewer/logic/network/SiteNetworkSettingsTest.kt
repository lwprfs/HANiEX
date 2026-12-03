package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.prefs.SettingsSnapshot
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys as K
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

class SiteNetworkSettingsTest {

    private fun key(base: String, site: SiteType) = SiteNetworkLogic.key(base, site)

    private fun apply(s: SettingsSnapshot, changes: Map<String, Any?>) = s.with(changes)

    private fun randomFixture(random: Random, density: Double): Map<String, Any> {
        val m = LinkedHashMap<String, Any>()
        fun maybe(k: String, v: Any) { if (random.nextDouble() < density) m[k] = v }
        for (site in SiteType.entries) {
            maybe(key(K.PROXY_TYPE, site), random.nextInt(0, 4))
            maybe(key(K.PROXY_IP, site), "10.0.0.${random.nextInt(255)}")
            maybe(key(K.PROXY_PORT, site), random.nextInt(1, 65535))
            maybe(key(K.USE_DOH, site), random.nextBoolean())
            maybe(key(K.DOH_PRESET, site), listOf("alidns", "cloudflare", "custom").random(random))
            maybe(key(K.DOH_CUSTOM_URL, site), "https://doh.example/${random.nextInt(9)}")
            maybe(key(K.DOH_BOOTSTRAP_IPS, site), "1.1.1.${random.nextInt(9)}")
            maybe(key(K.DOH_TIMEOUT_SECONDS, site), random.nextInt(1, 60))
            maybe(key(K.USE_BUILT_IN_HOSTS, site), random.nextBoolean())
            maybe(key(K.CUSTOM_HOSTS_DATA, site), "h${random.nextInt(9)}")
            maybe(key(K.USE_CUSTOM_MIRROR_SITE, site), random.nextBoolean())
            maybe(key(K.CUSTOM_MIRROR_SITE, site), "https://m${random.nextInt(9)}.example/")
            maybe(key(K.APPEND_CUSTOM_MIRROR_PATH, site), random.nextBoolean())
            maybe(SiteNetworkLogic.mirrorKey(site), "https://mirror${random.nextInt(9)}.example/")
        }
        return m
    }

    @Test
    fun modelAgreesWithTheKeyPresenceRulesForEverySiteAndRandomFixtures() {
        val random = Random(20261203)
        repeat(300) { i ->
            val s = SettingsSnapshot.of(randomFixture(random, listOf(0.1, 0.4, 0.7, 1.0)[i % 4]))
            val hanime = SiteNetworkSettingsMapper.read(s, SiteType.HANIME)
            assertTrue(hanime.proxy != null && hanime.doh != null && hanime.hosts != null)
            for (site in SiteType.entries) {
                val m = SiteNetworkSettingsMapper.read(s, site)
                // null <=> inherited, exactly as SiteNetworkLogic says
                assertEquals("proxy inherit $site #$i", SiteNetworkLogic.isProxyInherited(s, site), m.proxy == null)
                assertEquals("doh inherit $site #$i", SiteNetworkLogic.isDohInherited(s, site), m.doh == null)
                // and the effective values equal what SiteNetworkLogic returns
                val p = SiteNetworkSettingsMapper.effectiveProxy(m, hanime)
                assertEquals(SiteNetworkLogic.proxyType(s, site), p.type)
                assertEquals(SiteNetworkLogic.proxyIp(s, site), p.ip)
                assertEquals(SiteNetworkLogic.proxyPort(s, site), p.port)
                val d = SiteNetworkSettingsMapper.effectiveDoh(m, hanime)
                assertEquals(SiteNetworkLogic.useDoH(s, site), d.enabled)
                assertEquals(SiteNetworkLogic.dohPreset(s, site), d.preset)
                assertEquals(SiteNetworkLogic.dohCustomUrl(s, site), d.customUrl)
                assertEquals(SiteNetworkLogic.dohBootstrapIps(s, site), d.bootstrapIps)
                assertEquals(SiteNetworkLogic.dohTimeoutSeconds(s, site), d.timeoutSeconds)
                val h = SiteNetworkSettingsMapper.effectiveHosts(m, hanime)
                assertEquals(SiteNetworkLogic.useBuiltInHosts(s, site), h.useBuiltIn)
                assertEquals(SiteNetworkLogic.customHostsData(s, site), h.customHostsData)
                // only Javchu can have inherited hosts
                if (site != SiteType.JAVCHU) assertNotNullHosts(m)
            }
        }
    }

    private fun assertNotNullHosts(m: SiteNetworkSettings) =
        assertTrue("${m.site} owns hosts", m.hosts != null)

    @Test
    fun readToChangesRoundTripsForEverySite() {
        val random = Random(99)
        repeat(100) { i ->
            val s = SettingsSnapshot.of(randomFixture(random, listOf(0.3, 0.8, 1.0)[i % 3]))
            for (site in SiteType.entries) {
                val before = SiteNetworkSettingsMapper.read(s, site)
                val after = SiteNetworkSettingsMapper.read(
                    apply(s, SiteNetworkSettingsMapper.toChanges(before)), site
                )
                assertEquals("$site #$i", before, after)
            }
        }
    }

    @Test
    fun aNullGroupRemovesItsKeysSoTheSiteInheritsAgain() {
        val site = SiteType.THOTVID
        val s = SettingsSnapshot.of(
            mapOf(
                key(K.PROXY_TYPE, site) to 2, key(K.PROXY_IP, site) to "1.2.3.4",
                key(K.PROXY_PORT, site) to 8, key(K.USE_DOH, site) to true,
            )
        )
        val owned = SiteNetworkSettingsMapper.read(s, site)
        assertTrue(owned.proxy != null && owned.doh != null)
        val inheriting = owned.copy(proxy = null, doh = null)
        val next = apply(s, SiteNetworkSettingsMapper.toChanges(inheriting))
        assertTrue(SiteNetworkLogic.isProxyInherited(next, site))
        assertTrue(SiteNetworkLogic.isDohInherited(next, site))
        for (base in SiteNetworkSettingsMapper.groupBases.getValue("proxy") +
                SiteNetworkSettingsMapper.groupBases.getValue("doh")) {
            assertFalse(key(base, site) in next)
        }
    }

    @Test
    fun javchuHostsInheritUntilItsOwnKeyExists() {
        val s = SettingsSnapshot.of(mapOf(key(K.USE_BUILT_IN_HOSTS, SiteType.HANIME) to true))
        assertNull(SiteNetworkSettingsMapper.read(s, SiteType.JAVCHU).hosts)
        val own = SiteNetworkSettingsMapper.read(s, SiteType.JAVCHU)
            .copy(hosts = HostsGroup(false, "x"))
        val next = apply(s, SiteNetworkSettingsMapper.toChanges(own))
        assertEquals(HostsGroup(false, "x"), SiteNetworkSettingsMapper.read(next, SiteType.JAVCHU).hosts)
    }

    @Test
    fun hanime1WritesAlsoMirrorSelectedBaseUrl() {
        val m = SiteNetworkSettingsMapper.read(SettingsSnapshot.EMPTY, SiteType.HANIME)
            .copy(selectedMirrorRaw = "https://hanime1.me/")
        val c = SiteNetworkSettingsMapper.toChanges(m)
        assertEquals("https://hanime1.me/", c[K.DOMAIN_NAME])
        assertEquals("https://hanime1.me/", c[K.SELECTED_BASE_URL])
    }

    @Test
    fun invalidInheritanceIsRejected() {
        val empty = SettingsSnapshot.EMPTY
        val hanime = SiteNetworkSettingsMapper.read(empty, SiteType.HANIME)
        try {
            SiteNetworkSettingsMapper.toChanges(hanime.copy(proxy = null)); fail("hanime proxy null")
        } catch (_: IllegalArgumentException) {}
        val coser = SiteNetworkSettingsMapper.read(empty, SiteType.COSER)
        try {
            SiteNetworkSettingsMapper.toChanges(coser.copy(hosts = null)); fail("coser hosts null")
        } catch (_: IllegalArgumentException) {}
    }
}
