package com.yenaly.han1meviewer

import android.webkit.CookieManager
import androidx.core.content.edit
import androidx.core.text.parseAsHtml
import com.yenaly.han1meviewer.Preferences.Companion.isAlreadyLogin
import com.yenaly.han1meviewer.Preferences.Companion.loginCookie
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HCookieJar
import com.yenaly.han1meviewer.util.CookieString
import kotlinx.serialization.json.Json

@JvmField
val HJson = Json {
    ignoreUnknownKeys = true
}

val Throwable.pienization: CharSequence get() = "🥺\n$localizedMessage"

private const val HANIME_TITLE_HTML =
    """<span style="color: #FF0000;"><b>H</b></span><b>an1me</b>Viewer"""

val hanimeSpannedTitle = HANIME_TITLE_HTML.parseAsHtml()

fun getHanimeVideoLink(videoCode: String) = HANIME_BASE_URL + "watch?v=" + videoCode

fun getHanimeSearchLink(artist: String) = HANIME_BASE_URL + "search?query=" + artist

fun getHanimeShareText(title: String, videoCode: String): String = buildString {
    appendLine(title)
    appendLine(getHanimeVideoLink(videoCode))
    append("- From HANiEX -")
}

fun getHanimeSearchShareText(artist: String): String = buildString {
    appendLine(artist)
    appendLine(getHanimeSearchLink(artist))
    append("- From HANiEX -")
}

fun getHanimeVideoDownloadLink(videoCode: String) =
    HANIME_BASE_URL + "download?v=" + videoCode

val videoUrlRegex = Regex(
    """(?:(?:https?:)?//[^\s"'<>/]+|(?:hanime(?:1|one)|javchu)\.(?:com|me))?(?:/[^/?#\s"'<>]+)*/watch\?(?:[^#\s"'<>]*&)?v=(\d+)"""
)

fun String.toVideoCode() = videoUrlRegex.find(this)?.groupValues?.get(1)

fun logout() {
    isAlreadyLogin = false
    // 与上游一致：清 userId 与登录 cookie，保留 Cloudflare cookie
    loginCookie = CookieString(EMPTY_STRING)
    Preferences.preferenceSp.edit { remove(SAVED_USER_ID) }
    HCookieJar.cookieMap.clear()
    CookieManager.getInstance().removeAllCookies(null)
}

fun login(cookies: String) {
    isAlreadyLogin = true
    loginCookie = CookieString(cookies)
}

fun login(cookies: List<String>) {
    login(cookies.joinToString(";") {
        it.substringBefore(';')
    })
}
