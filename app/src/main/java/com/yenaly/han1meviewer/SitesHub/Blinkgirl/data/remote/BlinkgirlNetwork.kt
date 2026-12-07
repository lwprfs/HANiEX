package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare.BlinkgirlCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare.BlinkgirlCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class BlinkgirlNetwork @Inject constructor(
    cookieManager: BlinkgirlCloudflareCookieManager,
) : SiteNetwork<BlinkgirlService>(
    serviceClass = BlinkgirlService::class.java,
    baseUrlProvider = { BlinkgirlConstants.BASE_URL },
    cookieKey = "blinkgirl",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { BlinkgirlCloudflareInterceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BlinkgirlConstants.REFERER,
        "Origin" to BlinkgirlConstants.BASE_URL,
        "Accept" to "*/*",
    )

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BlinkgirlNetwork = SiteNetworkEntryPoint.get(applicationContext).blinkgirlNetwork()
    }
}
