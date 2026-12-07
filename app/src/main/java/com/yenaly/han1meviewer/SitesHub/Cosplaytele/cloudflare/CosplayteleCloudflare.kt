package com.yenaly.han1meviewer.SitesHub.Cosplaytele.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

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
    override val cookieStore: CloudflareCookieStore get() = CosplayteleCloudflareCookieManager.get()
}

@Singleton
class CosplayteleCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "CTCloudflareCookie",
    cookiePrefix = "ct_cf_cookie",
    expiryPrefix = "ct_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayteleCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).cosplayteleCloudflareCookieManager()
    }
}

class CosplayteleCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "CTCloudflareInterceptor",
    cookieStore = CosplayteleCloudflareCookieManager.get(),
    manager = CosplayteleCloudflareManager.get(),
    hostnames = { CosplayteleConstants.HOSTNAME },
    baseUrls = { listOf(CosplayteleConstants.BASE_URL) },
)

@Singleton
class CosplayteleCloudflareManager @Inject constructor(
    cookieStore: CosplayteleCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "CTCloudflareManager",
    cookieStore = cookieStore,
    activityClass = CosplayteleCloudflareActivity::class.java,
    baseUrl = { CosplayteleConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): CosplayteleCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).cosplayteleCloudflareManager()
    }
}
