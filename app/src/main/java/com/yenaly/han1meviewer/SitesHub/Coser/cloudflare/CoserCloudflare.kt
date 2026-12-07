package com.yenaly.han1meviewer.SitesHub.Coser.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CoserCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CoserCFActivity"
    override val cookieStore: CloudflareCookieStore get() = CoserCloudflareCookieManager
}

object CoserCloudflareCookieManager : CloudflareCookieStore(
    tag = "CoserCFCookie",
    cookiePrefix = "coser_cf_cookie",
    expiryPrefix = "coser_cf_expiry",
)

class CoserCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CoserCFInterceptor",
    cookieStore = CoserCloudflareCookieManager,
    manager = CoserCloudflareManager,
    hostnames = { CoserConstants.HOSTNAME },
    baseUrls = { listOf(CoserConstants.BASE_URL) },
)

object CoserCloudflareManager : CloudflareVerificationManager(
    tag = "CoserCFManager",
    cookieStore = CoserCloudflareCookieManager,
    activityClass = CoserCloudflareActivity::class.java,
    baseUrl = { CoserConstants.BASE_URL },
)
