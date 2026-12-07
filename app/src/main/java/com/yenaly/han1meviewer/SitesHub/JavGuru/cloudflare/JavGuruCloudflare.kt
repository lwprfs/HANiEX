package com.yenaly.han1meviewer.SitesHub.JavGuru.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class JavGuruCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "JGCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = JavGuruCloudflareCookieManager
}

object JavGuruCloudflareCookieManager : CloudflareCookieStore(
    tag = "JGCloudflareCookie",
    cookiePrefix = "jg_cf_cookie",
    expiryPrefix = "jg_cf_expiry",
)

class JavGuruCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "JGCloudflareInterceptor",
    cookieStore = JavGuruCloudflareCookieManager,
    manager = JavGuruCloudflareManager,
    hostnames = { JavGuruConstants.HOSTNAME },
    baseUrls = { listOf(JavGuruConstants.BASE_URL) },
)

object JavGuruCloudflareManager : CloudflareVerificationManager(
    tag = "JGCloudflareManager",
    cookieStore = JavGuruCloudflareCookieManager,
    activityClass = JavGuruCloudflareActivity::class.java,
    baseUrl = { JavGuruConstants.BASE_URL },
)
