package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare.HornySimpCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare.HornySimpCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class HornySimpNetwork @Inject constructor(
    cookieManager: HornySimpCloudflareCookieManager,
) : SiteNetwork<HornySimpService>(
    serviceClass = HornySimpService::class.java,
    baseUrlProvider = { HornySimpConstants.BASE_URL },
    cookieKey = "hornysimp",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { HornySimpCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): HornySimpNetwork = SiteNetworkEntryPoint.get(applicationContext).hornySimpNetwork()
    }
}
