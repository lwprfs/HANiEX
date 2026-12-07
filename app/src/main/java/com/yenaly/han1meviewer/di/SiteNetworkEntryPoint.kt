package com.yenaly.han1meviewer.di

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare.BlinkgirlCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlNetwork
import com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare.BuonduaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Buondua.data.remote.BuonduaNetwork
import com.yenaly.han1meviewer.SitesHub.Coomer.data.remote.CoomerNetwork
import com.yenaly.han1meviewer.SitesHub.Coser.cloudflare.CoserCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Coser.data.remote.CoserNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare.CosplayboobsCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote.CosplayboobsNetwork
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare.CosplayteleCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote.CosplayteleNetwork
import com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare.FuckingSessionCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionNetwork
import com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare.FullVideosCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote.FullVideosNetwork
import com.yenaly.han1meviewer.SitesHub.HentaiMama.cloudflare.HentaiMamaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare.HornySimpCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare.JavDockCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavDock.data.remote.JavDockNetwork
import com.yenaly.han1meviewer.SitesHub.JavGuru.cloudflare.JavGuruCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote.JavGuruNetwork
import com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare.JavMostCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavMost.data.remote.JavMostNetwork
import com.yenaly.han1meviewer.SitesHub.PerverZija.cloudflare.PerverZijaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote.PerverZijaNetwork
import com.yenaly.han1meviewer.SitesHub.RouVideo.cloudflare.RouVideoCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare.SupJavCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork
import com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare.ThotvidCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote.ThotvidNetwork
import com.yenaly.han1meviewer.SitesHub.Wumaobi.cloudflare.WumaobiCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.XHamster.cloudflare.XHamsterCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare.XXXTubeCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote.XXXTubeNetwork
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Bridge for per-site network classes and Cloudflare cookie stores that are injectable but are
 * still reached from code that is not (objects, composables). Remove together with the matching
 * companion `get()` once every caller injects them.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SiteNetworkEntryPoint {
    fun blinkgirlCloudflareCookieManager(): BlinkgirlCloudflareCookieManager
    fun blinkgirlNetwork(): BlinkgirlNetwork
    fun buonduaCloudflareCookieManager(): BuonduaCloudflareCookieManager
    fun buonduaNetwork(): BuonduaNetwork
    fun coomerNetwork(): CoomerNetwork
    fun coserCloudflareCookieManager(): CoserCloudflareCookieManager
    fun coserNetwork(): CoserNetwork
    fun cosplayboobsCloudflareCookieManager(): CosplayboobsCloudflareCookieManager
    fun cosplayboobsNetwork(): CosplayboobsNetwork
    fun cosplayteleCloudflareCookieManager(): CosplayteleCloudflareCookieManager
    fun cosplayteleNetwork(): CosplayteleNetwork
    fun fuckingSessionCloudflareCookieManager(): FuckingSessionCloudflareCookieManager
    fun fuckingSessionNetwork(): FuckingSessionNetwork
    fun fullVideosCloudflareCookieManager(): FullVideosCloudflareCookieManager
    fun fullVideosNetwork(): FullVideosNetwork
    fun hentaiMamaCloudflareCookieManager(): HentaiMamaCloudflareCookieManager
    fun hornySimpCloudflareCookieManager(): HornySimpCloudflareCookieManager
    fun hornySimpNetwork(): HornySimpNetwork
    fun javDockCloudflareCookieManager(): JavDockCloudflareCookieManager
    fun javDockNetwork(): JavDockNetwork
    fun javGuruCloudflareCookieManager(): JavGuruCloudflareCookieManager
    fun javGuruNetwork(): JavGuruNetwork
    fun javMostCloudflareCookieManager(): JavMostCloudflareCookieManager
    fun javMostNetwork(): JavMostNetwork
    fun perverZijaCloudflareCookieManager(): PerverZijaCloudflareCookieManager
    fun perverZijaNetwork(): PerverZijaNetwork
    fun rouVideoCloudflareCookieManager(): RouVideoCloudflareCookieManager
    fun supJavCloudflareCookieManager(): SupJavCloudflareCookieManager
    fun supJavNetwork(): SupJavNetwork
    fun thotvidCloudflareCookieManager(): ThotvidCloudflareCookieManager
    fun thotvidNetwork(): ThotvidNetwork
    fun wumaobiCloudflareCookieManager(): WumaobiCloudflareCookieManager
    fun xHamsterCloudflareCookieManager(): XHamsterCloudflareCookieManager
    fun xXXTubeCloudflareCookieManager(): XXXTubeCloudflareCookieManager
    fun xXXTubeNetwork(): XXXTubeNetwork

    companion object {
        fun get(context: Context): SiteNetworkEntryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                SiteNetworkEntryPoint::class.java,
            )
    }
}
