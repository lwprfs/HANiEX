package com.yenaly.han1meviewer.SitesHub.JavMost.data.remote

import com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare.JavMostCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare.JavMostCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object JavMostNetwork : SiteNetwork<JavMostService>(
    serviceClass = JavMostService::class.java,
    baseUrlProvider = { JavMostConstants.BASE_URL },
    cookieKey = "javmost",
    cloudflareCookies = JavMostCloudflareCookieManager,
    cloudflareInterceptor = { JavMostCloudflareInterceptor(it) },
)
