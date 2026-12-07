package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare.CosplayboobsCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare.CosplayboobsCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CosplayboobsNetwork @Inject constructor(
    cookieManager: CosplayboobsCloudflareCookieManager,
) : SiteNetwork<CosplayboobsService>(
    serviceClass = CosplayboobsService::class.java,
    baseUrlProvider = { CosplayboobsConstants.BASE_URL },
    cookieKey = "cosplayboobs",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { CosplayboobsCloudflareInterceptor(it) },
    defaultStreamReferer = { CosplayboobsConstants.STREAM_REFERER },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayboobsNetwork = SiteNetworkEntryPoint.get(applicationContext).cosplayboobsNetwork()
    }
}
