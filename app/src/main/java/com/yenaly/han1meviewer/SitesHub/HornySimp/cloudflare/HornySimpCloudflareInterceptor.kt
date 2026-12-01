package com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor

class HornySimpCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "HSimpCloudflareInterceptor",
    cookieStore = HornySimpCloudflareCookieManager,
    manager = HornySimpCloudflareManager,
    hostnames = { HornySimpConstants.HOSTNAME },
    baseUrls = { listOf(HornySimpConstants.BASE_URL) },
)
