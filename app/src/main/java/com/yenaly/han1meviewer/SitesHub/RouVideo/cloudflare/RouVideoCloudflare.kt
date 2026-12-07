package com.yenaly.han1meviewer.SitesHub.RouVideo.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RouVideoCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "RVCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = RouVideoCloudflareCookieManager
}

object RouVideoCloudflareCookieManager : CloudflareCookieStore(
    tag = "RVCloudflareCookie",
    cookiePrefix = "rv_cf_cookie",
    expiryPrefix = "rv_cf_expiry",
)

class RouVideoCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "RVCloudflareInterceptor",
    cookieStore = RouVideoCloudflareCookieManager,
    manager = RouVideoCloudflareManager,
    hostnames = { RouVideoConstants.HOSTNAME },
    baseUrls = { listOf(RouVideoConstants.BASE_URL) },
)

object RouVideoCloudflareManager : CloudflareVerificationManager(
    tag = "RVCloudflareManager",
    cookieStore = RouVideoCloudflareCookieManager,
    activityClass = RouVideoCloudflareActivity::class.java,
    baseUrl = { RouVideoConstants.BASE_URL },
)
