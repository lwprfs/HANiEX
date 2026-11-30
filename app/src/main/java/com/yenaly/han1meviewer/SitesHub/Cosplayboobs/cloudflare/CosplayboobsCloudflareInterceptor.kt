package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor

class CosplayboobsCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CTCloudflareInterceptor",
    cookieStore = CosplayboobsCloudflareCookieManager,
    manager = CosplayboobsCloudflareManager,
    hostnames = { CosplayboobsConstants.HOSTNAME },
    baseUrls = { listOf(CosplayboobsConstants.BASE_URL) },
)
