package com.yenaly.han1meviewer.SitesHub.FullVideos.cloudflare

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class FullVideosCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "FVCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = FullVideosCloudflareCookieManager
}

object FullVideosCloudflareCookieManager : CloudflareCookieStore(
    tag = "FVCloudflareCookie",
    cookiePrefix = "fv_cf_cookie",
    expiryPrefix = "fv_cf_expiry",
)

class FullVideosCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "FVCloudflareInterceptor",
    cookieStore = FullVideosCloudflareCookieManager,
    manager = FullVideosCloudflareManager,
    hostnames = { FullVideosConstants.HOSTNAME },
    baseUrls = { listOf(FullVideosConstants.BASE_URL) },
)

object FullVideosCloudflareManager : CloudflareVerificationManager(
    tag = "FVCloudflareManager",
    cookieStore = FullVideosCloudflareCookieManager,
    activityClass = FullVideosCloudflareActivity::class.java,
    baseUrl = { FullVideosConstants.BASE_URL },
)
