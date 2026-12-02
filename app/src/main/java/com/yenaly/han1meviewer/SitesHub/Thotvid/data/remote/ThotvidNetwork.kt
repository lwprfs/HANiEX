package com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote

import com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare.ThotvidCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare.ThotvidCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object ThotvidNetwork : SiteNetwork<ThotvidService>(
    serviceClass = ThotvidService::class.java,
    baseUrlProvider = { ThotvidConstants.BASE_URL },
    cookieKey = "thotvid",
    cloudflareCookies = ThotvidCloudflareCookieManager,
    cloudflareInterceptor = { ThotvidCloudflareInterceptor(it) },
)
