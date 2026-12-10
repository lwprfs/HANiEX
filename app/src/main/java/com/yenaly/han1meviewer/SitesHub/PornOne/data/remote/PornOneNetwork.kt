package com.yenaly.han1meviewer.SitesHub.PornOne.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.PornOne.cloudflare.PornOneCloudflareCookieManager
import com.yenaly.han1meviewer.SitesHub.PornOne.cloudflare.PornOneCloudflareInterceptor
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class PornOneNetwork @Inject constructor(
    cookieManager: PornOneCloudflareCookieManager,
) : SiteNetwork<PornOneService>(
    serviceClass = PornOneService::class.java,
    baseUrlProvider = { PornOneConstants.BASE_URL },
    cookieKey = "pornone",
    cloudflareCookies = cookieManager,
    cloudflareInterceptor = { PornOneCloudflareInterceptor(it) },
) {

    companion object {
        fun get(): PornOneNetwork = SiteNetworkEntryPoint.get(applicationContext).pornOneNetwork()
    }
}
