package com.yenaly.han1meviewer.sites

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeDescriptor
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
}
