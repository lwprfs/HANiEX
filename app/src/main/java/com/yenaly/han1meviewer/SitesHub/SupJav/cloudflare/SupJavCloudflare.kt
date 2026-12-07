package com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SupJavCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "SJCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = SupJavCloudflareCookieManager
}

object SupJavCloudflareCookieManager : CloudflareCookieStore(
    tag = "SJCloudflareCookie",
    cookiePrefix = "sj_cf_cookie",
    expiryPrefix = "sj_cf_expiry",
)

class SupJavCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "SJCloudflareInterceptor",
    cookieStore = SupJavCloudflareCookieManager,
    manager = SupJavCloudflareManager,
    hostnames = { SupJavConstants.HOSTNAME },
    baseUrls = { listOf(SupJavConstants.BASE_URL) },
)

object SupJavCloudflareManager : CloudflareVerificationManager(
    tag = "SJCloudflareManager",
    cookieStore = SupJavCloudflareCookieManager,
    activityClass = SupJavCloudflareActivity::class.java,
    baseUrl = { SupJavConstants.BASE_URL },
)
