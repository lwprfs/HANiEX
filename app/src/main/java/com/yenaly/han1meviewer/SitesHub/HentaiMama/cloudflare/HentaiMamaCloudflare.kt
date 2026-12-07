package com.yenaly.han1meviewer.SitesHub.HentaiMama.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.HentaiMama.common.HentaiMamaConstants
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HentaiMamaCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "HMCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = HentaiMamaCloudflareCookieManager.get()
}

@Singleton
class HentaiMamaCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "HMCloudflareCookie",
    cookiePrefix = "hm_cf_cookie",
    expiryPrefix = "hm_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): HentaiMamaCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).hentaiMamaCloudflareCookieManager()
    }
}

class HentaiMamaCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "HMCloudflareInterceptor",
    cookieStore = HentaiMamaCloudflareCookieManager.get(),
    manager = HentaiMamaCloudflareManager.get(),
    hostnames = { HentaiMamaConstants.HOSTNAME },
    baseUrls = { listOf(HentaiMamaConstants.BASE_URL, HentaiMamaNetwork.get().baseUrl) },
)

@Singleton
class HentaiMamaCloudflareManager @Inject constructor(
    cookieStore: HentaiMamaCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "HMCloudflareManager",
    cookieStore = cookieStore,
    activityClass = HentaiMamaCloudflareActivity::class.java,
    baseUrl = { HentaiMamaNetwork.get().baseUrl },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): HentaiMamaCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).hentaiMamaCloudflareManager()
    }
}
