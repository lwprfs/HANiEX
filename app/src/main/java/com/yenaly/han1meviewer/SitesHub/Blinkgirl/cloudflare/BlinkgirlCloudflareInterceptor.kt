package com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor

class BlinkgirlCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "BLCloudflareInterceptor",
    cookieStore = BlinkgirlCloudflareCookieManager,
    manager = BlinkgirlCloudflareManager,
    hostnames = { BlinkgirlConstants.HOSTNAME },
    baseUrls = { listOf(BlinkgirlConstants.BASE_URL) },
)
