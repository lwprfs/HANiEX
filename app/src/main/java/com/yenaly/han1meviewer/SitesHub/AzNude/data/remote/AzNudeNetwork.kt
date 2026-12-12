package com.yenaly.han1meviewer.SitesHub.AzNude.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.AzNude.cloudflare.AzNudeCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.AzNude.cloudflare.AzNudeCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class AzNudeNetwork @Inject constructor(
    cookieManager: AzNudeCloudflareCookieManager,
) : SiteNetwork<AzNudeService>(
    serviceClass = AzNudeService::class.java,
    baseUrlProvider = { AzNudeConstants.BASE_URL },
    cookieKey = "aznude",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { AzNudeCloudflareInterceptor(it) },
) {

    companion object {
        fun get(): AzNudeNetwork = SiteNetworkEntryPoint.get(applicationContext).azNudeNetwork()
    }
}
