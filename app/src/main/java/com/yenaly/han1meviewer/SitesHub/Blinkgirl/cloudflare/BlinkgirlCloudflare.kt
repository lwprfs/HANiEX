package com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BlinkgirlCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "BLCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = BlinkgirlCloudflareCookieManager
}

object BlinkgirlCloudflareCookieManager : CloudflareCookieStore(
    tag = "BLCloudflareCookie",
    cookiePrefix = "bl_cf_cookie",
    expiryPrefix = "bl_cf_expiry",
)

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

object BlinkgirlCloudflareManager : CloudflareVerificationManager(
    tag = "BLCloudflareManager",
    cookieStore = BlinkgirlCloudflareCookieManager,
    activityClass = BlinkgirlCloudflareActivity::class.java,
    baseUrl = { BlinkgirlConstants.BASE_URL },
)
