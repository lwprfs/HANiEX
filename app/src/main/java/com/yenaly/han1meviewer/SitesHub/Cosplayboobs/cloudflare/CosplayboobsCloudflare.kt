package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CosplayboobsCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CTCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = CosplayboobsCloudflareCookieManager.get()
}

@Singleton
class CosplayboobsCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CTCloudflareCookie",
    cookiePrefix = "ct_cf_cookie",
    expiryPrefix = "ct_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayboobsCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).cosplayboobsCloudflareCookieManager()
    }
}

class CosplayboobsCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CTCloudflareInterceptor",
    cookieStore = CosplayboobsCloudflareCookieManager.get(),
    manager = CosplayboobsCloudflareManager.get(),
    hostnames = { CosplayboobsConstants.HOSTNAME },
    baseUrls = { listOf(CosplayboobsConstants.BASE_URL) },
)

@Singleton
class CosplayboobsCloudflareManager @Inject constructor(
    cookieStore: CosplayboobsCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CTCloudflareManager",
    cookieStore = cookieStore,
    activityClass = CosplayboobsCloudflareActivity::class.java,
    baseUrl = { CosplayboobsConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayboobsCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).cosplayboobsCloudflareManager()
    }
}
