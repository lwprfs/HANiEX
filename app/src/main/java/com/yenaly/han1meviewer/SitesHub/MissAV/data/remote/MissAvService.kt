package com.yenaly.han1meviewer.SitesHub.MissAV.data.remote
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface MissAvService {

    @GET("/")
    suspend fun getHomePage(): Response<ResponseBody>

    @GET("en/today-hot")
    suspend fun getPopularVideos(
        @Query("page") page: Int = 1,
    ): Response<ResponseBody>

    @GET("en/new")
    suspend fun getLatestVideos(
        @Query("page") page: Int = 1,
    ): Response<ResponseBody>

    @GET("{genrePath}")
    suspend fun getGenreVideos(
        @Path("genrePath", encoded = true) genrePath: String,
        @Query("page") page: Int = 1,
        @Query("sort") sort: String? = null,
        @Query("filter") filter: String? = null,
    ): Response<ResponseBody>

    @GET("en/search/{query}")
    suspend fun searchVideos(
        @Path("query") query: String,
        @Query("page") page: Int = 1,
        @Query("sort") sort: String? = null,
        @Query("filter") filter: String? = null,
    ): Response<ResponseBody>

    // The page HTML is edge-cached by Cloudflare. Forcing "no-cache" makes every request hit the
    // (often overloaded) origin, which answers 502. The marker header tells MissAvNetwork to send
    // the request like a normal browser navigation instead.
    @Headers("X-Allow-Edge-Cache: 1")
    @GET("{path}")
    suspend fun getVideoDetail(
        @Path("path", encoded = true) path: String,
    ): Response<ResponseBody>

    @Headers("X-Allow-Edge-Cache: 1")
    @GET
    suspend fun getVideoDetailFromUrl(@Url url: String): Response<ResponseBody>

    @POST
    suspend fun searchApi(
        @Url url: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @POST
    suspend fun relatedApi(
        @Url url: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @POST
    suspend fun recommendApi(
        @Url url: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET
    suspend fun getPageUrl(@Url url: String): Response<ResponseBody>

    @GET
    suspend fun getJson(
        @Url url: String,
        @Header("Accept") accept: String = "application/json, text/plain, */*",
        @Header("X-XSRF-TOKEN") xsrf: String? = null,
    ): Response<ResponseBody>

    @POST
    suspend fun postJson(
        @Url url: String,
        @Body body: RequestBody,
        @Header("Accept") accept: String = "application/json, text/plain, */*",
        @Header("X-XSRF-TOKEN") xsrf: String? = null,
    ): Response<ResponseBody>

    @HTTP(method = "DELETE", hasBody = true)
    suspend fun deleteJson(
        @Url url: String,
        @Body body: RequestBody,
        @Header("Accept") accept: String = "application/json, text/plain, */*",
        @Header("X-XSRF-TOKEN") xsrf: String? = null,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST
    suspend fun postForm(
        @Url url: String,
        @FieldMap fields: Map<String, String>,
    ): Response<ResponseBody>
}
