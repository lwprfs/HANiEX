package com.yenaly.han1meviewer.SitesHub.XHamster.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class XHamsterCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "XHCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = XHamsterCloudflareCookieManager.get()
}

@Singleton
class XHamsterCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "XHCloudflareCookie",
    cookiePrefix = "xh_cf_cookie",
    expiryPrefix = "xh_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): XHamsterCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).xHamsterCloudflareCookieManager()
    }
}

class XHamsterCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "XHCloudflareInterceptor",
    cookieStore = XHamsterCloudflareCookieManager.get(),
    manager = XHamsterCloudflareManager.get(),
    hostnames = { XHamsterConstants.HOSTNAME },
    baseUrls = { listOf(XHamsterConstants.BASE_URL) },
)

@Singleton
class XHamsterCloudflareManager @Inject constructor(
    cookieStore: XHamsterCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "XHCloudflareManager",
    cookieStore = cookieStore,
    activityClass = XHamsterCloudflareActivity::class.java,
    baseUrl = { XHamsterConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): XHamsterCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).xHamsterCloudflareManager()
    }
}
