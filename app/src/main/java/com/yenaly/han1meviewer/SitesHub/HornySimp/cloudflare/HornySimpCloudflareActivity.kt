package com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare

import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore

class HornySimpCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "HSimpCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = HornySimpCloudflareCookieManager
}
