package com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.CamCaps.cloudflare.CamCapsCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.CamCaps.cloudflare.CamCapsCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CamCapsNetwork @Inject constructor(
    cookieManager: CamCapsCloudflareCookieManager,
) : SiteNetwork<CamCapsService>(
    serviceClass = CamCapsService::class.java,
    baseUrlProvider = { CamCapsConstants.BASE_URL },
    cookieKey = "camcaps",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { CamCapsCloudflareInterceptor(it) },
) {

    companion object {
        fun get(): CamCapsNetwork = SiteNetworkEntryPoint.get(applicationContext).camCapsNetwork()
    }
}
