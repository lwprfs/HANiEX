package com.yenaly.han1meviewer.SitesHub.XFetish.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class XFetishCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "XFetishCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = XFetishCloudflareCookieManager.get()
}

@Singleton
class XFetishCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "XFetishCloudflareCookie",
    cookiePrefix = "xfetish_cf_cookie",
    expiryPrefix = "xfetish_cf_expiry",
) {

    companion object {
        fun get(): XFetishCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).xfetishCloudflareCookieManager()
    }
}

class XFetishCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "XFetishCloudflareInterceptor",
    cookieStore = XFetishCloudflareCookieManager.get(),
    manager = XFetishCloudflareManager.get(),
    hostnames = { XFetishConstants.HOSTNAME },
    baseUrls = { listOf(XFetishConstants.BASE_URL) },
)

@Singleton
class XFetishCloudflareManager @Inject constructor(
    cookieStore: XFetishCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "XFetishCloudflareManager",
    cookieStore = cookieStore,
    activityClass = XFetishCloudflareActivity::class.java,
    baseUrl = { XFetishConstants.BASE_URL },
) {

    companion object {
        fun get(): XFetishCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).xfetishCloudflareManager()
    }
}
