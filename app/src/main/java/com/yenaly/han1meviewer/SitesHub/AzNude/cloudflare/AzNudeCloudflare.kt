package com.yenaly.han1meviewer.SitesHub.AzNude.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AzNudeCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CCCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = AzNudeCloudflareCookieManager.get()
}

@Singleton
class AzNudeCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CCCloudflareCookie",
    cookiePrefix = "aznude_cf_cookie",
    expiryPrefix = "aznude_cf_expiry",
) {

    companion object {
        fun get(): AzNudeCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).azNudeCloudflareCookieManager()
    }
}

class AzNudeCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CCCloudflareInterceptor",
    cookieStore = AzNudeCloudflareCookieManager.get(),
    manager = AzNudeCloudflareManager.get(),
    hostnames = { AzNudeConstants.HOSTNAME },
    baseUrls = { listOf(AzNudeConstants.BASE_URL) },
)

@Singleton
class AzNudeCloudflareManager @Inject constructor(
    cookieStore: AzNudeCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CCCloudflareManager",
    cookieStore = cookieStore,
    activityClass = AzNudeCloudflareActivity::class.java,
    baseUrl = { AzNudeConstants.BASE_URL },
) {

    companion object {
        fun get(): AzNudeCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).azNudeCloudflareManager()
    }
}
