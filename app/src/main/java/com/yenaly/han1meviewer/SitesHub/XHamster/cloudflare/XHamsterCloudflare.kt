package com.yenaly.han1meviewer.SitesHub.XHamster.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class XHamsterCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "XHCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = XHamsterCloudflareCookieManager
}

object XHamsterCloudflareCookieManager : CloudflareCookieStore(
    tag = "XHCloudflareCookie",
    cookiePrefix = "xh_cf_cookie",
    expiryPrefix = "xh_cf_expiry",
)

class XHamsterCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "XHCloudflareInterceptor",
    cookieStore = XHamsterCloudflareCookieManager,
    manager = XHamsterCloudflareManager,
    hostnames = { XHamsterConstants.HOSTNAME },
    baseUrls = { listOf(XHamsterConstants.BASE_URL) },
)

object XHamsterCloudflareManager : CloudflareVerificationManager(
    tag = "XHCloudflareManager",
    cookieStore = XHamsterCloudflareCookieManager,
    activityClass = XHamsterCloudflareActivity::class.java,
    baseUrl = { XHamsterConstants.BASE_URL },
)
