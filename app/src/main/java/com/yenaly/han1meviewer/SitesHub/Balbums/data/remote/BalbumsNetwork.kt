package com.yenaly.han1meviewer.SitesHub.Balbums.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Balbums.cloudflare.BalbumsCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Balbums.cloudflare.BalbumsCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class BalbumsNetwork @Inject constructor(
    cookieManager: BalbumsCloudflareCookieManager,
) : SiteNetwork<BalbumsService>(
    serviceClass = BalbumsService::class.java,
    baseUrlProvider = { BalbumsConstants.BASE_URL },
    cookieKey = "balbums",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { BalbumsCloudflareInterceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BalbumsConstants.BUNKR_REFERER,
        "Origin" to BalbumsConstants.BUNKR_URL,
        "Accept" to "*/*",
    )

    companion object {
        fun get(): BalbumsNetwork = SiteNetworkEntryPoint.get(applicationContext).balbumsNetwork()
    }
}
