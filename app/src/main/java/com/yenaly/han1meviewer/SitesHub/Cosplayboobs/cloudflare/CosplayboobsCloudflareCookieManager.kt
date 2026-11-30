package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.cloudflare

import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore

object CosplayboobsCloudflareCookieManager : CloudflareCookieStore(
    tag = "CTCloudflareCookie",
    cookiePrefix = "ct_cf_cookie",
    expiryPrefix = "ct_cf_expiry",
)
