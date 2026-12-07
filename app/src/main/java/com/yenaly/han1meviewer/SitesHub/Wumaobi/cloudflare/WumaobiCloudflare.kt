package com.yenaly.han1meviewer.SitesHub.Wumaobi.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class WumaobiCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "WMBCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = WumaobiCloudflareCookieManager
}

object WumaobiCloudflareCookieManager : CloudflareCookieStore(
    tag = "WMBCloudflareCookie",
    cookiePrefix = "wmb_cf_cookie",
    expiryPrefix = "wmb_cf_expiry",
)

class WumaobiCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "WMBCloudflareInterceptor",
    cookieStore = WumaobiCloudflareCookieManager,
    manager = WumaobiCloudflareManager,
    hostnames = { WumaobiConstants.HOSTNAME },
    baseUrls = { listOf(WumaobiConstants.BASE_URL) },
)

object WumaobiCloudflareManager : CloudflareVerificationManager(
    tag = "WMBCloudflareManager",
    cookieStore = WumaobiCloudflareCookieManager,
    activityClass = WumaobiCloudflareActivity::class.java,
    baseUrl = { WumaobiConstants.BASE_URL },
)
