package com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote

import com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare.CosplayteleCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare.CosplayteleCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object CosplayteleNetwork : SiteNetwork<CosplayteleService>(
    serviceClass = CosplayteleService::class.java,
    baseUrlProvider = { CosplayteleConstants.BASE_URL },
    cookieKey = "cosplaytele",
    cloudflareCookies = CosplayteleCloudflareCookieManager,
    cloudflareInterceptor = { CosplayteleCloudflareInterceptor(it) },
    defaultStreamReferer = { CosplayteleConstants.STREAM_REFERER },
)
