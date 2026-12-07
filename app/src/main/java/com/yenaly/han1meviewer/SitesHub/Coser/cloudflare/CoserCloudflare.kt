package com.yenaly.han1meviewer.SitesHub.Coser.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CoserCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CoserCFActivity"
    override val cookieStore: CloudflareCookieStore get() = CoserCloudflareCookieManager.get()
}

@Singleton
class CoserCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CoserCFCookie",
    cookiePrefix = "coser_cf_cookie",
    expiryPrefix = "coser_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CoserCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).coserCloudflareCookieManager()
    }
}

class CoserCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CoserCFInterceptor",
    cookieStore = CoserCloudflareCookieManager.get(),
    manager = CoserCloudflareManager.get(),
    hostnames = { CoserConstants.HOSTNAME },
    baseUrls = { listOf(CoserConstants.BASE_URL) },
)

@Singleton
class CoserCloudflareManager @Inject constructor(
    cookieStore: CoserCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CoserCFManager",
    cookieStore = cookieStore,
    activityClass = CoserCloudflareActivity::class.java,
    baseUrl = { CoserConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CoserCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).coserCloudflareManager()
    }
}
