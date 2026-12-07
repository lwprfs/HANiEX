package com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HornySimpCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "HSimpCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = HornySimpCloudflareCookieManager
}

object HornySimpCloudflareCookieManager : CloudflareCookieStore(
    tag = "HSimpCloudflareCookie",
    cookiePrefix = "hsimp_cf_cookie",
    expiryPrefix = "hsimp_cf_expiry",
)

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

object HornySimpCloudflareManager : CloudflareVerificationManager(
    tag = "HSimpCloudflareManager",
    cookieStore = HornySimpCloudflareCookieManager,
    activityClass = HornySimpCloudflareActivity::class.java,
    baseUrl = { HornySimpConstants.BASE_URL },
)
