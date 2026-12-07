package com.yenaly.han1meviewer.SitesHub.SupJav.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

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
    override val cookieStore: CloudflareCookieStore get() = SupJavCloudflareCookieManager.get()
}

@Singleton
class SupJavCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "SJCloudflareCookie",
    cookiePrefix = "sj_cf_cookie",
    expiryPrefix = "sj_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): SupJavCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).supJavCloudflareCookieManager()
    }
}

class SupJavCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "SJCloudflareInterceptor",
    cookieStore = SupJavCloudflareCookieManager.get(),
    manager = SupJavCloudflareManager.get(),
    hostnames = { SupJavConstants.HOSTNAME },
    baseUrls = { listOf(SupJavConstants.BASE_URL) },
)

@Singleton
class SupJavCloudflareManager @Inject constructor(
    cookieStore: SupJavCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "SJCloudflareManager",
    cookieStore = cookieStore,
    activityClass = SupJavCloudflareActivity::class.java,
    baseUrl = { SupJavConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): SupJavCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).supJavCloudflareManager()
    }
}
