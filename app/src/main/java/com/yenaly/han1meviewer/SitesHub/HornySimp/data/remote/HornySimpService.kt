package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Url

interface HornySimpService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    /** Same headers the site's own search-suggest script sends. */
    @Headers(
        "Accept: application/json, text/javascript, */*; q=0.01",
        "X-Requested-With: XMLHttpRequest",
    )
    @GET
    suspend fun getJson(@Url url: String): Response<ResponseBody>
}
