package com.yenaly.han1meviewer.SitesHub.JavGuru.cloudflare

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import com.yenaly.han1meviewer.util.cloudflare.CloudflareVerificationManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class JavGuruCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "JGCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = JavGuruCloudflareCookieManager.get()
}

@Singleton
class JavGuruCloudflareCookieManager @Inject constructor() : CloudflareCookieStore(
    tag = "JGCloudflareCookie",
    cookiePrefix = "jg_cf_cookie",
    expiryPrefix = "jg_cf_expiry",
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavGuruCloudflareCookieManager = SiteNetworkEntryPoint.get(applicationContext).javGuruCloudflareCookieManager()
    }
}

class JavGuruCloudflareInterceptor(
    context: Context,
) : CloudflareChallengeInterceptor(
    context = context,
    tag = "JGCloudflareInterceptor",
    cookieStore = JavGuruCloudflareCookieManager.get(),
    manager = JavGuruCloudflareManager.get(),
    hostnames = { JavGuruConstants.HOSTNAME },
    baseUrls = { listOf(JavGuruConstants.BASE_URL) },
)

@Singleton
class JavGuruCloudflareManager @Inject constructor(
    cookieStore: JavGuruCloudflareCookieManager,
) : CloudflareVerificationManager(
    tag = "JGCloudflareManager",
    cookieStore = cookieStore,
    activityClass = JavGuruCloudflareActivity::class.java,
    baseUrl = { JavGuruConstants.BASE_URL },
) {

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun get(): JavGuruCloudflareManager = SiteNetworkEntryPoint.get(applicationContext).javGuruCloudflareManager()
    }
}
