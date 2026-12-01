package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare.HornySimpCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare.HornySimpCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object HornySimpNetwork : SiteNetwork<HornySimpService>(
    serviceClass = HornySimpService::class.java,
    baseUrlProvider = { HornySimpConstants.BASE_URL },
    cookieKey = "hornysimp",
    cloudflareCookies = HornySimpCloudflareCookieManager,
    cloudflareInterceptor = { HornySimpCloudflareInterceptor(it) },
)
