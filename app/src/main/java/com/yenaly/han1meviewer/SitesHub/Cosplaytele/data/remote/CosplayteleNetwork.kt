package com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare.CosplayteleCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare.CosplayteleCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CosplayteleNetwork @Inject constructor(
    cookieManager: CosplayteleCloudflareCookieManager,
) : SiteNetwork<CosplayteleService>(
    serviceClass = CosplayteleService::class.java,
    baseUrlProvider = { CosplayteleConstants.BASE_URL },
    cookieKey = "cosplaytele",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { CosplayteleCloudflareInterceptor(it) },
    defaultStreamReferer = { CosplayteleConstants.STREAM_REFERER },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayteleNetwork = SiteNetworkEntryPoint.get(applicationContext).cosplayteleNetwork()
    }
}
