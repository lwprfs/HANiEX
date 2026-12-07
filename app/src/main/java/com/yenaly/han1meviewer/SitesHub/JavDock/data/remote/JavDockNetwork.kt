package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare.JavDockCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare.JavDockCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class JavDockNetwork @Inject constructor(
    cookieManager: JavDockCloudflareCookieManager,
) : SiteNetwork<JavDockService>(
    serviceClass = JavDockService::class.java,
    baseUrlProvider = { JavDockConstants.BASE_URL },
    cookieKey = "javdock",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { JavDockCloudflareInterceptor(it) },
    defaultStreamReferer = { JavDockConstants.PLAYER_ORIGIN + "/" },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavDockNetwork = SiteNetworkEntryPoint.get(applicationContext).javDockNetwork()
    }
}
