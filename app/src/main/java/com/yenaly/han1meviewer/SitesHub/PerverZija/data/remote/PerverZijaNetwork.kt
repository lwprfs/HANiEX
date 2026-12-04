package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import com.yenaly.han1meviewer.SitesHub.PerverZija.cloudflare.PerverZijaCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.PerverZija.cloudflare.PerverZijaCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object PerverZijaNetwork : SiteNetwork<PerverZijaService>(
    serviceClass = PerverZijaService::class.java,
    baseUrlProvider = { PerverZijaConstants.BASE_URL },
    cookieKey = "perverzija",
    cloudflareCookies = PerverZijaCloudflareCookieManager,
    cloudflareInterceptor = { PerverZijaCloudflareInterceptor(it) },
)
