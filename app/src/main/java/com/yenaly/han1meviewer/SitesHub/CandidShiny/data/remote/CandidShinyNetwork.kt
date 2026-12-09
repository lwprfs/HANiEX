package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.CandidShiny.cloudflare.CandidShinyCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.CandidShiny.cloudflare.CandidShinyCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CandidShinyNetwork @Inject constructor(
    cookieManager: CandidShinyCloudflareCookieManager,
) : SiteNetwork<CandidShinyService>(
    serviceClass = CandidShinyService::class.java,
    baseUrlProvider = { CandidShinyConstants.BASE_URL },
    cookieKey = "candidshiny",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { CandidShinyCloudflareInterceptor(it) },
) {

    companion object {
        fun get(): CandidShinyNetwork = SiteNetworkEntryPoint.get(applicationContext).candidShinyNetwork()
    }
}
