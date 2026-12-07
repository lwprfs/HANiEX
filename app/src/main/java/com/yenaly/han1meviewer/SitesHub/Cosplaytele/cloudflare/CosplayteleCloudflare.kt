package com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CosplayteleCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CTCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = CosplayteleCloudflareCookieManager
}

object CosplayteleCloudflareCookieManager : CloudflareCookieStore(
    tag = "CTCloudflareCookie",
    cookiePrefix = "ct_cf_cookie",
    expiryPrefix = "ct_cf_expiry",
)

class CosplayteleCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CTCloudflareInterceptor",
    cookieStore = CosplayteleCloudflareCookieManager,
    manager = CosplayteleCloudflareManager,
    hostnames = { CosplayteleConstants.HOSTNAME },
    baseUrls = { listOf(CosplayteleConstants.BASE_URL) },
)

object CosplayteleCloudflareManager : CloudflareVerificationManager(
    tag = "CTCloudflareManager",
    cookieStore = CosplayteleCloudflareCookieManager,
    activityClass = CosplayteleCloudflareActivity::class.java,
    baseUrl = { CosplayteleConstants.BASE_URL },
)
