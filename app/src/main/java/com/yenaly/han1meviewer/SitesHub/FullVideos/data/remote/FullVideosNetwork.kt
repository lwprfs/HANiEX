package com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare.FullVideosCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare.FullVideosCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class FullVideosNetwork @Inject constructor(
    cookieManager: FullVideosCloudflareCookieManager,
) : SiteNetwork<FullVideosService>(
    serviceClass = FullVideosService::class.java,
    baseUrlProvider = { FullVideosConstants.BASE_URL },
    cookieKey = "fullvideos",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { FullVideosCloudflareInterceptor(it) },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): FullVideosNetwork = SiteNetworkEntryPoint.get(applicationContext).fullVideosNetwork()
    }
}
