package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare

import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore

class CosplayboobsCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "CTCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = CosplayboobsCloudflareCookieManager
}
