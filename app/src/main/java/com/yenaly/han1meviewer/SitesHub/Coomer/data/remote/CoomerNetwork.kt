package com.yenaly.han1meviewer.SitesHub.Coomer.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CoomerNetwork @Inject constructor() : SiteNetwork<CoomerService>(
    serviceClass = CoomerService::class.java,
    baseUrlProvider = { CoomerConstants.BASE_URL },
    cookieKey = "coomer",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CoomerNetwork = SiteNetworkEntryPoint.get(applicationContext).coomerNetwork()
    }
}
