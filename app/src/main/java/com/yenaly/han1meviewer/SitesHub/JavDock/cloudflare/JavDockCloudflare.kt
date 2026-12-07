package com.yenaly.han1meviewer.SitesHub.JavDock.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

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
    override val cookieStore: CloudflareCookieStore get() = JavDockCloudflareCookieManager.get()
}

@Singleton
class JavDockCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "JDCloudflareCookie",
    cookiePrefix = "jd_cf_cookie",
    expiryPrefix = "jd_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavDockCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).javDockCloudflareCookieManager()
    }
}

class JavDockCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "JDCloudflareInterceptor",
    cookieStore = JavDockCloudflareCookieManager.get(),
    manager = JavDockCloudflareManager.get(),
    hostnames = { JavDockConstants.HOSTNAME },
    baseUrls = { listOf(JavDockConstants.BASE_URL) },
)

@Singleton
class JavDockCloudflareManager @Inject constructor(
    cookieStore: JavDockCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "JDCloudflareManager",
    cookieStore = cookieStore,
    activityClass = JavDockCloudflareActivity::class.java,
    baseUrl = { JavDockConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavDockCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).javDockCloudflareManager()
    }
}
