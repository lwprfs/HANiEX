package com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare.ThotvidCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare.ThotvidCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class ThotvidNetwork @Inject constructor(
    cookieManager: ThotvidCloudflareCookieManager,
) : SiteNetwork<ThotvidService>(
    serviceClass = ThotvidService::class.java,
    baseUrlProvider = { ThotvidConstants.BASE_URL },
    cookieKey = "thotvid",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { ThotvidCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): ThotvidNetwork = SiteNetworkEntryPoint.get(applicationContext).thotvidNetwork()
    }
}
