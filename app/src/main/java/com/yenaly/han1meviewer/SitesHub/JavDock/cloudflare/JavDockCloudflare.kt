package com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class JavDockCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "JDCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = JavDockCloudflareCookieManager
}

object JavDockCloudflareCookieManager : CloudflareCookieStore(
    tag = "JDCloudflareCookie",
    cookiePrefix = "jd_cf_cookie",
    expiryPrefix = "jd_cf_expiry",
)

class JavDockCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "JDCloudflareInterceptor",
    cookieStore = JavDockCloudflareCookieManager,
    manager = JavDockCloudflareManager,
    hostnames = { JavDockConstants.HOSTNAME },
    baseUrls = { listOf(JavDockConstants.BASE_URL) },
)

object JavDockCloudflareManager : CloudflareVerificationManager(
    tag = "JDCloudflareManager",
    cookieStore = JavDockCloudflareCookieManager,
    activityClass = JavDockCloudflareActivity::class.java,
    baseUrl = { JavDockConstants.BASE_URL },
)
