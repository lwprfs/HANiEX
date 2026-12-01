package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Url

interface HornySimpService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    @Headers(
        "Accept: application/json, text/javascript, */*; q=0.01",
        "X-Requested-With: XMLHttpRequest",
    )
    @GET
    suspend fun getJson(@Url url: String): Response<ResponseBody>

    @Headers(
        "Accept: */*",
        "X-Requested-With: XMLHttpRequest",
    )
    @POST
    suspend fun postJson(
        @Url url: String,
        @Header("X-WP-Nonce") nonce: String,
        @Header("Referer") referer: String,
        @Header("Origin") origin: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>
}
