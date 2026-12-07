package com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class FullVideosCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "FVCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = FullVideosCloudflareCookieManager.get()
}

@Singleton
class FullVideosCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "FVCloudflareCookie",
    cookiePrefix = "fv_cf_cookie",
    expiryPrefix = "fv_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): FullVideosCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).fullVideosCloudflareCookieManager()
    }
}

class FullVideosCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "FVCloudflareInterceptor",
    cookieStore = FullVideosCloudflareCookieManager.get(),
    manager = FullVideosCloudflareManager.get(),
    hostnames = { FullVideosConstants.HOSTNAME },
    baseUrls = { listOf(FullVideosConstants.BASE_URL) },
)

@Singleton
class FullVideosCloudflareManager @Inject constructor(
    cookieStore: FullVideosCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "FVCloudflareManager",
    cookieStore = cookieStore,
    activityClass = FullVideosCloudflareActivity::class.java,
    baseUrl = { FullVideosConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): FullVideosCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).fullVideosCloudflareManager()
    }
}
