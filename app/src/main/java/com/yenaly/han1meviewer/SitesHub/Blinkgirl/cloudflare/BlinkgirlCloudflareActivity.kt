package com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare

import com.yenaly.han1meviewer.util.cloudflare.BaseCloudflareActivity
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore

class BlinkgirlCloudflareActivity : BaseCloudflareActivity() {
    override val tag = "BLCloudflareActivity"
    override val cookieStore: CloudflareCookieStore get() = BlinkgirlCloudflareCookieManager
}
