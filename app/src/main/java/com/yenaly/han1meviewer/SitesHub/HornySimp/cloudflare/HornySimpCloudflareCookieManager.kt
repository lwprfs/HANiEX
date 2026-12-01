package com.yenaly.han1meviewer.SitesHub.HornySimp.cloudflare

import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore

object HornySimpCloudflareCookieManager : CloudflareCookieStore(
    tag = "HSimpCloudflareCookie",
    cookiePrefix = "hsimp_cf_cookie",
    expiryPrefix = "hsimp_cf_expiry",
)
