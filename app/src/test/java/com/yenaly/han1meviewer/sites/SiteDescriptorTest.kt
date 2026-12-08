package com.yenaly.han1meviewer.sites

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeDescriptor
import com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderDescriptor
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaDescriptor
import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvDescriptor
import com.yenaly.han1meviewer.ui.component.SiteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteDescriptorTest {

    @Test
    fun defaultsAreDerivedFromTheDisplayNameAndSiteType() {
        val d = SiteDescriptor(
            siteType = SiteType.COSPLAYPORNTUBE,
            displayName = "Cosplay Porn-Tube",
            category = SiteCategory.VIDEO_PLATFORM,
            logoRes = 1,
            descriptionRes = 2,
            accentColor = androidx.compose.ui.graphics.Color.Red,
            defaultUrls = listOf("https://example.com"),
        )
        assertEquals("CosplayPornTube", d.downloadFolder)
        assertEquals("cosplayporntube", d.checkInKey)
        assertEquals("Cosplay Porn-Tube", d.downloadGroupName)
    }

    /** These two values are on-disk / backup contracts and must never change. */
    @Test
    fun cosplayPornTubeKeepsItsStoredContracts() {
        val d = CosplayPornTubeDescriptor.descriptor
        assertEquals("CosplayPornTube", d.downloadFolder)
        assertEquals("cosplayporntube", d.checkInKey)
        assertEquals(SiteCategory.VIDEO_PLATFORM, d.category)
        assertTrue(d.supportsSubscriptions && d.usesPagesTab)
    }

    @Test
    fun behaviorDefaultsToNothing() {
        val b = SiteBehavior()
        assertNull(b.homeRoute)
        assertNull(b.navHost)
        assertNull(b.history)
        assertNull(b.downloads)
        assertNull(CosplayPornTubeDescriptor.descriptor.behavior.history)
    }

    /** Without Hilt (unit tests, early start-up) every behaviour lookup answers "nothing". */
    @Test
    fun registryBehaviourLookupsNeverThrowWithoutHilt() {
        val site = SiteType.COSPLAYPORNTUBE
        assertNull(SiteRegistry.homeRoute(site))
        assertNull(SiteRegistry.history(site))
        assertNull(SiteRegistry.downloadClient(site))
        assertTrue(SiteRegistry.historySites().isEmpty())
        assertTrue(SiteRegistry.downloadHeaders(site, "x").isEmpty())
        SiteRegistry.rebuildNetwork(site)
        SiteRegistry.rebuildAllNetworks()
    }

    /** MissAV, HentaiMama and FapFolder moved from hard-coded branches: their stored values must not change. */
    @Test
    fun migratedCoreSitesKeepTheirStoredContracts() {
        val missav = MissAvDescriptor.descriptor
        assertEquals("MissAV", missav.downloadFolder)
        assertEquals("missav", missav.checkInKey)
        assertEquals("MissAV", missav.downloadGroupName)
        assertEquals(SiteCategory.JAV, missav.category)
        assertTrue(missav.trailingSlash && missav.cloudflareFronted && missav.gridColumnsSetting)
        assertTrue(missav.supportsSubscriptions && !missav.usesPagesTab && missav.playlistLongPress)

        val mama = HentaiMamaDescriptor.descriptor
        assertEquals("HentaiMama", mama.downloadFolder)
        assertEquals("hentaimama", mama.checkInKey)
        assertEquals(SiteCategory.ANIME_HENTAI, mama.category)
        assertTrue(!mama.trailingSlash && mama.supportsSubscriptions && mama.usesPagesTab)
        assertTrue(mama.cardDetailSetting && !mama.gridColumnsSetting)

        val fap = FapFolderDescriptor.descriptor
        assertEquals("FapFolder", fap.downloadFolder)
        assertEquals("fapfolder", fap.checkInKey)
        assertEquals(SiteCategory.CREATOR, fap.category)
        assertEquals(listOf("https://fapfolder.club/"), fap.defaultUrls)
        assertTrue(fap.supportsSubscriptions && fap.gridColumnsSetting && !fap.playlistLongPress)
    }

    /** Check-in prefixes still resolve without Hilt (unit tests, early start-up). */
    @Test
    fun checkInKeysResolveWithoutTheRegistry() {
        assertEquals(SiteType.ONAIR, SiteRegistry.siteForCheckInKey("onair"))
        assertEquals(SiteType.MISSAV, SiteRegistry.siteForCheckInKey("missav"))
        assertNull(SiteRegistry.siteForCheckInKey("hanime"))
        assertNull(SiteRegistry.siteForCheckInKey("nosuchsite"))
    }
}
