package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import android.util.Log
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryCategory
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryFormPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryInfoPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryListingFilters
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryListingPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberrySubmitResult
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryPageParser
import com.yenaly.han1meviewer.util.applicationContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryProfileCache
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryAnnouncementEntry
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryPageInfo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryPictureCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberrySearchResult
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryTag
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryUserProfile
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoDetail
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StreamResult
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryListingParser
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryWatchParser
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.ResponseBody
import org.jsoup.Jsoup
import retrofit2.Response
import dagger.Lazy

@Singleton
class StrawberryNetworkRepo @Inject constructor(
    private val strawberryCookieManager: Lazy<StrawberryCookieManager>,
    private val strawberryDailyViewLimit: Lazy<StrawberryDailyViewLimit>,
    private val strawberryNetwork: Lazy<StrawberryNetwork>,
    private val strawberryProfileCache: Lazy<StrawberryProfileCache>,
) {


    private class StrawberryHttpException(
        val httpCode: Int,
        override val message: String,
    ) : RuntimeException(message)

    private suspend fun <T> retryWithBackoff(operation: suspend () -> T): T {
        var lastError: Throwable? = null
        repeat(MAX_RETRY_COUNT) { attempt ->
            try {
                return operation()
            } catch (e: StrawberryHttpException) {
                if (e.httpCode == 404 || e.httpCode == 401 || e.httpCode == 403) {
                    throw e
                }
                lastError = e
            } catch (e: Exception) {
                // 取消不是网络错误，直接抛出，不上报 / 不重试
                if (e is CancellationException) throw e
                lastError = e
            }
            Log.w(TAG, "Attempt ${attempt + 1}/$MAX_RETRY_COUNT failed: ${lastError.message}")
            if (attempt < MAX_RETRY_COUNT - 1) {
                delay(RETRY_DELAY_MS * (attempt + 1))
            }
        }
        throw lastError ?: IllegalStateException("All retries failed")
    }

    private fun Response<ResponseBody>.toHtmlOrThrow(): String {
        val code = code()
        val bodyText = body()?.string().orEmpty()
        when {
            isSuccessful -> return bodyText
            code == 429 -> throw StrawberryHttpException(
                429,
                "Strawberry is rate limiting requests. Wait a minute and try again.",
            )
            code == 401 || code == 403 -> {
                strawberryCookieManager.get().clearCookies()
                throw StrawberryHttpException(code, "Session expired (HTTP $code). Log in again.")
            }
            code == 404 -> throw StrawberryHttpException(
                404,
                "Content not found on Strawberry (404). Try a different mirror.",
            )
            code in 500..599 -> throw StrawberryHttpException(
                code,
                "Strawberry server error (HTTP $code). Retry in a moment.",
            )
            else -> throw StrawberryHttpException(code, "Unexpected response (HTTP $code).")
        }
    }

    fun getHomePage(
        page: Int = 1,
        query: String? = null,
        field: String? = null,
        length: String? = null,
        date: String? = null,
        sort: String? = null,
    ) = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getRootPage(
                    page = page.takeIf { it > 1 },
                )
                val html = response.toHtmlOrThrow()
                StrawberryListingParser.parseHomePage(html, strawberryNetwork.get().baseUrl)
            }
            result.currentUsername?.let(strawberryProfileCache.get()::setCurrentUsername)
            emit(WebsiteState.Success(result))
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getHomePage failed", e)
            emit(WebsiteState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getHomePagePaged(
        page: Int,
        query: String? = null,
        field: String? = null,
        length: String? = null,
        date: String? = null,
        sort: String? = null,
    ) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getRootPage(
                    page = page.takeIf { it > 1 },
                )
                val html = response.toHtmlOrThrow()
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                val cards = StrawberryListingParser.parseVideoCards(doc, strawberryNetwork.get().baseUrl)
                val pageInfo = StrawberryListingParser.parsePaginator(doc, strawberryNetwork.get().baseUrl, page)
                if (cards.isEmpty()) PageLoadingState.NoMoreData
                else PageLoadingState.Success(cards to pageInfo)
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getHomePagePaged failed", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun searchVideos(
        page: Int,
        query: String,
        field: String,
        length: String,
        date: String,
        sort: String,
    ) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val base = strawberryNetwork.get().baseUrl
                var html: String? = null
                if (page <= 1) {
                    html = runCatching {
                        strawberryNetwork.get().service.postForm(
                            url = StrawberryConstants.Paths.SEARCH_RESULT,
                            fields = mapOf("text" to query, "submit" to "Search"),
                        ).takeIf { it.isSuccessful }?.body()?.string()
                    }.getOrNull()?.takeIf { StrawberryListingParser.parseVideoCards(it, base).isNotEmpty() }
                }
                if (html == null) {
                    html = strawberryNetwork.get().service.getPage(
                        path = StrawberryConstants.Paths.SEARCH_RESULT,
                        query = buildMap {
                            put("text", query)
                            if (page > 1) put("page", page.toString())
                        },
                    ).toHtmlOrThrow()
                }
                val doc = Jsoup.parse(html, base)
                val cards = StrawberryListingParser.parseVideoCards(doc, base)
                val pageInfo = StrawberryListingParser.parsePaginator(doc, base, page)
                val heading = StrawberryListingParser.parseHeading(html, base)
                if (cards.isEmpty()) PageLoadingState.NoMoreData
                else PageLoadingState.Success(
                    StrawberrySearchResult(
                        query = query,
                        field = field,
                        pageInfo = pageInfo,
                        cards = cards,
                        headingText = heading,
                    )
                )
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "searchVideos failed", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getTagPage(
        tagName: String,
        page: Int,
        query: String?,
        field: String?,
        length: String?,
        date: String?,
        sort: String?,
    ) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getTagPage(
                    tagName = tagName,
                    page = page.takeIf { it > 1 },
                )
                val html = response.toHtmlOrThrow()
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                val cards = StrawberryListingParser.parseVideoCards(doc, strawberryNetwork.get().baseUrl)
                val pageInfo = StrawberryListingParser.parsePaginator(doc, strawberryNetwork.get().baseUrl)
                val heading = StrawberryListingParser.parseHeading(html, strawberryNetwork.get().baseUrl)
                if (cards.isEmpty()) PageLoadingState.NoMoreData
                else PageLoadingState.Success(
                    StrawberrySearchResult(
                        query = query,
                        field = field ?: StrawberryConstants.SEARCH_FIELD_TAG,
                        pageInfo = pageInfo,
                        cards = cards,
                        headingText = heading,
                    )
                )
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getTagPage failed", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getTagsPage(
        page: Int = 1,
        query: String? = null,
        sort: String? = "popular",
    ) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getTags(
                    page = page.takeIf { it > 1 },
                    query = query?.takeIf { it.isNotBlank() },
                    sort = sort?.takeIf { it.isNotBlank() },
                )
                val html = response.toHtmlOrThrow()
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                val tags = StrawberryListingParser.parseTagCloud(doc)
                val pageInfo = StrawberryListingParser.parsePaginator(doc, strawberryNetwork.get().baseUrl)
                if (tags.isEmpty()) PageLoadingState.NoMoreData
                else PageLoadingState.Success(tags to pageInfo)
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getTagsPage failed", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getPicturesPage(
        page: Int = 1,
        query: String? = null,
    ) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getPictures(
                    page = page.takeIf { it > 1 },
                    query = query?.takeIf { it.isNotBlank() },
                )
                val html = response.toHtmlOrThrow()
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                val cards: List<StrawberryPictureCard> =
                    StrawberryListingParser.parsePictureCards(doc, strawberryNetwork.get().baseUrl)
                val pageInfo = StrawberryListingParser.parsePaginator(doc, strawberryNetwork.get().baseUrl)
                if (cards.isEmpty()) PageLoadingState.NoMoreData
                else PageLoadingState.Success(cards to pageInfo)
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getPicturesPage failed", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getAnnouncements() = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getAnnouncements()
                val html = response.toHtmlOrThrow()
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                StrawberryListingParser.parseAnnouncementEntries(doc)
            }
            emit(WebsiteState.Success(result))
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getAnnouncements failed", e)
            emit(WebsiteState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getVideoDetail(videoId: String, quality: String? = null) = flow {
        emit(VideoLoadingState.Loading)
        try {
            val watchUrl = strawberryNetwork.get().baseUrl.trimEnd('/') + "/file" + videoId +
                    (quality?.takeIf { it.isNotBlank() }?.let { "?quality=$it" } ?: "")
            val result = retryWithBackoff {
                var dailyLimitReached = false
                val firstDetail = runCatching {
                    val response = strawberryNetwork.get().service.getWatchPage(
                        videoId = videoId,
                        quality = quality?.takeIf { it.isNotBlank() },
                    )
                    if (response.code() == 404) return@runCatching null
                    val html = response.toHtmlOrThrow()
                    if (strawberryDailyViewLimit.get().isLimitPage(html)) {
                        dailyLimitReached = true
                        return@runCatching null
                    }
                    if (StrawberryListingParser.isLoginRequiredPage(html)) {
                        Log.w(TAG, "watch page shows login form (attempt 1)")
                        return@runCatching null
                    }
                    StrawberryWatchParser.parseWatchPage(html, watchUrl)
                }.getOrNull()

                if (dailyLimitReached) {
                    return@retryWithBackoff VideoLoadingState.Error(StrawberryDailyViewLimitException())
                }
                val detail = firstDetail ?: run {
                    Log.w(
                        TAG,
                        "watch parse failed, retrying once with refreshed cookies. " +
                                "jarChars=${strawberryCookieManager.get().cookiesRaw.length}, " +
                                "adPass=${strawberryCookieManager.get().hasAdPass}",
                    )
                    val retryResponse = strawberryNetwork.get().service.getWatchPage(
                        videoId = videoId,
                        quality = quality?.takeIf { it.isNotBlank() },
                    )
                    if (retryResponse.code() == 404) {
                        return@retryWithBackoff VideoLoadingState.NoContent
                    }
                    val retryHtml = retryResponse.toHtmlOrThrow()
                    if (strawberryDailyViewLimit.get().isLimitPage(retryHtml)) {
                        return@retryWithBackoff VideoLoadingState.Error(StrawberryDailyViewLimitException())
                    }
                    if (StrawberryListingParser.isLoginRequiredPage(retryHtml)) {
                        return@retryWithBackoff VideoLoadingState.Error(
                            IllegalStateException(
                                "Session expired on this mirror. Sign in again from Settings, " +
                                        "or switch to a different mirror.",
                            ),
                        )
                    }
                    val retryDetail = StrawberryWatchParser.parseWatchPage(retryHtml, watchUrl)
                    if (retryDetail == null) {
                        Log.w(
                            TAG,
                            "watch parse failed twice; html length=${retryHtml.length}",
                        )
                        return@retryWithBackoff VideoLoadingState.Error(
                            IllegalStateException(
                                "This mirror returned a page without the watch layout twice. " +
                                        "Switch mirror from Cookies settings.",
                            ),
                        )
                    }
                    retryDetail
                }

                if (detail.isLocked) {
                    return@retryWithBackoff VideoLoadingState.Error(
                        IllegalStateException(
                            applicationContext.getString(R.string.strawberry_video_locked),
                        ),
                    )
                }
                val normalized = if (detail.videoId.isBlank()) {
                    detail.copy(videoId = videoId)
                } else {
                    detail
                }
                VideoLoadingState.Success(normalized)
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getVideoDetail failed", e)
            emit(VideoLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchStreamUrlForQuality(
        videoId: String,
        quality: String,
    ): StreamResult? {
        if (videoId.isBlank()) {
            Log.w(TAG, "fetchStreamUrlForQuality called with blank videoId")
            return null
        }
        return try {
            retryWithBackoff {
                val response = strawberryNetwork.get().service.getWatchPage(
                    videoId = videoId,
                    quality = quality,
                )
                if (response.code() == 404) return@retryWithBackoff null
                val html = response.toHtmlOrThrow()
                StrawberryWatchParser.parseStreamFromPage(html, strawberryNetwork.get().baseUrl, quality)
            }
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "fetchStreamUrlForQuality failed for $quality", e)
            null
        }
    }

    fun getUserProfile(username: String, page: Int = 1) = flow {
        emit(VideoLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val response = strawberryNetwork.get().service.getUserProfile(
                    username = username,
                    page = page.takeIf { it > 1 },
                )
                if (response.code() == 404) {
                    return@retryWithBackoff VideoLoadingState.NoContent
                }
                val html = response.toHtmlOrThrow()
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                val profile = parseUserProfile(doc, strawberryNetwork.get().baseUrl, username)
                if (profile == null) {
                    VideoLoadingState.Error(IllegalStateException("Could not parse the user profile."))
                } else {
                    VideoLoadingState.Success(profile)
                }
            }
            if (result is VideoLoadingState.Success && result.info.isCurrentUser) {
                strawberryProfileCache.get().put(result.info.username, result.info)
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getUserProfile failed", e)
            emit(VideoLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    private fun parseUserProfile(
        doc: org.jsoup.nodes.Document,
        baseUrl: String,
        requestedUsername: String,
    ): StrawberryUserProfile? {
        val currentId = StrawberryListingParser.parseCurrentUsername(doc)
            ?: strawberryProfileCache.get().getCurrentUsername()
        val profile = StrawberryPageParser.parseProfile(doc, baseUrl, requestedUsername, currentId)
            ?: return null
        if (currentId != null) strawberryProfileCache.get().setCurrentUsername(currentId)
        return profile
    }

    fun getListing(
        path: String,
        page: Int = 1,
        filters: StrawberryListingFilters = StrawberryListingFilters(),
        extraQuery: Map<String, String> = emptyMap(),
    ) = flow {
        emit(PageLoadingState.Loading)
        try {
            val result = retryWithBackoff {
                val query = buildMap {
                    putAll(extraQuery)
                    putAll(filters.toQuery())
                    if (page > 1) put("page", page.toString())
                }
                val response = strawberryNetwork.get().service.getPage(path, query)
                val html = response.toHtmlOrThrow()
                if (StrawberryListingParser.isLoginRequiredPage(html)) {
                    throw StrawberryHttpException(401, "Sign in to view this page.")
                }
                val doc = Jsoup.parse(html, strawberryNetwork.get().baseUrl)
                val listing = StrawberryPageParser.parseListing(doc, strawberryNetwork.get().baseUrl, page)
                if (listing.cards.isEmpty() && page > 1) PageLoadingState.NoMoreData
                else PageLoadingState.Success(listing)
            }
            emit(result)
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getListing($path) failed", e)
            emit(PageLoadingState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getCategories() = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff {
                val html = strawberryNetwork.get().service.getRootPage().toHtmlOrThrow()
                StrawberryPageParser.parseCategories(Jsoup.parse(html, strawberryNetwork.get().baseUrl))
            }
            emit(WebsiteState.Success(result))
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getCategories failed", e)
            emit(WebsiteState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getInfoPage(path: String, query: Map<String, String> = emptyMap()) = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff {
                val html = strawberryNetwork.get().service.getPage(path, query).toHtmlOrThrow()
                if (StrawberryListingParser.isLoginRequiredPage(html)) {
                    throw StrawberryHttpException(401, "Sign in to view this page.")
                }
                StrawberryPageParser.parseInfoPage(
                    Jsoup.parse(html, strawberryNetwork.get().baseUrl),
                    strawberryNetwork.get().baseUrl,
                )
            }
            emit(WebsiteState.Success(result))
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getInfoPage($path) failed", e)
            emit(WebsiteState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getFormPage(path: String, formSelector: String = "form") = flow {
        emit(WebsiteState.Loading)
        try {
            val result = retryWithBackoff {
                val html = strawberryNetwork.get().service.getPage(path).toHtmlOrThrow()
                if (StrawberryListingParser.isLoginRequiredPage(html)) {
                    throw StrawberryHttpException(401, "Sign in to view this page.")
                }
                val url = strawberryNetwork.get().baseUrl.trimEnd('/') + "/" + path.trimStart('/')
                StrawberryPageParser.parseFormPage(Jsoup.parse(html, url), url, formSelector)
            }
            emit(WebsiteState.Success(result))
        } catch (e: Exception) {
            // 取消不是网络错误，直接抛出，不上报 / 不重试
            if (e is CancellationException) throw e
            Log.e(TAG, "getFormPage($path) failed", e)
            emit(WebsiteState.Error(e))
        }
    }.flowOn(Dispatchers.IO)

    private fun submitResult(response: Response<ResponseBody>): StrawberrySubmitResult {
        val code = response.code()

        val html = response.body()?.string().orEmpty()
        if (code !in 200..399) {
            return StrawberrySubmitResult(false, "HTTP $code")
        }
        val message = runCatching {
            StrawberryPageParser.parseFlashMessage(Jsoup.parse(html, strawberryNetwork.get().baseUrl))
        }.getOrNull()
        return StrawberrySubmitResult(true, message)
    }

    suspend fun submitForm(url: String, fields: Map<String, String>): StrawberrySubmitResult =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching { submitResult(strawberryNetwork.get().service.postForm(url, fields)) }
                .getOrElse { StrawberrySubmitResult(false, it.message) }
        }

    suspend fun changePassword(old: String, new: String, confirm: String): StrawberrySubmitResult =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                val path = StrawberryConstants.Paths.PASSWORD
                val html = strawberryNetwork.get().service.getPage(path).toHtmlOrThrow()
                val url = strawberryNetwork.get().baseUrl.trimEnd('/') + "/" + path
                val form = StrawberryPageParser.parseFormPage(Jsoup.parse(html, url), url).form
                val fields = linkedMapOf(
                    "old" to old,
                    "new" to new,
                    "new2" to confirm,
                    (form?.submitName ?: "submit") to (form?.submitValue ?: "Change"),
                )
                form?.fields
                    ?.filter { it.type == "hidden" }
                    ?.forEach { fields[it.name] = it.value }
                submitResult(strawberryNetwork.get().service.postForm(form?.actionUrl ?: url, fields))
            }.getOrElse { StrawberrySubmitResult(false, it.message) }
        }

    suspend fun submitCreatorVerification(
        bytes: ByteArray,
        fileName: String,
        mimeType: String?,
    ): StrawberrySubmitResult = kotlinx.coroutines.withContext(Dispatchers.IO) {
        runCatching {
            val path = StrawberryConstants.Paths.CREATOR_STATUS
            val html = strawberryNetwork.get().service.getPage(path).toHtmlOrThrow()
            val url = strawberryNetwork.get().baseUrl.trimEnd('/') + "/" + path
            val form = StrawberryPageParser.parseFormPage(Jsoup.parse(html, url), url).form
            val fileBody = bytes.toRequestBody((mimeType ?: "application/octet-stream").toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", fileName, fileBody)
            val submit = (form?.submitValue ?: "Verification")
                .toRequestBody("text/plain".toMediaTypeOrNull())
            submitResult(strawberryNetwork.get().service.postFile(form?.actionUrl ?: url, part, submit))
        }.getOrElse { StrawberrySubmitResult(false, it.message) }
    }

    suspend fun postComment(detail: StrawberryVideoDetail, text: String): StrawberrySubmitResult {
        val form = detail.commentForm
            ?: return StrawberrySubmitResult(false, "Comment form not available")
        return submitForm(
            form.actionUrl,
            mapOf(
                form.textField to text,
                "answer" to form.answerToken,
                form.submitField to form.submitValue,
            ),
        )
    }

    suspend fun performFileAction(actionUrl: String): StrawberrySubmitResult =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                val r = strawberryNetwork.get().service.getPage(actionUrl)
                val code = r.code()
                r.body()?.close()
                StrawberrySubmitResult(code in 200..399, if (code in 200..399) null else "HTTP $code")
            }.getOrElse { StrawberrySubmitResult(false, it.message) }
        }

    suspend fun setLanguage(lang: String): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
        runCatching {
            val r = strawberryNetwork.get().service.setLanguage(lang)
            val ok = r.code() in 200..399
            r.body()?.close()
            ok
        }.getOrDefault(false)
    }

    companion object {
    private const val TAG = "StrawberryNetworkRepo"
    private const val MAX_RETRY_COUNT = 3
    private const val RETRY_DELAY_MS = 2_000L
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryNetworkRepo = SiteObjectsEntryPoint.get(applicationContext).strawberryNetworkRepo()
    }
}
