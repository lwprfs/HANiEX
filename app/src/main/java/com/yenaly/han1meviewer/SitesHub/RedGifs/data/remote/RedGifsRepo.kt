package com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.net.Uri
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsConstants
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsSettings
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsCollection
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsFeedPage
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsGif
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsListPage
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsMe
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsNiche
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsUser
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.arr
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.asArr
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.asObj
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.long
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.obj
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.parseCollection
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.parseFeedPage
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.parseGif
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.parseNiche
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.parseUser
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.str
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.strList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import dagger.Lazy

class RedGifsHttpException(val code: Int, message: String) : Exception(message)

sealed interface RedGifsFeedSource {
    data object ForYou : RedGifsFeedSource
    data object Trending : RedGifsFeedSource
    data object Latest : RedGifsFeedSource
    data object Popular : RedGifsFeedSource
    data object Liked : RedGifsFeedSource
    data object Mine : RedGifsFeedSource
    data class Niche(val id: String) : RedGifsFeedSource
    data class Creator(val name: String) : RedGifsFeedSource
    data class Pins(val name: String) : RedGifsFeedSource
    data class Search(val query: String) : RedGifsFeedSource

    val kind: String
        get() = when (this) {
            ForYou -> "foryou"
            Trending -> "trending"
            Latest -> "latest"
            Popular -> "popular"
            Liked -> "liked"
            Mine -> "mine"
            is Niche -> "niche"
            is Creator -> "creator"
            is Pins -> "pins"
            is Search -> "search"
        }

    val arg: String
        get() = when (this) {
            is Niche -> id
            is Creator -> name
            is Pins -> name
            is Search -> query
            else -> ""
        }

    val supportsImages: Boolean
        get() = when (this) {
            ForYou, Popular, is Pins -> false
            else -> true
        }

    val requiresLogin: Boolean
        get() = this == ForYou || this == Liked || this == Mine || this == Popular

    companion object {
        fun from(kind: String, arg: String): RedGifsFeedSource = when (kind) {
            "foryou" -> ForYou
            "latest" -> Latest
            "popular" -> Popular
            "liked" -> Liked
            "mine" -> Mine
            "niche" -> Niche(arg)
            "creator" -> Creator(arg)
            "pins" -> Pins(arg)
            "search" -> Search(arg)
            else -> Trending
        }
    }
}

data class RedGifsFeedOptions(
    val order: String? = null,
    val images: Boolean = false,
    val forYouSource: String = "all",
    val tags: List<String> = emptyList(),
)

