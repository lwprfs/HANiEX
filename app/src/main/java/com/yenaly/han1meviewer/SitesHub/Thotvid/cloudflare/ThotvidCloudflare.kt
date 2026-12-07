package com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ThotvidCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "ThotvidCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = ThotvidCloudflareCookieManager.get()
}

@Singleton
class ThotvidCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "ThotvidCloudflareCookie",
    cookiePrefix = "thotvid_cf_cookie",
    expiryPrefix = "thotvid_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): ThotvidCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).thotvidCloudflareCookieManager()
    }
}

class ThotvidCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "ThotvidCloudflareInterceptor",
    cookieStore = ThotvidCloudflareCookieManager.get(),
    manager = ThotvidCloudflareManager.get(),
    hostnames = { ThotvidConstants.HOSTNAME },
    baseUrls = { listOf(ThotvidConstants.BASE_URL) },
)

@Singleton
class ThotvidCloudflareManager @Inject constructor(
    cookieStore: ThotvidCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "ThotvidCloudflareManager",
    cookieStore = cookieStore,
    activityClass = ThotvidCloudflareActivity::class.java,
    baseUrl = { ThotvidConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): ThotvidCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).thotvidCloudflareManager()
    }
}
