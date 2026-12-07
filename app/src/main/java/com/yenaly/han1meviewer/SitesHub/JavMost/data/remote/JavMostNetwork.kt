package com.yenaly.han1meviewer.SitesHub.JavMost.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare.JavMostCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare.JavMostCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class JavMostNetwork @Inject constructor(
    cookieManager: JavMostCloudflareCookieManager,
) : SiteNetwork<JavMostService>(
    serviceClass = JavMostService::class.java,
    baseUrlProvider = { JavMostConstants.BASE_URL },
    cookieKey = "javmost",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { JavMostCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavMostNetwork = SiteNetworkEntryPoint.get(applicationContext).javMostNetwork()
    }
}
