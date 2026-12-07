package com.yenaly.han1meviewer.SitesHub.Coser.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Coser.cloudflare.CoserCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Coser.cloudflare.CoserCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CoserNetwork @Inject constructor(
    cookieManager: CoserCloudflareCookieManager,
) : SiteNetwork<CoserService>(
    serviceClass = CoserService::class.java,
    baseUrlProvider = { CoserConstants.BASE_URL },
    cookieKey = "coser",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { CoserCloudflareInterceptor(it) },
    defaultStreamReferer = { CoserConstants.STREAM_REFERER },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CoserNetwork = SiteNetworkEntryPoint.get(applicationContext).coserNetwork()
    }
}
