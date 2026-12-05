package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare.JavDockCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare.JavDockCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object JavDockNetwork : SiteNetwork<JavDockService>(
    serviceClass = JavDockService::class.java,
    baseUrlProvider = { JavDockConstants.BASE_URL },
    cookieKey = "javdock",
    cloudflareCookies = JavDockCloudflareCookieManager,
    cloudflareInterceptor = { JavDockCloudflareInterceptor(it) },
    defaultStreamReferer = { JavDockConstants.PLAYER_ORIGIN + "/" },
)
