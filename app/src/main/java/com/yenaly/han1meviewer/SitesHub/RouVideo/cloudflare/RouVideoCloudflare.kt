package com.yenaly.han1meviewer.SitesHub.RouVideo.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RouVideoCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "RVCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = RouVideoCloudflareCookieManager.get()
}

@Singleton
class RouVideoCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "RVCloudflareCookie",
    cookiePrefix = "rv_cf_cookie",
    expiryPrefix = "rv_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): RouVideoCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).rouVideoCloudflareCookieManager()
    }
}

class RouVideoCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "RVCloudflareInterceptor",
    cookieStore = RouVideoCloudflareCookieManager.get(),
    manager = RouVideoCloudflareManager.get(),
    hostnames = { RouVideoConstants.HOSTNAME },
    baseUrls = { listOf(RouVideoConstants.BASE_URL) },
)

@Singleton
class RouVideoCloudflareManager @Inject constructor(
    cookieStore: RouVideoCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "RVCloudflareManager",
    cookieStore = cookieStore,
    activityClass = RouVideoCloudflareActivity::class.java,
    baseUrl = { RouVideoConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): RouVideoCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).rouVideoCloudflareManager()
    }
}
