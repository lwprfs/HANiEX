package com.yenaly.han1meviewer.SitesHub.Buondua.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare.BuonduaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare.BuonduaCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class BuonduaNetwork @Inject constructor(
    cookieManager: BuonduaCloudflareCookieManager,
) : SiteNetwork<BuonduaService>(
    serviceClass = BuonduaService::class.java,
    baseUrlProvider = { BuonduaConstants.BASE_URL },
    cookieKey = "buondua",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { BuonduaCloudflareInterceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BuonduaConstants.REFERER,
        "Origin" to BuonduaConstants.BASE_URL,
        "Accept" to "*/*",
    )

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BuonduaNetwork = SiteNetworkEntryPoint.get(applicationContext).buonduaNetwork()
    }
}
