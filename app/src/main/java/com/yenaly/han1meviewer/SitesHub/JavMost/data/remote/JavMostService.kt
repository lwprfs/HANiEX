package com.yenaly.han1meviewer.SitesHub.JavMost.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Url

interface JavMostService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    @GET
    suspend fun getAjax(
        @Url url: String,
        @Header("X-Requested-With") requestedWith: String,
    ): Response<ResponseBody>
}
