package com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HornySimpCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "HSimpCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = HornySimpCloudflareCookieManager.get()
}

@Singleton
class HornySimpCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "HSimpCloudflareCookie",
    cookiePrefix = "hsimp_cf_cookie",
    expiryPrefix = "hsimp_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): HornySimpCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).hornySimpCloudflareCookieManager()
    }
}

class HornySimpCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "HSimpCloudflareInterceptor",
    cookieStore = HornySimpCloudflareCookieManager.get(),
    manager = HornySimpCloudflareManager.get(),
    hostnames = { HornySimpConstants.HOSTNAME },
    baseUrls = { listOf(HornySimpConstants.BASE_URL) },
)

@Singleton
class HornySimpCloudflareManager @Inject constructor(
    cookieStore: HornySimpCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "HSimpCloudflareManager",
    cookieStore = cookieStore,
    activityClass = HornySimpCloudflareActivity::class.java,
    baseUrl = { HornySimpConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): HornySimpCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).hornySimpCloudflareManager()
    }
}
