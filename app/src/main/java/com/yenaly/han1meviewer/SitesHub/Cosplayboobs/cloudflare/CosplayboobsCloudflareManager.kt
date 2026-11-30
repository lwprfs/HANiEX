package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare

import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager

object CosplayboobsCloudflareManager : CloudflareVerificationManager(
    tag = "CTCloudflareManager",
    cookieStore = CosplayboobsCloudflareCookieManager,
    activityClass = CosplayboobsCloudflareActivity::class.java,
    baseUrl = { CosplayboobsConstants.BASE_URL },
)
