package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url

interface CandidShinyService {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    /** `POST /search`, form field `search` (from the site's search form markup). */
    @FormUrlEncoded
    @POST
    suspend fun search(
        @Url url: String,
        @Field("search") query: String,
    ): Response<ResponseBody>
}
