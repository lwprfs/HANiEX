package com.yenaly.han1meviewer.SitesHub.Balbums.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BalbumsCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "BalbumsCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = BalbumsCloudflareCookieManager.get()
}

@Singleton
class BalbumsCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "BalbumsCloudflareCookie",
    cookiePrefix = "balbums_cf_cookie",
    expiryPrefix = "balbums_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BalbumsCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).balbumsCloudflareCookieManager()
    }
}

class BalbumsCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "BalbumsCloudflareInterceptor",
    cookieStore = BalbumsCloudflareCookieManager.get(),
    manager = BalbumsCloudflareManager.get(),
    hostnames = { BalbumsConstants.HOSTNAME + BalbumsConstants.BUNKR_HOSTS },
    baseUrls = { listOf(BalbumsConstants.BASE_URL) },
)

@Singleton
class BalbumsCloudflareManager @Inject constructor(
    cookieStore: BalbumsCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "BalbumsCloudflareManager",
    cookieStore = cookieStore,
    activityClass = BalbumsCloudflareActivity::class.java,
    baseUrl = { BalbumsConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): BalbumsCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).balbumsCloudflareManager()
    }
}
