package com.yenaly.han1meviewer.SitesHub.Coser.data.remote

import com.yenaly.han1meviewer.SitesHub.Coser.cloudflare.CoserCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Coser.cloudflare.CoserCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object CoserNetwork : SiteNetwork<CoserService>(
    serviceClass = CoserService::class.java,
    baseUrlProvider = { CoserConstants.BASE_URL },
    cookieKey = "coser",
    cloudflareCookies = CoserCloudflareCookieManager,
    cloudflareInterceptor = { CoserCloudflareInterceptor(it) },
    defaultStreamReferer = { CoserConstants.STREAM_REFERER },
)
