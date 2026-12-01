package com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote

import com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare.FullVideosCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare.FullVideosCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object FullVideosNetwork : SiteNetwork<FullVideosService>(
    serviceClass = FullVideosService::class.java,
    baseUrlProvider = { FullVideosConstants.BASE_URL },
    cookieKey = "fullvideos",
    cloudflareCookies = FullVideosCloudflareCookieManager,
    cloudflareInterceptor = { FullVideosCloudflareInterceptor(it) },
)
