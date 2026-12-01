package com.yenaly.han1meviewer.SitesHub.Blinkgirl.cloudflare

import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore

object BlinkgirlCloudflareCookieManager : CloudflareCookieStore(
    tag = "BLCloudflareCookie",
    cookiePrefix = "bl_cf_cookie",
    expiryPrefix = "bl_cf_expiry",
)
