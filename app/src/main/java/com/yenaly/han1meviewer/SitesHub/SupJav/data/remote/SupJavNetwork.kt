package com.yenaly.han1meviewer.SitesHub.SupJav.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare.SupJavCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare.SupJavCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class SupJavNetwork @Inject constructor(
    cookieManager: SupJavCloudflareCookieManager,
) : SiteNetwork<SupJavService>(
    serviceClass = SupJavService::class.java,
    baseUrlProvider = { SupJavConstants.BASE_URL },
    cookieKey = "supjav",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { SupJavCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): SupJavNetwork = SiteNetworkEntryPoint.get(applicationContext).supJavNetwork()
    }
}
