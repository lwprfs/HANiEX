package com.yenaly.han1meviewer.SitesHub.MissAV.data.remote
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import com.yenaly.han1meviewer.EMPTY_STRING
import com.yenaly.han1meviewer.HJson
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.jsoup.Jsoup
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

import com.yenaly.han1meviewer.SitesHub.MissAV.common.MissAvConstants
import com.yenaly.han1meviewer.SitesHub.MissAV.data.parser.MissAvParser
import com.yenaly.han1meviewer.SitesHub.MissAV.data.model.MissAvVideoInfo
import com.yenaly.han1meviewer.SitesHub.MissAV.data.model.RecommendationsResponse
import dagger.Lazy
@Singleton
class MissAvNetworkRepo @Inject constructor(
    private val missAvNetwork: Lazy<MissAvNetwork>,
) {

    private val recommMap: MutableMap<String, String> = ConcurrentHashMap()
    private val uuid by lazy { Preferences.missAvUuid }

    private suspend fun <T> retryWithBackoff(
        operation: suspend () -> T,
        maxRetries: Int = MAX_RETRY_COUNT,
        onRetry: suspend (Int, Throwable) -> Unit = { attempt, _ ->
            Log.w(TAG, "Retry attempt $attempt")
        }
    ): T {
        var lastException: Throwable? = null
        repeat(maxRetries) { attempt ->
            try {
                return operation()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                lastException = e
                Log.w(TAG, "Attempt ${attempt + 1}/$maxRetries failed: ${e.message}")
                if (attempt < maxRetries - 1) {
                    val delayMs = RETRY_DELAY_MS * (attempt + 1)
                    Log.d(TAG, "Retrying in ${delayMs}ms...")
                    delay(delayMs)
                }
            }
        }
        throw lastException ?: IllegalStateException("All retries failed")
    }

    fun getHomePage() = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff(
                operation = {
                    val response = missAvNetwork.get().missAvService.getPopularVideos(1)
                    if (response.isSuccessful) {
                        val body = response.body()?.string() ?: EMPTY_STRING
                        val parseResult = MissAvParser.homePage(body)
                        if (parseResult is WebsiteState.Success) {
                            parseResult
                        } else {
                            throw IllegalStateException("Failed to parse home page")
                        }
                    } else {

                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare") ||
                                    errorBody.contains("cf_")) {
                                    Log.w(TAG, "Cloudflare challenge detected")
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                } else {
                                    throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                                }
                            }
                            429 -> {
                                Log.w(TAG, "Rate limited, retrying...")
                                throw IllegalStateException("Rate limited")
                            }
                            500, 502, 503, 504 -> {
                                Log.w(TAG, "Server error ${response.code()}, retrying...")
                                throw IllegalStateException("Server error: ${response.code()}")
                            }
                            else -> {
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                        }
                    }
                },
                onRetry = { attempt, throwable ->
                    Log.w(TAG, "Home page retry $attempt: ${throwable.message}")
                    if (throwable is CloudFlareBlockedException) {

                        delay(RETRY_DELAY_MS * 2 * (attempt + 1))
                    }
                }
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Home page error", e)
            val errorState = when (e) {
                is CloudFlareBlockedException -> WebsiteState.Error(e)
                is java.net.SocketTimeoutException -> WebsiteState.Error(
                    IllegalStateException("Network timeout. The site may be under heavy load. Please try again.")
                )
                is java.net.UnknownHostException -> WebsiteState.Error(
                    IllegalStateException("Cannot reach the server. Please check your internet connection.")
                )
                else -> WebsiteState.Error(e)
            }
            emit(errorState)
        }
    }.flowOn(Dispatchers.IO)

    fun getPopularVideos(page: Int) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff(
                operation = {
                    val response = missAvNetwork.get().missAvService.getPopularVideos(page)
                    if (response.isSuccessful) {
                        val body = response.body()?.string() ?: EMPTY_STRING
                        MissAvParser.popularPage(body)
                    } else {
                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare")) {
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                }
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                            else -> throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                        }
                    }
                }
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Popular videos error", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun getGenreVideosSync(
        genrePath: String,
        page: Int = 1,
        sort: String? = null,
        filter: String? = null
    ): List<HanimeInfo> {
        return try {
            retryWithBackoff(
                operation = {
                    val response = missAvNetwork.get().missAvService.getGenreVideos(genrePath, page, sort, filter)
                    if (response.isSuccessful) {
                        val body = response.body()?.string() ?: EMPTY_STRING
                        val document = Jsoup.parse(body)
                        document.select("div.thumbnail").map { element ->
                            MissAvParser.parseVideoCardPublic(element)
                        }
                    } else {
                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare")) {
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                }
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                            else -> throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                        }
                    }
                }
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Genre videos error", e)
            emptyList()
        }
    }

    fun getGenreVideos(genrePath: String, page: Int = 1, sort: String? = null, filter: String? = null) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff(
                operation = {
                    val response = missAvNetwork.get().missAvService.getGenreVideos(genrePath, page, sort, filter)
                    if (response.isSuccessful) {
                        val body = response.body()?.string() ?: EMPTY_STRING
                        MissAvParser.searchResults(body)
                    } else {
                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare")) {
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                }
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                            else -> throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                        }
                    }
                }
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Genre videos error", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getLatestVideos(page: Int) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff(
                operation = {
                    val response = missAvNetwork.get().missAvService.getLatestVideos(page)
                    if (response.isSuccessful) {
                        val body = response.body()?.string() ?: EMPTY_STRING
                        MissAvParser.popularPage(body)
                    } else {
                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare")) {
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                }
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                            else -> throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                        }
                    }
                }
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Latest videos error", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun searchVideos(query: String, page: Int, sort: String? = null, filter: String? = null) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff(
                operation = {
                    val response = missAvNetwork.get().missAvService.searchVideos(query, page, sort, filter)
                    if (response.isSuccessful) {
                        val body = response.body()?.string() ?: EMPTY_STRING
                        val document = Jsoup.parse(body)

                        if (document.selectFirst("div[x-data*=handleRecommendResponse]") != null) {
                            val recommId = recommMap[query]
                            val apiResponse = if (page == 1 || recommId == null) {
                                val searchData = MissAvApiHelper.searchData(query)
                                val url = MissAvApiHelper.searchURL(uuid)
                                missAvNetwork.get().missAvService.searchApi(
                                    url,
                                    searchData.toRequestBody("application/json".toMediaType())
                                )
                            } else {
                                val recommData = """{"count":24,"cascadeCreate":true}"""
                                val url = MissAvApiHelper.recommURL(recommId)
                                missAvNetwork.get().missAvService.recommendApi(
                                    url,
                                    recommData.toRequestBody("application/json".toMediaType())
                                )
                            }

                            if (apiResponse.isSuccessful) {
                                val apiBody = apiResponse.body()?.string() ?: EMPTY_STRING
                                val data = HJson.decodeFromString<RecommendationsResponse>(apiBody)
                                recommMap[query] = data.recommId
                                MissAvParser.parseApiSearchResults(apiBody)
                            } else {
                                when (apiResponse.code()) {
                                    403, 429 -> throw IllegalStateException("Rate limited or blocked")
                                    else -> PageLoadingState.NoMoreData
                                }
                            }
                        } else {
                            MissAvParser.searchResults(body)
                        }
                    } else {
                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare")) {
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                }
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                            else -> throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                        }
                    }
                }
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Search videos error", e)
            when (e) {
                is CloudFlareBlockedException -> emit(PageLoadingState.Error(e))
                is java.net.SocketTimeoutException -> emit(
                    PageLoadingState.Error(IllegalStateException("Search timed out. Please try again."))
                )
                else -> emit(PageLoadingState.Error(e))
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Loads the video page. Cloudflare answers 5xx (502 "origin overloaded", 520-524) when the
     * origin hiccups; those are transient, so instead of failing straight away we retry and also
     * try the other known mirrors of the site before giving up.
     */
    private suspend fun fetchVideoPage(path: String): VideoLoadingState<MissAvVideoInfo> {
        val service = missAvNetwork.get().missAvService
        val response = service.getVideoDetail(path)
        if (response.isSuccessful) {
            return MissAvParser.parseVideoDetail(response.body()?.string() ?: EMPTY_STRING)
        }
        val code = response.code()
        when {
            code == 403 -> {
                val errorBody = response.errorBody()?.string() ?: ""
                if (errorBody.contains("Just a moment") || errorBody.contains("Cloudflare")) {
                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                }
                throw IllegalStateException("HTTP $code: ${response.message()}")
            }
            code == 404 -> return VideoLoadingState.NoContent
            code >= 500 -> {
                response.errorBody()?.close()
                val current = Preferences.missAvBaseUrl.trimEnd('/')
                for (mirror in MissAvConstants.MISSAV_URL) {
                    val mirrorBase = mirror.trimEnd('/')
                    if (mirrorBase.equals(current, ignoreCase = true)) continue
                    val mirrored = try {
                        service.getVideoDetailFromUrl(mirrorBase + path)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Mirror $mirrorBase failed: ${e.message}")
                        continue
                    }
                    if (mirrored.isSuccessful) {
                        val parsed = MissAvParser.parseVideoDetail(mirrored.body()?.string() ?: EMPTY_STRING)
                        if (parsed is VideoLoadingState.Success) return parsed
                    } else {
                        mirrored.errorBody()?.close()
                    }
                }
                throw ServerBusyException(code)
            }
            else -> throw IllegalStateException("HTTP $code: ${response.message()}")
        }
    }

    class ServerBusyException(code: Int) : IllegalStateException(
        "MissAV server is temporarily unavailable (HTTP $code). Please try again in a minute."
    )

    fun getVideoDetail(path: String) = flow {
        emit(VideoLoadingState.Loading)
        try {
            val result = retryWithBackoff(
                maxRetries = VIDEO_PAGE_RETRY_COUNT,
                operation = { fetchVideoPage(path) },
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Video detail error", e)
            when (e) {
                is CloudFlareBlockedException -> emit(VideoLoadingState.Error(e))
                is java.net.SocketTimeoutException -> emit(
                    VideoLoadingState.Error(IllegalStateException("Video loading timed out. Please try again."))
                )
                else -> emit(VideoLoadingState.Error(e))
            }
        }
    }.flowOn(Dispatchers.IO)

    fun getRelatedVideos(videoId: String) = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff(
                operation = {
                    val url = MissAvApiHelper.relatedURL()
                    val body = MissAvApiHelper.relatedData(uuid, videoId)
                    val response = missAvNetwork.get().missAvService.relatedApi(
                        url,
                        body.toRequestBody("application/json".toMediaType())
                    )

                    if (response.isSuccessful) {
                        val bodyString = response.body()?.string() ?: EMPTY_STRING
                        val relatedVideos = MissAvParser.parseRelatedVideos(bodyString)
                        WebsiteState.Success(relatedVideos)
                    } else {
                        when (response.code()) {
                            403 -> {
                                val errorBody = response.errorBody()?.string() ?: ""
                                if (errorBody.contains("Just a moment") ||
                                    errorBody.contains("Cloudflare")) {
                                    throw CloudFlareBlockedException("Cloudflare challenge detected for MissAV")
                                }
                                throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                            }
                            else -> throw IllegalStateException("HTTP ${response.code()}: ${response.message()}")
                        }
                    }
                }
            )
            emit(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Related videos error", e)
            emit(WebsiteState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        private const val TAG = "MissAvNetworkRepo"
        private const val MAX_RETRY_COUNT = 3
        private const val VIDEO_PAGE_RETRY_COUNT = 4
        private const val RETRY_DELAY_MS = 2000L

        fun instance(): MissAvNetworkRepo = SiteObjectsEntryPoint.get(applicationContext).missAvNetworkRepo()
    }
}

object MissAvApiHelper {

    private const val TAG = "MissAvApiHelper"

    fun searchURL(uuid: String): String {
        val path = "/missav-default/search/users/$uuid/items/?frontend_timestamp=${System.currentTimeMillis()}"
        val signedPath = generateHMACSignature(path, MissAvConstants.MISSAV_PUBLIC_TOKEN)
        return "${MissAvConstants.MISSAV_API_URL}$signedPath"
    }

    fun recommURL(recommId: String): String {
        val path = "/missav-default/recomms/next/items/$recommId?frontend_timestamp=${System.currentTimeMillis()}"
        val signedPath = generateHMACSignature(path, MissAvConstants.MISSAV_PUBLIC_TOKEN)
        return "${MissAvConstants.MISSAV_API_URL}$signedPath"
    }

    fun relatedURL(): String {
        val path = "/missav-default/batch/?frontend_timestamp=${System.currentTimeMillis()}"
        val signedPath = generateHMACSignature(path, MissAvConstants.MISSAV_PUBLIC_TOKEN)
        return "${MissAvConstants.MISSAV_API_URL}$signedPath"
    }

    fun searchData(query: String): String = buildJsonObject {
        put("searchQuery", query)
        put("count", 24)
        put("scenario", "search")
        put("returnProperties", true)
        putJsonArray("includedProperties") {
            add("title_en")
            add("dm")
        }
        put("cascadeCreate", true)
    }.toString()

    fun relatedData(uuid: String, entryId: String): String {
        fun buildRequestObject(scenario: String) = buildJsonObject {
            put("method", "POST")
            put("path", "/recomms/items/$entryId/items/")
            putJsonObject("params") {
                put("targetUserId", uuid)
                put("count", 16)
                put("scenario", scenario)
                put("returnProperties", true)
                putJsonArray("includedProperties") {
                    add("title_en")
                    add("dm")
                }
                put("cascadeCreate", true)
            }
        }

        return buildJsonObject {
            putJsonArray("requests") {
                add(buildRequestObject("mobile-watch-next"))
            }
            put("distinctRecomms", true)
        }.toString()
    }

    private fun generateHMACSignature(data: String, key: String): String = try {
        val secretKeySpec = SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA1")
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(secretKeySpec)

        val hashBytes = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        val hexString = hashBytes.joinToString("") { "%02x".format(it) }

        "$data&frontend_sign=$hexString"
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.e(TAG, "HMAC signature generation failed", e)
        data
    }
}
