package com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote

import com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare.XXXTubeCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare.XXXTubeCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object XXXTubeNetwork : SiteNetwork<XXXTubeService>(
    serviceClass = XXXTubeService::class.java,
    baseUrlProvider = { XXXTubeConstants.BASE_URL },
    cookieKey = "xxxtube",
    cloudflareCookies = XXXTubeCloudflareCookieManager,
    cloudflareInterceptor = { XXXTubeCloudflareInterceptor(it) },
)
