package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare.FuckingSessionCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare.FuckingSessionCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class FuckingSessionNetwork @Inject constructor(
    cookieManager: FuckingSessionCloudflareCookieManager,
) : SiteNetwork<FuckingSessionService>(
    serviceClass = FuckingSessionService::class.java,
    baseUrlProvider = { FuckingSessionConstants.BASE_URL },
    cookieKey = "fuckingsession",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { FuckingSessionCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): FuckingSessionNetwork = SiteNetworkEntryPoint.get(applicationContext).fuckingSessionNetwork()
    }
}
