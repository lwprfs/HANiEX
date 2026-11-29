package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import kotlinx.serialization.Serializable

@Serializable
object StrawberryGateRoute : NavKey

@Serializable
object StrawberryHomeRoute : NavKey

@Serializable
data class StrawberrySearchRoute(
    val query: String? = null,
    val field: String? = null,
    val length: String? = null,
    val date: String? = null,
    val sort: String? = null,
    val tag: String? = null,
) : NavKey

@Serializable
data class StrawberryVideoRoute(
    val videoId: String,
    val preferredQuality: String? = null,
) : NavKey

@Serializable
data class StrawberryUserRoute(
    val username: String,
) : NavKey

@Serializable
data class StrawberryTagRoute(
    val tagName: String,
) : NavKey

@Serializable
object StrawberryTagsIndexRoute : NavKey

@Serializable
object StrawberryPicturesRoute : NavKey

@Serializable
object StrawberryHistoryRoute : NavKey

@Serializable
object StrawberryAnnouncementsRoute : NavKey

@Serializable
object StrawberryChatRoute : NavKey

@Serializable
object StrawberrySettingsRoute : NavKey

@Serializable
object StrawberryAccountSettingsRoute : NavKey

@Serializable
object StrawberryCookieRoute : NavKey

@Serializable
object StrawberryLoginRoute : NavKey

@Serializable
object StrawberryRegisterRoute : NavKey

@Serializable
object StrawberryGithubDownloaderRoute : NavKey

@Serializable
data class StrawberryListingRoute(
    val kind: String,
    val title: String? = null,
    val id: String? = null,
) : NavKey

@Serializable
object StrawberryCategoriesRoute : NavKey

@Serializable
data class StrawberryPageRoute(
    val path: String,
    val title: String? = null,
) : NavKey

@Serializable
object StrawberrySiteSettingsRoute : NavKey

@Serializable
object StrawberryPasswordRoute : NavKey

@Serializable
object StrawberryCreatorStatusRoute : NavKey

object StrawberryListingKind {
    const val NEW = "new"
    const val POPULAR = "popular"
    const val TOP = "top"
    const val SHARE = "share"
    const val TAPE = "tape"
    const val CATEGORY = "category"
    const val USER_FILES = "user_files"
    const val USER_LIKES = "user_likes"
    const val USER_BOOKMARKS = "user_bookmarks"

    fun spec(kind: String, id: String?): Pair<String, Map<String, String>>? {
        val paths = com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants.Paths
        return when (kind) {
            NEW -> paths.NEW to emptyMap()
            POPULAR -> paths.POPULAR to emptyMap()
            TOP -> paths.TOP to emptyMap()
            SHARE -> paths.SHARE to emptyMap()
            TAPE -> paths.TAPE to emptyMap()
            CATEGORY -> id?.let { paths.category(it) to emptyMap() }
            USER_FILES -> id?.let { paths.userFiles() to mapOf("id" to it) }
            USER_LIKES -> id?.let { paths.userLikes() to mapOf("id" to it) }
            USER_BOOKMARKS -> id?.let { paths.userBookmarks() to mapOf("id" to it) }
            else -> null
        }
    }
}

object StrawberryLinkResolver {

    private val fileRegex = Regex("""^file(\d+)$""")
    private val idRegex = Regex("""^id(\d+)$""")
    private val folderRegex = Regex("""^folder(\d+)$""")

    fun resolve(rawUrl: String, title: String? = null): NavKey? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val noScheme = if (trimmed.contains("://")) trimmed.substringAfter("://").substringAfter('/', "") else trimmed
        val full = noScheme.trimStart('/')
        val pathOnly = full.substringBefore('?').substringBefore('#')
        val query = full.substringAfter('?', "").substringBefore('#')
        fun param(name: String): String? = query.split('&')
            .firstOrNull { it.substringBefore('=') == name }
            ?.substringAfter('=', "")?.takeIf { it.isNotBlank() }

        val paths = com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants.Paths
        fileRegex.matchEntire(pathOnly)?.let { return StrawberryVideoRoute(it.groupValues[1]) }
        idRegex.matchEntire(pathOnly)?.let { return StrawberryUserRoute(it.groupValues[1]) }
        folderRegex.matchEntire(pathOnly)?.let {
            return StrawberryListingRoute(StrawberryListingKind.CATEGORY, title, it.groupValues[1])
        }
        return when (pathOnly) {
            "exit.php" -> null
            paths.NEW -> StrawberryListingRoute(StrawberryListingKind.NEW, title)
            paths.POPULAR -> StrawberryListingRoute(StrawberryListingKind.POPULAR, title)
            paths.TOP -> StrawberryListingRoute(StrawberryListingKind.TOP, title)
            paths.SHARE -> StrawberryListingRoute(StrawberryListingKind.SHARE, title)
            paths.TAPE -> StrawberryListingRoute(StrawberryListingKind.TAPE, title)
            paths.SEARCH -> StrawberrySearchRoute()
            paths.SETTINGS -> StrawberrySiteSettingsRoute
            paths.PASSWORD -> StrawberryPasswordRoute
            paths.CREATOR_STATUS -> StrawberryCreatorStatusRoute
            paths.userFiles() -> param("id")?.let { StrawberryListingRoute(StrawberryListingKind.USER_FILES, title, it) }
            paths.userLikes() -> param("id")?.let { StrawberryListingRoute(StrawberryListingKind.USER_LIKES, title, it) }
            paths.userBookmarks() -> param("id")?.let { StrawberryListingRoute(StrawberryListingKind.USER_BOOKMARKS, title, it) }
            else -> StrawberryPageRoute(full, title)
        } ?: if (pathOnly == paths.userFiles() || pathOnly == paths.userLikes() || pathOnly == paths.userBookmarks())
            StrawberryPageRoute(full, title) else null
    }
}
