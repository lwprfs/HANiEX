package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model

data class StrawberryFieldsCard(
    val slug: String,
    val title: String,
    val coverUrl: String,
    val studio: String = "",
    val photoCount: Int = 0,
    val videoLength: String = "",
    val views: String = "",
)

enum class StrawberryFieldsTermKind { STUDIO, MODEL, TAG }

data class StrawberryFieldsTerm(
    val kind: StrawberryFieldsTermKind,
    val name: String,
    val path: String,
)

data class StrawberryFieldsModelInfo(
    val name: String,
    val avatarUrl: String,
    val attributes: List<Pair<String, String>>,
)

data class StrawberryFieldsListPage(
    val cards: List<StrawberryFieldsCard>,
    val nextUrl: String?,
    val model: StrawberryFieldsModelInfo? = null,
) {
    val hasNext: Boolean get() = !nextUrl.isNullOrBlank()
}

data class StrawberryFieldsMirror(
    val id: String,
    val label: String,
)

/** One selectable video host. [url] is the embed address, blank until the host page was requested. */
data class StrawberryFieldsVideoRef(
    val url: String,
    val mirrorId: String,
    val label: String = "",
)

data class StrawberryFieldsDetail(
    val slug: String,
    val title: String,
    val pageUrl: String,
    val coverUrl: String,
    val photos: List<String>,
    val thumbs: List<String>,
    val videos: List<StrawberryFieldsVideoRef>,
    val mirrors: List<StrawberryFieldsMirror>,
    val mirrorId: String,
    val formFields: Map<String, String>,
    val studio: StrawberryFieldsTerm?,
    val models: List<StrawberryFieldsTerm>,
    val tags: List<StrawberryFieldsTerm>,
    val related: List<StrawberryFieldsCard>,
    val duration: String = "",
) {
    val hasVideo: Boolean get() = videos.isNotEmpty()
    val hasPhotos: Boolean get() = photos.isNotEmpty()
}

data class StrawberryFieldsStream(
    val url: String,
    val label: String,
    val referer: String,
    val origin: String,
    val height: Int = 0,
)
