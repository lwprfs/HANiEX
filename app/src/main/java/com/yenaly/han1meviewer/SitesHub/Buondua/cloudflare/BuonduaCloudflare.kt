package com.yenaly.han1meviewer.SitesHub.Buondua.cloudflare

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
    override val cookieStore: CloudflareCookieStore get() = BuonduaCloudflareCookieManager
}

object BuonduaCloudflareCookieManager : CloudflareCookieStore(
    tag = "BDCloudflareCookie",
    cookiePrefix = "bd_cf_cookie",
    expiryPrefix = "bd_cf_expiry",
)

class BuonduaCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "BDCloudflareInterceptor",
    cookieStore = BuonduaCloudflareCookieManager,
    manager = BuonduaCloudflareManager,
    hostnames = { BuonduaConstants.HOSTNAME },
    baseUrls = { listOf(BuonduaConstants.BASE_URL) },
)

object BuonduaCloudflareManager : CloudflareVerificationManager(
    tag = "BDCloudflareManager",
    cookieStore = BuonduaCloudflareCookieManager,
    activityClass = BuonduaCloudflareActivity::class.java,
    baseUrl = { BuonduaConstants.BASE_URL },
)
