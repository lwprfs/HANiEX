package com.yenaly.han1meviewer.SitesHub.HentaiMama.cloudflare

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
    override val cookieStore: CloudflareCookieStore get() = HentaiMamaCloudflareCookieManager
}

object HentaiMamaCloudflareCookieManager : CloudflareCookieStore(
    tag = "HMCloudflareCookie",
    cookiePrefix = "hm_cf_cookie",
    expiryPrefix = "hm_cf_expiry",
)

class HentaiMamaCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "HMCloudflareInterceptor",
    cookieStore = HentaiMamaCloudflareCookieManager,
    manager = HentaiMamaCloudflareManager,
    hostnames = { HentaiMamaConstants.HOSTNAME },
    baseUrls = { listOf(HentaiMamaConstants.BASE_URL, HentaiMamaNetwork.baseUrl) },
)

object HentaiMamaCloudflareManager : CloudflareVerificationManager(
    tag = "HMCloudflareManager",
    cookieStore = HentaiMamaCloudflareCookieManager,
    activityClass = HentaiMamaCloudflareActivity::class.java,
    baseUrl = { HentaiMamaNetwork.baseUrl },
)
