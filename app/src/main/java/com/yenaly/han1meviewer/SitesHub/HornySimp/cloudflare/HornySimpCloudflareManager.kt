package com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare

import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager

object HornySimpCloudflareManager : CloudflareVerificationManager(
    tag = "HSimpCloudflareManager",
    cookieStore = HornySimpCloudflareCookieManager,
    activityClass = HornySimpCloudflareActivity::class.java,
    baseUrl = { HornySimpConstants.BASE_URL },
)
