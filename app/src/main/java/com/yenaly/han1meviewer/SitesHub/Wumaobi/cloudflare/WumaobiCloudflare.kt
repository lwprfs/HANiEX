package com.yenaly.han1meviewer.SitesHub.Wumaobi.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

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
    override val cookieStore: CloudflareCookieStore get() = WumaobiCloudflareCookieManager.get()
}

@Singleton
class WumaobiCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "WMBCloudflareCookie",
    cookiePrefix = "wmb_cf_cookie",
    expiryPrefix = "wmb_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): WumaobiCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).wumaobiCloudflareCookieManager()
    }
}

class WumaobiCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "WMBCloudflareInterceptor",
    cookieStore = WumaobiCloudflareCookieManager.get(),
    manager = WumaobiCloudflareManager.get(),
    hostnames = { WumaobiConstants.HOSTNAME },
    baseUrls = { listOf(WumaobiConstants.BASE_URL) },
)

@Singleton
class WumaobiCloudflareManager @Inject constructor(
    cookieStore: WumaobiCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "WMBCloudflareManager",
    cookieStore = cookieStore,
    activityClass = WumaobiCloudflareActivity::class.java,
    baseUrl = { WumaobiConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): WumaobiCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).wumaobiCloudflareManager()
    }
}
