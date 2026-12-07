package com.yenaly.han1meviewer.SitesHub.XXXTube.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class XXXTubeCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "XXXCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = XXXTubeCloudflareCookieManager.get()
}

@Singleton
class XXXTubeCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "XXXCloudflareCookie",
    cookiePrefix = "xxx_cf_cookie",
    expiryPrefix = "xxx_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): XXXTubeCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).xXXTubeCloudflareCookieManager()
    }
}

class XXXTubeCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "XXXCloudflareInterceptor",
    cookieStore = XXXTubeCloudflareCookieManager.get(),
    manager = XXXTubeCloudflareManager.get(),
    hostnames = { XXXTubeConstants.HOSTNAME },
    baseUrls = { listOf(XXXTubeConstants.BASE_URL) },
)

@Singleton
class XXXTubeCloudflareManager @Inject constructor(
    cookieStore: XXXTubeCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "XXXCloudflareManager",
    cookieStore = cookieStore,
    activityClass = XXXTubeCloudflareActivity::class.java,
    baseUrl = { XXXTubeConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): XXXTubeCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).xXXTubeCloudflareManager()
    }
}
