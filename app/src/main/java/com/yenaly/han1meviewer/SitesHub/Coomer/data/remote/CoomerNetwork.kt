package com.yenaly.han1meviewer.SitesHub.Coomer.data.remote

import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

object CoomerNetwork : SiteNetwork<CoomerService>(
    serviceClass = CoomerService::class.java,
    baseUrlProvider = { CoomerConstants.BASE_URL },
    cookieKey = "coomer",
)
