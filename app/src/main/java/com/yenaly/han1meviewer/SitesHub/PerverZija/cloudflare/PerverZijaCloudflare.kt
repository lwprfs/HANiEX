package com.yenaly.han1meviewer.SitesHub.PerverZija.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PerverZijaCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "PZCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = PerverZijaCloudflareCookieManager.get()
}

@Singleton
class PerverZijaCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "PZCloudflareCookie",
    cookiePrefix = "pz_cf_cookie",
    expiryPrefix = "pz_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): PerverZijaCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).perverZijaCloudflareCookieManager()
    }
}

class PerverZijaCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "PZCloudflareInterceptor",
    cookieStore = PerverZijaCloudflareCookieManager.get(),
    manager = PerverZijaCloudflareManager,
    hostnames = { PerverZijaConstants.HOSTNAME },
    baseUrls = { listOf(PerverZijaConstants.BASE_URL) },
)

object PerverZijaCloudflareManager : CloudflareVerificationManager(
    tag = "PZCloudflareManager",
    cookieStore = PerverZijaCloudflareCookieManager.get(),
    activityClass = PerverZijaCloudflareActivity::class.java,
    baseUrl = { PerverZijaConstants.BASE_URL },
)
