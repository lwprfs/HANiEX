package com.yenaly.han1meviewer.SitesHub.Thotvid.cloudflare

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
    override val cookieStore: CloudflareCookieStore get() = ThotvidCloudflareCookieManager
}

object ThotvidCloudflareCookieManager : CloudflareCookieStore(
    tag = "ThotvidCloudflareCookie",
    cookiePrefix = "thotvid_cf_cookie",
    expiryPrefix = "thotvid_cf_expiry",
)

class ThotvidCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "ThotvidCloudflareInterceptor",
    cookieStore = ThotvidCloudflareCookieManager,
    manager = ThotvidCloudflareManager,
    hostnames = { ThotvidConstants.HOSTNAME },
    baseUrls = { listOf(ThotvidConstants.BASE_URL) },
)

object ThotvidCloudflareManager : CloudflareVerificationManager(
    tag = "ThotvidCloudflareManager",
    cookieStore = ThotvidCloudflareCookieManager,
    activityClass = ThotvidCloudflareActivity::class.java,
    baseUrl = { ThotvidConstants.BASE_URL },
)
