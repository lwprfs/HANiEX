package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BestBondageVideosCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "BBVCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = BestBondageVideosCloudflareCookieManager.get()
}

@Singleton
class BestBondageVideosCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "BBVCloudflareCookie",
    cookiePrefix = "bbv_cf_cookie",
    expiryPrefix = "bbv_cf_expiry",
) {

    companion object {
        fun get(): BestBondageVideosCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).bestBondageVideosCloudflareCookieManager()
    }
}

class BestBondageVideosCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "BBVCloudflareInterceptor",
    cookieStore = BestBondageVideosCloudflareCookieManager.get(),
    manager = BestBondageVideosCloudflareManager.get(),
    hostnames = { BestBondageVideosConstants.HOSTNAME },
    baseUrls = { listOf(BestBondageVideosConstants.BASE_URL) },
)

@Singleton
class BestBondageVideosCloudflareManager @Inject constructor(
    cookieStore: BestBondageVideosCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "BBVCloudflareManager",
    cookieStore = cookieStore,
    activityClass = BestBondageVideosCloudflareActivity::class.java,
    baseUrl = { BestBondageVideosConstants.BASE_URL },
) {

    companion object {
        fun get(): BestBondageVideosCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).bestBondageVideosCloudflareManager()
    }
}
