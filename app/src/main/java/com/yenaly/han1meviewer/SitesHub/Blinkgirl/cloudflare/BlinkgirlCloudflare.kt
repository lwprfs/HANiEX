package com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BlinkgirlCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "BLCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = BlinkgirlCloudflareCookieManager.get()
}

@Singleton
class BlinkgirlCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "BLCloudflareCookie",
    cookiePrefix = "bl_cf_cookie",
    expiryPrefix = "bl_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BlinkgirlCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).blinkgirlCloudflareCookieManager()
    }
}

class BlinkgirlCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "BLCloudflareInterceptor",
    cookieStore = BlinkgirlCloudflareCookieManager.get(),
    manager = BlinkgirlCloudflareManager.get(),
    hostnames = { BlinkgirlConstants.HOSTNAME },
    baseUrls = { listOf(BlinkgirlConstants.BASE_URL) },
)

@Singleton
class BlinkgirlCloudflareManager @Inject constructor(
    cookieStore: BlinkgirlCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "BLCloudflareManager",
    cookieStore = cookieStore,
    activityClass = BlinkgirlCloudflareActivity::class.java,
    baseUrl = { BlinkgirlConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BlinkgirlCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).blinkgirlCloudflareManager()
    }
}
