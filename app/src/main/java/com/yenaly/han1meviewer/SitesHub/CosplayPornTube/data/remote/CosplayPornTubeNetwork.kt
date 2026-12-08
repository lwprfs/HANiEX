package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.cloudflare.CosplayPornTubeCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.cloudflare.CosplayPornTubeCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CosplayPornTubeNetwork @Inject constructor(
    cookieManager: CosplayPornTubeCloudflareCookieManager,
) : SiteNetwork<CosplayPornTubeService>(
    serviceClass = CosplayPornTubeService::class.java,
    baseUrlProvider = { CosplayPornTubeConstants.BASE_URL },
    cookieKey = "cosplayporntube",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { CosplayPornTubeCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayPornTubeNetwork = SiteNetworkEntryPoint.get(applicationContext).cosplayPornTubeNetwork()
    }
}
