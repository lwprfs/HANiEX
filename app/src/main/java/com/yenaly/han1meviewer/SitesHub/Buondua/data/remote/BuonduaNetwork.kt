package com.yenaly.han1meviewer.SitesHub.Buondua.data.remote

import com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare.BuonduaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare.BuonduaCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object BuonduaNetwork : SiteNetwork<BuonduaService>(
    serviceClass = BuonduaService::class.java,
    baseUrlProvider = { BuonduaConstants.BASE_URL },
    cookieKey = "buondua",
    cloudflareCookies = BuonduaCloudflareCookieManager,
    cloudflareInterceptor = { BuonduaCloudflareInterceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BuonduaConstants.REFERER,
        "Origin" to BuonduaConstants.BASE_URL,
        "Accept" to "*/*",
    )
}
