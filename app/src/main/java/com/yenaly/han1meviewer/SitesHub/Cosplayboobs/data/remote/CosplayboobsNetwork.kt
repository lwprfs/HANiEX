package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote

import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare.CosplayboobsCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare.CosplayboobsCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object CosplayboobsNetwork : SiteNetwork<CosplayboobsService>(
    serviceClass = CosplayboobsService::class.java,
    baseUrlProvider = { CosplayboobsConstants.BASE_URL },
    cookieKey = "cosplayboobs",
    cloudflareCookies = CosplayboobsCloudflareCookieManager,
    cloudflareInterceptor = { CosplayboobsCloudflareInterceptor(it) },
    defaultStreamReferer = { CosplayboobsConstants.STREAM_REFERER },
)
