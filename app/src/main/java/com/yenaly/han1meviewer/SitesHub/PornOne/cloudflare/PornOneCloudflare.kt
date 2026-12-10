package com.yenaly.han1meviewer.SitesHub.PornOne.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PornOneCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "PornOneCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = PornOneCloudflareCookieManager.get()
}

@Singleton
class PornOneCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "PornOneCloudflareCookie",
    cookiePrefix = "pornone_cf_cookie",
    expiryPrefix = "pornone_cf_expiry",
) {

    companion object {
        fun get(): PornOneCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).pornOneCloudflareCookieManager()
    }
}

class PornOneCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "PornOneCloudflareInterceptor",
    cookieStore = PornOneCloudflareCookieManager.get(),
    manager = PornOneCloudflareManager.get(),
    hostnames = { PornOneConstants.HOSTNAME },
    baseUrls = { listOf(PornOneConstants.BASE_URL) },
)

@Singleton
class PornOneCloudflareManager @Inject constructor(
    cookieStore: PornOneCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "PornOneCloudflareManager",
    cookieStore = cookieStore,
    activityClass = PornOneCloudflareActivity::class.java,
    baseUrl = { PornOneConstants.BASE_URL },
) {

    companion object {
        fun get(): PornOneCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).pornOneCloudflareManager()
    }
}
