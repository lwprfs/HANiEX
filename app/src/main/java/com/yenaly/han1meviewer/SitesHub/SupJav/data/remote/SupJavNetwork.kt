package com.yenaly.han1meviewer.SitesHub.SupJav.data.remote

import com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare.SupJavCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare.SupJavCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object SupJavNetwork : SiteNetwork<SupJavService>(
    serviceClass = SupJavService::class.java,
    baseUrlProvider = { SupJavConstants.BASE_URL },
    cookieKey = "supjav",
    cloudflareCookies = SupJavCloudflareCookieManager,
    cloudflareInterceptor = { SupJavCloudflareInterceptor(it) },
)
