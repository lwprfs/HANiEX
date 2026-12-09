package com.yenaly.han1meviewer.SitesHub.CandidShiny.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CandidShinyCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CSCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = CandidShinyCloudflareCookieManager.get()
}

@Singleton
class CandidShinyCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CSCloudflareCookie",
    cookiePrefix = "cs_cf_cookie",
    expiryPrefix = "cs_cf_expiry",
) {

    companion object {
        fun get(): CandidShinyCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).candidShinyCloudflareCookieManager()
    }
}

class CandidShinyCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CSCloudflareInterceptor",
    cookieStore = CandidShinyCloudflareCookieManager.get(),
    manager = CandidShinyCloudflareManager.get(),
    hostnames = { CandidShinyConstants.HOSTNAME },
    baseUrls = { listOf(CandidShinyConstants.BASE_URL) },
)

@Singleton
class CandidShinyCloudflareManager @Inject constructor(
    cookieStore: CandidShinyCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CSCloudflareManager",
    cookieStore = cookieStore,
    activityClass = CandidShinyCloudflareActivity::class.java,
    baseUrl = { CandidShinyConstants.BASE_URL },
) {

    companion object {
        fun get(): CandidShinyCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).candidShinyCloudflareManager()
    }
}
