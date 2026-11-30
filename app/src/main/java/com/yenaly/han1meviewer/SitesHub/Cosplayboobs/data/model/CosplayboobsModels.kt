package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model

data class CosplayboobsCard(
    val slug: String,
    val title: String,
    val coverUrl: String,

    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val isVideo: Boolean = false,
    val duration: String = "",
    val subtitle: String = "",
)

enum class CosplayboobsTermKind { CATEGORY, TAG, PAGE, SEARCH, MODEL, COSPLAY }

data class CosplayboobsTerm(
    val kind: CosplayboobsTermKind,
    val slug: String,
    val name: String,
    val thumbUrl: String = "",
    val count: Int = 0,
) {
    val path: String
        get() = when (kind) {
            CosplayboobsTermKind.CATEGORY -> "/category/$slug"
            CosplayboobsTermKind.TAG -> "/cosplay/$slug"
            CosplayboobsTermKind.PAGE -> "/$slug"
            CosplayboobsTermKind.SEARCH -> "/search?search=" + java.net.URLEncoder.encode(slug, "UTF-8")
            CosplayboobsTermKind.MODEL -> "/model/$slug"
            CosplayboobsTermKind.COSPLAY -> "/cosplay/$slug"
        }
}

data class CosplayboobsListPage(
    val cards: List<CosplayboobsCard>,
    val terms: List<CosplayboobsTerm>,
    val nextUrl: String?,
) {
    val hasNext: Boolean get() = !nextUrl.isNullOrBlank()
}

data class CosplayboobsVideoRef(
    val url: String,
    val isEmbed: Boolean,
    val label: String = "",
)

data class CosplayboobsAlbumMeta(
    val albumId: String,
    val ownerId: String,
    val download: Int,
    val downloadId: Int,
    val title: String,
    val total: Int,
    val initial: Int,
)

data class CosplayboobsDetail(
    val slug: String,
    val title: String,
    val pageUrl: String,
    val coverUrl: String,
    val photos: List<String>,
    val videos: List<CosplayboobsVideoRef>,
    val categories: List<CosplayboobsTerm>,
    val tags: List<CosplayboobsTerm>,
    val related: List<CosplayboobsCard>,
    val postedAt: String = "",
    val albumMeta: CosplayboobsAlbumMeta? = null,
) {
    val hasVideo: Boolean get() = videos.isNotEmpty()
    val hasPhotos: Boolean get() = photos.isNotEmpty()
}

data class CosplayboobsStream(
    val url: String,
    val label: String,
    val referer: String,
    val origin: String,
    val height: Int = 0,
)
