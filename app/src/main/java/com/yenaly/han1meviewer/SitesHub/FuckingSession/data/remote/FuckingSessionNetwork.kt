package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote

import com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare.FuckingSessionCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare.FuckingSessionCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object FuckingSessionNetwork : SiteNetwork<FuckingSessionService>(
    serviceClass = FuckingSessionService::class.java,
    baseUrlProvider = { FuckingSessionConstants.BASE_URL },
    cookieKey = "fuckingsession",
    cloudflareCookies = FuckingSessionCloudflareCookieManager,
    cloudflareInterceptor = { FuckingSessionCloudflareInterceptor(it) },
)
