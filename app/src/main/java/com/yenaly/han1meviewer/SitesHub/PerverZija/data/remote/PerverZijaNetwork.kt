package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.PerverZija.cloudflare.PerverZijaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.PerverZija.cloudflare.PerverZijaCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class PerverZijaNetwork @Inject constructor(
    cookieManager: PerverZijaCloudflareCookieManager,
) : SiteNetwork<PerverZijaService>(
    serviceClass = PerverZijaService::class.java,
    baseUrlProvider = { PerverZijaConstants.BASE_URL },
    cookieKey = "perverzija",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { PerverZijaCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): PerverZijaNetwork = SiteNetworkEntryPoint.get(applicationContext).perverZijaNetwork()
    }
}
