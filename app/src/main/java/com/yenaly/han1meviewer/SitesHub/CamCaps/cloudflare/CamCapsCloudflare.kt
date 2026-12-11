package com.yenaly.han1meviewer.SitesHub.CamCaps.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CamCapsCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CCCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = CamCapsCloudflareCookieManager.get()
}

@Singleton
class CamCapsCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CCCloudflareCookie",
    cookiePrefix = "camcaps_cf_cookie",
    expiryPrefix = "camcaps_cf_expiry",
) {

    companion object {
        fun get(): CamCapsCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).camCapsCloudflareCookieManager()
    }
}

class CamCapsCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CCCloudflareInterceptor",
    cookieStore = CamCapsCloudflareCookieManager.get(),
    manager = CamCapsCloudflareManager.get(),
    hostnames = { CamCapsConstants.HOSTNAME },
    baseUrls = { listOf(CamCapsConstants.BASE_URL) },
)

@Singleton
class CamCapsCloudflareManager @Inject constructor(
    cookieStore: CamCapsCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CCCloudflareManager",
    cookieStore = cookieStore,
    activityClass = CamCapsCloudflareActivity::class.java,
    baseUrl = { CamCapsConstants.BASE_URL },
) {

    companion object {
        fun get(): CamCapsCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).camCapsCloudflareManager()
    }
}
