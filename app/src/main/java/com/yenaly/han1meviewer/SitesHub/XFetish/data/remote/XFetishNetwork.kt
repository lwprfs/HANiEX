package com.yenaly.han1meviewer.SitesHub.XFetish.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.XFetish.cloudflare.XFetishCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.XFetish.cloudflare.XFetishCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class XFetishNetwork @Inject constructor(
    cookieManager: XFetishCloudflareCookieManager,
) : SiteNetwork<XFetishService>(
    serviceClass = XFetishService::class.java,
    baseUrlProvider = { XFetishConstants.BASE_URL },
    cookieKey = "xfetish",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { XFetishCloudflareInterceptor(it) },
) {

    companion object {
        fun get(): XFetishNetwork = SiteNetworkEntryPoint.get(applicationContext).xfetishNetwork()
    }
}
