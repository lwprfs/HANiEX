package com.yenaly.han1meviewer.SitesHub.JavMost.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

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
    override val cookieStore: CloudflareCookieStore get() = JavMostCloudflareCookieManager.get()
}

@Singleton
class JavMostCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "SJCloudflareCookie",
    cookiePrefix = "sj_cf_cookie",
    expiryPrefix = "sj_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavMostCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).javMostCloudflareCookieManager()
    }
}

class JavMostCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "SJCloudflareInterceptor",
    cookieStore = JavMostCloudflareCookieManager.get(),
    manager = JavMostCloudflareManager,
    hostnames = { JavMostConstants.HOSTNAME },
    baseUrls = { listOf(JavMostConstants.BASE_URL) },
)

object JavMostCloudflareManager : CloudflareVerificationManager(
    tag = "SJCloudflareManager",
    cookieStore = JavMostCloudflareCookieManager.get(),
    activityClass = JavMostCloudflareActivity::class.java,
    baseUrl = { JavMostConstants.BASE_URL },
)
