package com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class XXXTubeCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "XXXCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = XXXTubeCloudflareCookieManager
}

object XXXTubeCloudflareCookieManager : CloudflareCookieStore(
    tag = "XXXCloudflareCookie",
    cookiePrefix = "xxx_cf_cookie",
    expiryPrefix = "xxx_cf_expiry",
)

class XXXTubeCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "XXXCloudflareInterceptor",
    cookieStore = XXXTubeCloudflareCookieManager,
    manager = XXXTubeCloudflareManager,
    hostnames = { XXXTubeConstants.HOSTNAME },
    baseUrls = { listOf(XXXTubeConstants.BASE_URL) },
)

object XXXTubeCloudflareManager : CloudflareVerificationManager(
    tag = "XXXCloudflareManager",
    cookieStore = XXXTubeCloudflareCookieManager,
    activityClass = XXXTubeCloudflareActivity::class.java,
    baseUrl = { XXXTubeConstants.BASE_URL },
)
