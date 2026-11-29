package com.yenaly.han1meviewer.SitesHub.Strawberry.common

import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryService

object StrawberryConstants {

    private val HOST_B64 = arrayOf("ZXJvc2V4eWd3cGY3enVmcGh3cW1nNTM2aDJwc2FoYmZtMnpscHlmdXhnMzZtbTN5dHphaml3aWQub25pb24=")
    private val URL_B64 = arrayOf("aHR0cDovL2Vyb3NleHlnd3BmN3p1ZnBod3FtZzUzNmgycHNhaGJmbTJ6bHB5ZnV4ZzM2bW0zeXR6YWppd2lkLm9uaW9uLw==")

    val STRAWBERRY_HOSTNAME: Array<String> by lazy {
        HOST_B64.map(StrawberryEndpointCodec::decodeHost).toTypedArray()
    }

    val STRAWBERRY_URL: Array<String> by lazy {
        URL_B64.map(StrawberryEndpointCodec::decodeUrl).toTypedArray()
    }

    const val DEFAULT_PAGE_SIZE = 20

    object Paths {
        const val NEW = "obmen/new.php"
        const val POPULAR = "obmen/popular.php"
        const val TOP = "obmen/top.php"
        const val SHARE = "obmen/share.php"
        const val SEARCH = "obmen/search.php"
        const val SEARCH_RESULT = "obmen/search_viev.php"
        val TAPE: String get() = StrawberryService.TAPE_PATH
        const val SETTINGS = "user/settings.php"
        const val PASSWORD = "user/res_pass.php"
        const val CREATOR_STATUS = "user/up_status.php"
        const val NOTIFICATIONS = "notific.php"
        const val MAIL = "user/mail.php"
        const val SUPPORT_DIALOG = "user/mail.php?mod=mail&id=1"
        const val ONLINE_USERS = "online_users.php"
        const val ABOUT = "about.php"
        const val RULES = "rules.php"
        const val EARN = "earn.php"
        const val REFERRAL = "user/referal.php"
        const val NEWS = "news/"
        const val COMPETITIONS = "competitions/"
        const val PREMIUM = "prem/"
        const val ADS = "ads/"
        const val UPLOAD = "obmen/upload.php"
        const val BALANCE_IN = "money/input.php"
        const val BALANCE_OUT = "money/outpud.php"
        const val EDIT_LOGIN = "user/edit_login.php"
        const val DELETE_ACCOUNT = "user/user_dell.php"
        const val PGP = "pgp.txt"
        const val MIRRORS = "mirrors.txt"

        fun category(id: String) = "folder$id"
        fun userFiles() = "user/files.php"
        fun userLikes() = "user/likes.php"
        fun userBookmarks() = "user/bookmarks.php"
        fun userFollowers() = "user/subscribers.php"
        fun userFollowing() = "user/following.php"
    }

    const val SEARCH_FIELD_TITLE = "title"
    const val SEARCH_FIELD_UPLOADER = "uploader"
    const val SEARCH_FIELD_TAG = "tag"

    const val LENGTH_ANY = "any"
    const val LENGTH_XSHORT = "xshort"
    const val LENGTH_SHORT = "short"
    const val LENGTH_MEDIUM = "medium"
    const val LENGTH_LONG = "long"
    const val LENGTH_XLONG = "xlong"

    const val DATE_ANY = "any"
    const val DATE_DAY = "day"
    const val DATE_WEEK = "week"
    const val DATE_MONTH = "month"
    const val DATE_YEAR = "year"

    const val SORT_NEWEST = "newest"
    const val SORT_OLDEST = "oldest"
    const val SORT_MOST_VIEWED = "most_viewed"
    const val SORT_LEAST_VIEWED = "least_viewed"
    const val SORT_LONGEST = "longest"
    const val SORT_SHORTEST = "shortest"

    fun getPrimaryUrl(): String = com.yenaly.han1meviewer.Preferences.strawberryBaseUrl

    fun getPrimaryHost(): String =
        runCatching {
            com.yenaly.han1meviewer.Preferences.strawberryBaseUrl
                .substringAfter("://")
                .substringBefore("/")
                .substringBefore(":")
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: StrawberrySitePreferences.currentHostname()
}
