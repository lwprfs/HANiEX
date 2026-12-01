package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare.BlinkgirlCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare.BlinkgirlCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object BlinkgirlNetwork : SiteNetwork<BlinkgirlService>(
    serviceClass = BlinkgirlService::class.java,
    baseUrlProvider = { BlinkgirlConstants.BASE_URL },
    cookieKey = "blinkgirl",
    cloudflareCookies = BlinkgirlCloudflareCookieManager,
    cloudflareInterceptor = { BlinkgirlCloudflareInterceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BlinkgirlConstants.REFERER,
        "Origin" to BlinkgirlConstants.BASE_URL,
        "Accept" to "*/*",
    )
}
