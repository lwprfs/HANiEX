package com.yenaly.han1meviewer.SitesHub.Strawberry.data.model

import com.yenaly.han1meviewer.logic.model.HanimeInfo

data class StrawberryHomePage(
    val videos: List<StrawberryVideoCard>,
    val totalVideos: Int?,
    val totalPictures: Int?,
    val totalMembers: Int?,
    val announcement: StrawberryAnnouncement?,
    val pageInfo: StrawberryPageInfo?,
    val currentUsername: String? = null,
    val categories: List<StrawberryCategory> = emptyList(),
    val hiddenLockedCount: Int = 0,
)

data class StrawberryVideoCard(
    val videoId: String,
    val title: String,
    val thumbUrl: String,
    val previewUrl: String?,
    val duration: String?,
    val uploaderName: String?,
    val viewsRaw: String?,
    val views: Long?,
    val isNew: Boolean = false,
) {
    fun toHanimeInfo(): HanimeInfo = HanimeInfo(
        title = title,
        coverUrl = thumbUrl,
        videoCode = videoId,
        duration = duration,
        views = viewsRaw,
        uploadTime = null,
        currentArtist = uploaderName,
        itemType = HanimeInfo.NORMAL,
    )
}

data class StrawberryPageInfo(
    val current: Int,
    val total: Int,
    val nextUrl: String?,
    val prevUrl: String?,
    val lastUrl: String? = null,
)

data class StrawberryAnnouncement(
    val title: String,
    val url: String,
)

data class StrawberryAnnouncementEntry(
    val title: String,
    val author: String?,
    val body: String,
    val isPinned: Boolean,
)

data class StrawberryChatMessage(
    val id: String,
    val author: String?,
    val authorUrl: String?,
    val timestampLabel: String?,
    val timestampRaw: String?,
    val body: String,
)

data class StrawberryChatPage(
    val messages: List<StrawberryChatMessage>,
    val csrfToken: String,
    val latestId: String?,
    val onLastPage: Boolean,
    val formError: String?,
)

data class StrawberryTag(
    val name: String,
    val url: String,
    val count: Int?,
)

data class StrawberryPictureCard(
    val pictureId: String,
    val title: String,
    val thumbUrl: String,
    val uploaderName: String?,
    val viewsRaw: String?,
    val views: Long?,
)

data class StreamResult(
    val quality: String,
    val url: String,
    val mediaType: String?,
    val isHls: Boolean,
)

data class StrawberryVideoDetail(
    val videoId: String,
    val title: String,
    val uploaderName: String?,
    val uploaderUrl: String?,
    val views: Long?,
    val viewsRaw: String?,
    val duration: String?,
    val fileSize: String?,
    val favoriteCount: Int?,
    val isFavorited: Boolean,
    val tags: List<StrawberryVideoTag>,
    val qualityLinks: List<StrawberryQualityLink>,
    val qualityLinksByQuality: Map<String, String>,
    val streamUrlByQuality: Map<String, String>,
    val currentQuality: String,
    val currentMediaType: String?,
    val recommendedVideos: List<StrawberryVideoCard>,

    val coverUrl: String = "",
    val downloadUrl: String? = null,
    val uploadedAt: String? = null,
    val downloadCount: Int? = null,
    val categoryName: String? = null,
    val categoryId: String? = null,
    val isVerifiedUploader: Boolean = false,
    val likeUrl: String? = null,
    val dislikeUrl: String? = null,
    val bookmarkUrl: String? = null,
    val sendTokensUrl: String? = null,
    val premiumNotice: String? = null,
    val comments: List<StrawberryComment> = emptyList(),
    val commentForm: StrawberryCommentForm? = null,
    val isLocked: Boolean = false,
)

data class StrawberryComment(
    val author: String?,
    val authorUrl: String?,
    val time: String?,
    val body: String,
)

data class StrawberryCommentForm(
    val actionUrl: String,
    val answerToken: String,
    val textField: String = "text",
    val submitField: String = "submit",
    val submitValue: String = "Add",
)

data class StrawberryVideoTag(
    val tagId: String,
    val name: String,
    val score: Int,
)

data class StrawberryQualityLink(
    val quality: String,
    val label: String,
    val url: String,
    val sizeLabel: String?,
    val isActive: Boolean,
)

data class StrawberrySearchResult(
    val query: String?,
    val field: String,
    val pageInfo: StrawberryPageInfo?,
    val cards: List<StrawberryVideoCard>,
    val headingText: String?,
)

data class StrawberryUserProfile(
    val username: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val followerCount: Int?,
    val followingCount: Int?,
    val videoCount: Int?,
    val pictureCount: Int?,
    val isFollowing: Boolean,
    val isCurrentUser: Boolean = false,
    val videos: List<StrawberryVideoCard>,
    val pictures: List<StrawberryPictureCard>,
    val pageInfo: StrawberryPageInfo?,
    val userId: String? = null,
    val lastOnline: String? = null,
    val likesCount: Int? = null,
    val bookmarksCount: Int? = null,
    val tokens: String? = null,
    val goldTokens: String? = null,
    val currency: String? = null,
    val actions: List<StrawberryLink> = emptyList(),
)

data class StrawberryLink(
    val label: String,
    val url: String,
    val path: String,
)

data class StrawberryCategory(
    val id: String,
    val name: String,
    val url: String,
    val countText: String?,
)

enum class StrawberryFilterKind { TYPE, GENDER, SORT, TIME }

data class StrawberryFilterOption(
    val kind: StrawberryFilterKind,
    val label: String,

    val value: String,
    val isActive: Boolean,
)

data class StrawberryListingPage(
    val title: String?,
    val cards: List<StrawberryVideoCard>,
    val pageInfo: StrawberryPageInfo?,
    val typeFilters: List<StrawberryFilterOption> = emptyList(),
    val genderFilters: List<StrawberryFilterOption> = emptyList(),
    val sortFilters: List<StrawberryFilterOption> = emptyList(),
    val timeShortcuts: List<StrawberryFilterOption> = emptyList(),
    val categories: List<StrawberryCategory> = emptyList(),
    val totalText: String? = null,
    val emptyMessage: String? = null,

    val hiddenLockedCount: Int = 0,
)

data class StrawberryListingFilters(
    val type: String? = null,
    val gender: String? = null,
    val sort: String? = null,
) {
    fun toQuery(): Map<String, String> = buildMap {
        type?.let { put("type", it) }
        gender?.let { put("gender", it) }
        sort?.let { put("sort", it) }
    }
}

data class StrawberryInfoPage(
    val title: String?,
    val paragraphs: List<String>,
    val links: List<StrawberryLink>,
    val isEmpty: Boolean,
)

data class StrawberryFormField(
    val name: String,
    val type: String,
    val value: String,
)

data class StrawberryForm(
    val method: String,
    val actionUrl: String,
    val isMultipart: Boolean,
    val fields: List<StrawberryFormField>,
    val submitName: String?,
    val submitValue: String?,
)

data class StrawberryFormPage(
    val title: String?,
    val form: StrawberryForm?,
    val notice: String?,
)

data class StrawberrySubmitResult(
    val ok: Boolean,
    val message: String?,
)
