package com.yenaly.han1meviewer.SitesHub.FuckingSession.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class FuckingSessionCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "FSCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = FuckingSessionCloudflareCookieManager.get()
}

@Singleton
class FuckingSessionCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "FSCloudflareCookie",
    cookiePrefix = "fs_cf_cookie",
    expiryPrefix = "fs_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): FuckingSessionCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).fuckingSessionCloudflareCookieManager()
    }
}

class FuckingSessionCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "FSCloudflareInterceptor",
    cookieStore = FuckingSessionCloudflareCookieManager.get(),
    manager = FuckingSessionCloudflareManager.get(),
    hostnames = { FuckingSessionConstants.HOSTNAME },
    baseUrls = { listOf(FuckingSessionConstants.BASE_URL) },
)

@Singleton
class FuckingSessionCloudflareManager @Inject constructor(
    cookieStore: FuckingSessionCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "FSCloudflareManager",
    cookieStore = cookieStore,
    activityClass = FuckingSessionCloudflareActivity::class.java,
    baseUrl = { FuckingSessionConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): FuckingSessionCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).fuckingSessionCloudflareManager()
    }
}
