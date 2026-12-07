package com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class JavMostCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "SJCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = JavMostCloudflareCookieManager
}

object JavMostCloudflareCookieManager : CloudflareCookieStore(
    tag = "SJCloudflareCookie",
    cookiePrefix = "sj_cf_cookie",
    expiryPrefix = "sj_cf_expiry",
)

class JavMostCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "SJCloudflareInterceptor",
    cookieStore = JavMostCloudflareCookieManager,
    manager = JavMostCloudflareManager,
    hostnames = { JavMostConstants.HOSTNAME },
    baseUrls = { listOf(JavMostConstants.BASE_URL) },
)

object JavMostCloudflareManager : CloudflareVerificationManager(
    tag = "SJCloudflareManager",
    cookieStore = JavMostCloudflareCookieManager,
    activityClass = JavMostCloudflareActivity::class.java,
    baseUrl = { JavMostConstants.BASE_URL },
)
