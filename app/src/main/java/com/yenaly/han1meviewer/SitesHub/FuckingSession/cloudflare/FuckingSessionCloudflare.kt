package com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class FuckingSessionCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "FSCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = FuckingSessionCloudflareCookieManager
}

object FuckingSessionCloudflareCookieManager : CloudflareCookieStore(
    tag = "FSCloudflareCookie",
    cookiePrefix = "fs_cf_cookie",
    expiryPrefix = "fs_cf_expiry",
)

class FuckingSessionCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "FSCloudflareInterceptor",
    cookieStore = FuckingSessionCloudflareCookieManager,
    manager = FuckingSessionCloudflareManager,
    hostnames = { FuckingSessionConstants.HOSTNAME },
    baseUrls = { listOf(FuckingSessionConstants.BASE_URL) },
)

object FuckingSessionCloudflareManager : CloudflareVerificationManager(
    tag = "FSCloudflareManager",
    cookieStore = FuckingSessionCloudflareCookieManager,
    activityClass = FuckingSessionCloudflareActivity::class.java,
    baseUrl = { FuckingSessionConstants.BASE_URL },
)
