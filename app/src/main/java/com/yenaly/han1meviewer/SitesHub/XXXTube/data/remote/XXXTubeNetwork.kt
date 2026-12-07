package com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare.XXXTubeCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare.XXXTubeCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class XXXTubeNetwork @Inject constructor(
    cookieManager: XXXTubeCloudflareCookieManager,
) : SiteNetwork<XXXTubeService>(
    serviceClass = XXXTubeService::class.java,
    baseUrlProvider = { XXXTubeConstants.BASE_URL },
    cookieKey = "xxxtube",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { XXXTubeCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): XXXTubeNetwork = SiteNetworkEntryPoint.get(applicationContext).xXXTubeNetwork()
    }
}