@Singleton
class RedGifsRepo @Inject constructor(
    private val redGifsAuth: Lazy<RedGifsAuth>,
    private val redGifsNetwork: Lazy<RedGifsNetwork>,
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMedia = "application/json".toMediaType()

    private val gifCache = ConcurrentHashMap<String, RedGifsGif>()
    private val userCache = ConcurrentHashMap<String, RedGifsUser>()

    @Volatile
    private var likedIds: MutableSet<String>? = null

    @Volatile
    private var followNames: MutableSet<String>? = null

    fun clearCaches() {
        likedIds = null
        followNames = null
        subscribedNiches = null
        imageProbe.clear()
    }

    fun cachedGif(id: String): RedGifsGif? = gifCache[id]

    fun cachedUser(name: String): RedGifsUser? = userCache[name.lowercase()]

    private fun remember(page: RedGifsFeedPage) {
        if (gifCache.size > 4000) gifCache.clear()
        if (userCache.size > 2000) userCache.clear()
        page.gifs.forEach { gifCache[it.id] = it }
        page.users.forEach { (k, v) -> userCache[k] = v }
    }

    private fun enc(s: String): String = Uri.encode(s)

    private suspend fun getJson(path: String, query: List<Pair<String, String>> = emptyList()): JsonElement =
        withContext(Dispatchers.IO) {
            val url = (RedGifsConstants.API_BASE + path).toHttpUrl().newBuilder().apply {
                query.forEach { (k, v) -> addQueryParameter(k, v) }
            }.build()
            redGifsNetwork.get().client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                val text = resp.body.string().orEmpty()
                if (!resp.isSuccessful) throw RedGifsHttpException(resp.code, errorText(resp.code, text))
                json.parseToJsonElement(text)
            }
        }

    private suspend fun send(method: String, path: String, body: String?) {
        withContext(Dispatchers.IO) {
            val reqBody = (body ?: if (method == "DELETE") null else "{}")?.toRequestBody(jsonMedia)
            val req = Request.Builder()
                .url(RedGifsConstants.API_BASE + path)
                .method(method, reqBody)
                .build()
            redGifsNetwork.get().client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw RedGifsHttpException(resp.code, errorText(resp.code, resp.body.string().orEmpty()))
                }
            }
        }
    }

    private fun errorText(code: Int, body: String): String {
        val msg = runCatching {
            val err = json.parseToJsonElement(body).asObj()?.obj("error")
            err?.str("description")?.takeIf { it.isNotBlank() } ?: err?.str("message")
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: body.take(120).replace('\n', ' ')
        return if (msg.isBlank()) "HTTP $code" else "HTTP $code: $msg"
    }

    private fun supportsImageType(source: RedGifsFeedSource): Boolean = when (source) {
        RedGifsFeedSource.Trending, RedGifsFeedSource.Latest, RedGifsFeedSource.Mine,
        RedGifsFeedSource.Liked, is RedGifsFeedSource.Creator, is RedGifsFeedSource.Search -> true
        else -> false
    }

    suspend fun feed(
        source: RedGifsFeedSource,
        page: Int,
        options: RedGifsFeedOptions = RedGifsFeedOptions(),
    ): Result<RedGifsFeedPage> = runCatching {
        if (!options.images || supportsImageType(source)) return@runCatching feedPage(source, page, options)

        var current = page
        val collected = ArrayList<RedGifsGif>()
        var last: RedGifsFeedPage? = null
        var tries = 0
        while (tries < 5) {
            val result = feedPage(source, current, options)
            last = result
            collected += result.gifs
            tries++
            if (!result.hasNext || collected.size >= 12) break
            current++
        }
        val l = last ?: throw RedGifsHttpException(0, "bad response")
        RedGifsFeedPage(collected.distinctBy { it.id }, l.users, l.page, l.pages)
    }

    private suspend fun feedPage(
        source: RedGifsFeedSource,
        page: Int,
        options: RedGifsFeedOptions,
    ): RedGifsFeedPage {
        val p = page.toString()
        val images = options.images
        val type = if (images) "i" else "g"
        val verified = if (RedGifsSettings.verifiedOnly) listOf("verified" to "y") else emptyList()
        val (path, query) = when (source) {
            RedGifsFeedSource.ForYou ->
                "/v2/feeds/for-you" to listOf("page" to p, "count" to "50", "source" to options.forYouSource)
            RedGifsFeedSource.Trending ->
                "/v2/gifs/search" to listOf(
                    "type" to type, "order" to (options.order ?: "trending"), "count" to "30", "page" to p,
                ) + verified
            RedGifsFeedSource.Latest ->
                "/v2/gifs/search" to listOf("type" to type, "order" to "new", "count" to "30", "page" to p) + verified
            RedGifsFeedSource.Popular ->
                "/v2/feeds/trending/popular" to listOf("page" to p, "count" to "50")
            RedGifsFeedSource.Liked ->
                "/v2/feeds/liked" to listOf("page" to p, "count" to "30", "type" to type)
            RedGifsFeedSource.Mine ->
                "/v2/me/content" to listOf("order" to "new", "count" to "50", "type" to type, "page" to p)
            is RedGifsFeedSource.Niche ->
                "/v2/niches/${enc(source.id)}/gifs" to listOf(
                    "count" to "30", "page" to p, "order" to (options.order ?: "hot"),
                )
            is RedGifsFeedSource.Creator ->
                "/v2/users/${enc(source.name)}/search" to listOf(
                    "order" to (options.order ?: "new"), "count" to "40", "type" to type, "page" to p,
                ) + (if (options.tags.isEmpty()) emptyList() else listOf("tags" to options.tags.joinToString(",")))
            is RedGifsFeedSource.Pins ->
                "/v2/pins/${enc(source.name)}" to emptyList()
            is RedGifsFeedSource.Search ->
                "/v2/gifs/search" to listOf(
                    "search_text" to source.query, "type" to type, "order" to (options.order ?: "trending"),
                    "count" to "30", "page" to p,
                )
        }
        val root = getJson(path, query).asObj() ?: throw RedGifsHttpException(0, "bad response")
        return parseFeedPage(root, includeImages = images).also(::remember)
    }

    private val imageProbe = ConcurrentHashMap<String, Boolean>()

    suspend fun hasImages(source: RedGifsFeedSource): Boolean {
        if (!source.supportsImages) return false
        val key = source.kind + ":" + source.arg
        imageProbe[key]?.let { return it }
        val page = feed(source, 1, RedGifsFeedOptions(images = true)).getOrNull() ?: return false
        return page.gifs.isNotEmpty().also { imageProbe[key] = it }
    }

    suspend fun gif(id: String): Result<RedGifsGif> = runCatching {
        gifCache[id]?.let { return@runCatching it }
        val root = getJson("/v2/gifs/${enc(id)}").asObj()
        val gif = root?.obj("gif")?.let { parseGif(it, includeImages = null) } ?: throw RedGifsHttpException(404, "not found")
        root.obj("user")?.let(::parseUser)?.let { userCache[it.username.lowercase()] = it }
        gifCache[gif.id] = gif
        gif
    }

    suspend fun gallery(id: String): Result<List<RedGifsGif>> = runCatching {
        val root = getJson("/v2/gallery/${enc(id)}").asObj() ?: throw RedGifsHttpException(0, "bad response")
        root.arr("gifs")?.mapNotNull { it.asObj()?.let { g -> parseGif(g, includeImages = true) } }.orEmpty()
    }

    suspend fun user(name: String): Result<RedGifsUser> = runCatching {
        val o = getJson("/v1/users/${enc(name)}").asObj()
        val user = o?.let(::parseUser) ?: throw RedGifsHttpException(404, "not found")
        userCache[user.username.lowercase()] = user
        user
    }

    suspend fun creators(order: String, page: Int, query: String? = null): Result<RedGifsListPage<RedGifsUser>> =
        runCatching {
            val q = mutableListOf("order" to order, "page" to page.toString(), "count" to "30")
            if (query.isNullOrBlank()) {
                if (RedGifsSettings.verifiedOnly) q += "verified" to "y"
            } else {
                q += "search_text" to query
            }
            val root = getJson("/v2/creators/search/previews", q).asObj() ?: throw RedGifsHttpException(0, "bad response")
            val users = root.arr("users")?.mapNotNull { it.asObj()?.let(::parseUser) }.orEmpty()
            users.forEach { userCache[it.username.lowercase()] = it }
            RedGifsListPage(users, root.long("page").toInt().coerceAtLeast(1), root.long("pages").toInt().coerceAtLeast(1))
        }

    suspend fun niches(order: String, page: Int, category: String?, query: String? = null): Result<RedGifsListPage<RedGifsNiche>> =
        runCatching {
            val q = mutableListOf("order" to order, "page" to page.toString(), "count" to "30")
            if (!category.isNullOrBlank()) q += "category" to category
            if (!query.isNullOrBlank()) q += "search_text" to query
            val root = getJson("/v2/niches/search/previews", q).asObj() ?: throw RedGifsHttpException(0, "bad response")
            val niches = root.arr("previews")?.mapNotNull { it.asObj()?.obj("niche")?.let(::parseNiche) }.orEmpty()
            niches.forEach { nicheCache[it.id] = it }
            RedGifsListPage(niches, root.long("page").toInt().coerceAtLeast(1), root.long("pages").toInt().coerceAtLeast(1))
        }

    private val nicheCache = ConcurrentHashMap<String, RedGifsNiche>()

    @Volatile
    private var subscribedNiches: MutableSet<String>? = null

    fun cachedNiche(id: String): RedGifsNiche? = nicheCache[id]

    suspend fun niche(id: String): Result<RedGifsNiche> = runCatching {
        nicheCache[id]?.let { return@runCatching it }
        val direct = runCatching {
            val o = getJson("/v2/niches/${enc(id)}").asObj()
            (o?.obj("niche") ?: o)?.let(::parseNiche)
        }.getOrNull()
        val found = direct ?: runCatching {
            val root = getJson("/v2/niches/search/previews", listOf("order" to "subscribers", "search_text" to id, "count" to "30")).asObj()
            root?.arr("previews")?.mapNotNull { it.asObj()?.obj("niche")?.let(::parseNiche) }
                ?.firstOrNull { it.id.equals(id, true) }
        }.getOrNull() ?: throw RedGifsHttpException(404, "not found")
        nicheCache[found.id] = found
        found
    }

    suspend fun nicheTopCreators(id: String): Result<List<RedGifsUser>> = runCatching {
        val users = getJson("/v2/niches/${enc(id)}/top-creators").asObj()?.arr("creators")
            ?.mapNotNull { it.asObj()?.let(::parseUser) }.orEmpty()
        users.forEach { userCache[it.username.lowercase()] = it }
        users
    }

    suspend fun relatedNiches(id: String): Result<List<RedGifsNiche>> = runCatching {
        val list = getJson("/v2/niches/${enc(id)}/related").asObj()?.arr("niches")
            ?.mapNotNull { it.asObj()?.let(::parseNiche) }.orEmpty()
        list.forEach { nicheCache[it.id] = it }
        list
    }

    suspend fun subscribedNicheIds(): Set<String> {
        subscribedNiches?.let { return it }
        if (!redGifsAuth.get().isLoggedIn) return emptySet()
        val set = followedNiches().getOrNull()?.map { it.id }.orEmpty().toMutableSet()
        subscribedNiches = set
        return set
    }

    suspend fun setNicheSubscribed(id: String, subscribe: Boolean): Result<Unit> = runCatching {
        send(if (subscribe) "POST" else "DELETE", "/v2/niches/${enc(id)}/subscription", if (subscribe) "{}" else null)
        subscribedNiches?.let { if (subscribe) it.add(id) else it.remove(id) }
    }

    suspend fun nicheCategories(): Result<List<String>> = runCatching {
        getJson("/v2/niches/categories").asObj()?.strList("categories").orEmpty()
    }

    suspend fun followedNiches(): Result<List<RedGifsNiche>> = runCatching {
        getJson("/v2/niches/following").asObj()?.arr("niches")?.mapNotNull { it.asObj()?.let(::parseNiche) }.orEmpty()
            .also { list -> list.forEach { nicheCache[it.id] = it } }
    }

    suspend fun myFollowing(page: Int): Result<RedGifsListPage<RedGifsUser>> = userList("/v2/me/following", page)

    suspend fun myFollowers(page: Int): Result<RedGifsListPage<RedGifsUser>> = userList("/v2/me/followers", page)

    private suspend fun userList(path: String, page: Int): Result<RedGifsListPage<RedGifsUser>> = runCatching {
        val root = getJson(path, listOf("count" to "100", "page" to page.toString())).asObj()
            ?: throw RedGifsHttpException(0, "bad response")
        val users = root.arr("items")?.mapNotNull { it.asObj()?.let(::parseUser) }.orEmpty()
        users.forEach { userCache[it.username.lowercase()] = it }
        RedGifsListPage(users, root.long("page").toInt().coerceAtLeast(1), root.long("pages").toInt().coerceAtLeast(1))
    }

    suspend fun me(): Result<RedGifsMe> = runCatching {
        val o: JsonObject = getJson("/v1/me").asObj() ?: throw RedGifsHttpException(0, "bad response")
        val user = parseUser(o) ?: throw RedGifsHttpException(0, "bad response")
        redGifsAuth.get().cacheProfile(user.username, user.avatarUrl)
        RedGifsMe(
            user = user,
            email = o.str("email"),
            preferences = o.strList("preferences"),
            blockedTags = o.strList("blockedTags"),
        )
    }

    suspend fun updatePreferences(preferences: List<String>, blockedTags: List<String>): Result<Unit> = runCatching {
        fun jsonArr(values: List<String>) = values.joinToString(",", "[", "]") { "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" }
        val body = """{"operations":[{"op":"add","path":"/preferences","value":${jsonArr(preferences)}},""" +
                """{"op":"add","path":"/blocked_tags","value":${jsonArr(blockedTags)}}]}"""
        send("PATCH", "/v1/me", body)
    }

    suspend fun likedIds(): Set<String> {
        likedIds?.let { return it }
        if (!redGifsAuth.get().isLoggedIn) return emptySet()
        val set = runCatching {
            getJson("/v2/likes").asArr()?.mapNotNull { e ->
                when (e) {
                    is JsonPrimitive -> e.contentOrNull
                    is JsonObject -> e.str("id") ?: e.str("gifId") ?: e.str("gif_id")
                    else -> null
                }
            }.orEmpty().toMutableSet()
        }.getOrNull() ?: return emptySet()
        likedIds = set
        return set
    }

    suspend fun followingNames(): Set<String> {
        followNames?.let { return it }
        if (!redGifsAuth.get().isLoggedIn) return emptySet()
        val set = runCatching {
            getJson("/v1/me/follows").asArr()?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.lowercase() }
                .orEmpty().toMutableSet()
        }.getOrNull() ?: return emptySet()
        followNames = set
        return set
    }

    fun isFollowingCached(name: String): Boolean = followNames?.contains(name.lowercase()) == true

    suspend fun like(id: String): Result<Unit> = runCatching {
        send("PUT", "/v2/gifs/${enc(id)}/like", """{"context":null,"source":"explore-gifs","source_id":null,"position":0}""")
        likedIds?.add(id)
    }

    suspend fun unlike(id: String): Result<Unit> = runCatching {
        send("DELETE", "/v2/gifs/${enc(id)}/like", null)
        likedIds?.remove(id)
    }

    suspend fun setFollowing(name: String, follow: Boolean): Result<Unit> = runCatching {
        if (follow) {
            send("PUT", "/v1/me/follows/${enc(name)}", """{"source":"explore-gifs","source_id":null,"position":0}""")
            followNames?.add(name.lowercase())
        } else {
            send("DELETE", "/v1/me/follows/${enc(name)}", null)
            followNames?.remove(name.lowercase())
        }
    }

    suspend fun updateProfile(name: String, description: String, profileUrl: String): Result<Unit> = runCatching {
        val body = """{"operations":[""" +
                """{"op":"add","path":"/name","value":${JsonPrimitive(name)}},""" +
                """{"op":"add","path":"/description","value":${JsonPrimitive(description)}},""" +
                """{"op":"add","path":"/profile_url","value":${JsonPrimitive(profileUrl)}}]}"""
        send("PATCH", "/v1/me", body)
    }

    suspend fun collections(username: String, page: Int): Result<RedGifsListPage<RedGifsCollection>> = runCatching {
        val root = getJson(
            "/v2/users/${enc(username)}/collections",
            listOf("count" to "50", "page" to page.toString()),
        ).asObj() ?: throw RedGifsHttpException(0, "bad response")
        val items = root.arr("collections")?.mapNotNull { it.asObj()?.let(::parseCollection) }.orEmpty()
        RedGifsListPage(items, root.long("page").toInt().coerceAtLeast(1), root.long("pages").toInt().coerceAtLeast(1))
    }

    suspend fun createCollection(name: String, description: String, published: Boolean): Result<Unit> = runCatching {
        send(
            "POST", "/v2/me/collections",
            """{"published":$published,"description":${JsonPrimitive(description)},"folderName":${JsonPrimitive(name)}}""",
        )
    }

    suspend fun socials(name: String): Result<List<String>> = runCatching {
        getJson("/v2/socials/${enc(name)}").asObj()?.arr("links")?.mapNotNull { e ->
            e.asObj()?.str("social") ?: (e as? JsonPrimitive)?.contentOrNull
        }.orEmpty().filter { it.startsWith("http") }
    }

    suspend fun creatorTags(name: String, kind: String = "all"): Result<List<String>> = runCatching {
        val el = getJson("/v2/creators/${enc(name)}/tags").asObj()?.obj("tags")?.get(kind)
        when (el) {
            is JsonObject -> el.entries
                .map { (tag, count) -> tag to ((count as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L) }
                .sortedByDescending { it.second }
                .map { it.first }
            is kotlinx.serialization.json.JsonArray -> el.mapNotNull { e ->
                (e as? JsonPrimitive)?.contentOrNull ?: e.asObj()?.str("name")
            }
            else -> emptyList()
        }.distinct()
    }

    suspend fun tags(): Result<List<Pair<String, Long>>> = runCatching {
        getJson("/v1/tags").asObj()?.arr("tags")?.mapNotNull { e ->
            val o = e.asObj() ?: return@mapNotNull null
            val n = o.str("name") ?: return@mapNotNull null
            n to o.long("count")
        }.orEmpty()
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): RedGifsRepo = SiteObjectsEntryPoint.get(applicationContext).redGifsRepo()
    }
}
