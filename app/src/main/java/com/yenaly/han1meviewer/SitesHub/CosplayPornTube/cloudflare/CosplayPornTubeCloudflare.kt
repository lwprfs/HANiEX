package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CosplayPornTubeCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CosplayPornTubeCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = CosplayPornTubeCloudflareCookieManager.get()
}

@Singleton
class CosplayPornTubeCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CosplayPornTubeCloudflareCookie",
    cookiePrefix = "cosplayporntube_cf_cookie",
    expiryPrefix = "cosplayporntube_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayPornTubeCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).cosplayPornTubeCloudflareCookieManager()
    }
}

class CosplayPornTubeCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CosplayPornTubeCloudflareInterceptor",
    cookieStore = CosplayPornTubeCloudflareCookieManager.get(),
    manager = CosplayPornTubeCloudflareManager.get(),
    hostnames = { CosplayPornTubeConstants.HOSTNAME },
    baseUrls = { listOf(CosplayPornTubeConstants.BASE_URL) },
)

@Singleton
class CosplayPornTubeCloudflareManager @Inject constructor(
    cookieStore: CosplayPornTubeCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CosplayPornTubeCloudflareManager",
    cookieStore = cookieStore,
    activityClass = CosplayPornTubeCloudflareActivity::class.java,
    baseUrl = { CosplayPornTubeConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayPornTubeCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).cosplayPornTubeCloudflareManager()
    }
}
