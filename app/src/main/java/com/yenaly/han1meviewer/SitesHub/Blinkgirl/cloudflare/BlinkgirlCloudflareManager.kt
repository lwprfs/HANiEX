package com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager

object BlinkgirlCloudflareManager : CloudflareVerificationManager(
    tag = "BLCloudflareManager",
    cookieStore = BlinkgirlCloudflareCookieManager,
    activityClass = BlinkgirlCloudflareActivity::class.java,
    baseUrl = { BlinkgirlConstants.BASE_URL },
)
