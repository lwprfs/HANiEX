package com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BuonduaCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "BDCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = BuonduaCloudflareCookieManager.get()
}

@Singleton
class BuonduaCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "BDCloudflareCookie",
    cookiePrefix = "bd_cf_cookie",
    expiryPrefix = "bd_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BuonduaCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).buonduaCloudflareCookieManager()
    }
}

class BuonduaCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "BDCloudflareInterceptor",
    cookieStore = BuonduaCloudflareCookieManager.get(),
    manager = BuonduaCloudflareManager.get(),
    hostnames = { BuonduaConstants.HOSTNAME },
    baseUrls = { listOf(BuonduaConstants.BASE_URL) },
)

@Singleton
class BuonduaCloudflareManager @Inject constructor(
    cookieStore: BuonduaCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "BDCloudflareManager",
    cookieStore = cookieStore,
    activityClass = BuonduaCloudflareActivity::class.java,
    baseUrl = { BuonduaConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BuonduaCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).buonduaCloudflareManager()
    }
}
