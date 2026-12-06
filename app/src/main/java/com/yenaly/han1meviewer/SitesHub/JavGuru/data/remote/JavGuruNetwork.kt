package com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote

import com.yenaly.han1meviewer.SitesHub.JavGuru.cloudflare.JavGuruCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.JavGuru.cloudflare.JavGuruCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object JavGuruNetwork : SiteNetwork<JavGuruService>(
    serviceClass = JavGuruService::class.java,
    baseUrlProvider = { JavGuruConstants.BASE_URL },
    cookieKey = "javguru",
    cloudflareCookies = JavGuruCloudflareCookieManager,
    cloudflareInterceptor = { JavGuruCloudflareInterceptor(it) },
    defaultHeaders = mapOf(
        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
        "Accept-Language" to "en-US,en;q=0.9",
    ),
)
