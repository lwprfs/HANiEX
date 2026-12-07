package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import dagger.Lazy

data class StrawberryCookieValidationResult(
    val valid: Boolean,
    val cookieCount: Int,
    val message: String,
)

@Singleton
class StrawberryCookieManager @Inject constructor(
    private val strawberryNetwork: Lazy<StrawberryNetwork>,
) {



    private val requiredCookieNames = setOf("id", "session_id")

    private val junkCookieNames = setOf(
        "path", "domain", "expires", "max-age",
        "secure", "httponly", "samesite",
    )

    private val _cookiesFlow = MutableStateFlow(readRaw())
    val cookiesFlow: StateFlow<String> = _cookiesFlow.asStateFlow()

    private fun readRaw(): String =
        Preferences.preferenceSp.getString(PREF_STRAWBERRY_COOKIES, "").orEmpty()

    val cookiesRaw: String
        get() = _cookiesFlow.value

    val hasCookies: Boolean
        get() {
            val raw = _cookiesFlow.value
            if (raw.isBlank()) return false
            val cookies = runCatching { parseToCookies(raw, strawberryNetwork.get().baseUrl) }
                .getOrDefault(emptyList())
            return requiredCookieNames.all { name ->
                cookies.any { it.name == name && it.value.isNotBlank() }
            }
        }

    val hasAdPass: Boolean
        get() = _cookiesFlow.value.contains("ad_pass=")

    fun hasSessionCookie(): Boolean {
        val now = System.currentTimeMillis()
        val cookies = runCatching { parseToCookies(readRaw(), strawberryNetwork.get().baseUrl) }
            .getOrDefault(emptyList())
        return requiredCookieNames.all { name ->
            cookies.any {
                it.name == name && it.value.isNotBlank() && it.expiresAt > now &&
                        !it.value.startsWith(CAPTCHA_SESSION_PREFIX)
            }
        }
    }

    fun saveCookies(raw: String) {
        Preferences.preferenceSp.edit(commit = true) {
            putString(PREF_STRAWBERRY_COOKIES, raw)
        }
        _cookiesFlow.value = raw
        strawberryNetwork.get().refreshCookieJar()
        val parsed = parseToCookies(raw, strawberryNetwork.get().baseUrl)
        Log.d(
            TAG,
            "saveCookies: ${raw.length} chars, parsed=${parsed.size} " +
                    "names=${parsed.map { "${it.name}@${it.path}" }} " +
                    "jarNames=${strawberryNetwork.get().snapshotCookies().length}",
        )
    }

    fun syncFromJar() {
        val snapshot = runCatching { strawberryNetwork.get().snapshotCookies() }.getOrNull() ?: return
        val count = runCatching { JSONArray(snapshot).length() }.getOrDefault(0)
        if (count == 0 || snapshot == _cookiesFlow.value) return
        val current = parseToCookies(_cookiesFlow.value, strawberryNetwork.get().baseUrl).size
        if (count < current && _cookiesFlow.value.isNotBlank()) return
        persistOnly(snapshot)
    }

    fun persistOnly(raw: String) {
        Preferences.preferenceSp.edit(commit = true) {
            putString(PREF_STRAWBERRY_COOKIES, raw)
        }
        _cookiesFlow.value = raw
        Log.d(TAG, "persistOnly: ${raw.length} chars")
    }

    fun replaceWithJarSnapshot() {
        val snapshot = strawberryNetwork.get().snapshotCookies()
        if (snapshot.isBlank()) {
            Log.w(TAG, "replaceWithJarSnapshot: jar is empty, skipping")
            return
        }
        persistOnly(snapshot)
        Log.d(
            TAG,
            "replaceWithJarSnapshot: wrote ${snapshot.length} chars " +
                    "names=${parseToCookies(snapshot, strawberryNetwork.get().baseUrl).map { it.name }}",
        )
    }

    fun clearCookies() {
        Preferences.preferenceSp.edit { remove(PREF_STRAWBERRY_COOKIES) }
        strawberryNetwork.get().clearCookies()
        _cookiesFlow.value = ""
        Log.d(TAG, "clearCookies")
    }

    fun detectFormat(raw: String): CookieFormat {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return CookieFormat.UNKNOWN
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) return CookieFormat.JSON
        if (trimmed.startsWith("#") || trimmed.lines().any { it.contains("\t") }) {
            return CookieFormat.NETSCAPE
        }
        if (trimmed.contains('=')) return CookieFormat.RAW_STRING
        return CookieFormat.UNKNOWN
    }

    fun validate(raw: String): StrawberryCookieValidationResult {
        if (raw.isBlank()) {
            return StrawberryCookieValidationResult(false, 0, "No cookies provided")
        }
        val cookies = parseToCookies(raw, strawberryNetwork.get().baseUrl)
        if (cookies.isEmpty()) {
            return StrawberryCookieValidationResult(
                false, 0, "Could not parse any cookies from the input"
            )
        }
        val names = cookies.map { it.name }.toSet()
        val hasSession = requiredCookieNames.all { it in names }
        if (!hasSession) {
            return StrawberryCookieValidationResult(
                false,
                cookies.size,
                "Missing login cookie (${requiredCookieNames.joinToString(" / ")}). Copy the cookies after signing in.",
            )
        }
        return StrawberryCookieValidationResult(true, cookies.size, "OK")
    }

    fun parseToCookies(raw: String, baseUrl: String): List<Cookie> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val host = baseUrl.toHttpUrlOrNull()?.host ?: return emptyList()
        return when (detectFormat(trimmed)) {
            CookieFormat.JSON -> parseJsonCookies(trimmed, host)
            CookieFormat.NETSCAPE -> parseNetscapeCookies(trimmed, host)
            CookieFormat.RAW_STRING -> parseRawCookieString(trimmed, host)
            CookieFormat.UNKNOWN -> emptyList()
        }
    }

    private fun parseJsonCookies(raw: String, host: String): List<Cookie> {
        val result = mutableListOf<Cookie>()
        try {
            val trimmed = raw.trim()
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("cookies") ?: JSONArray().put(obj)
            }
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val value = obj.optString("value")
                val domain = obj.optString("domain").takeIf { it.isNotBlank() } ?: host
                val path = obj.optString("path").takeIf { it.isNotBlank() } ?: "/"
                val secure = obj.optBoolean("secure", false)
                val httpOnly = obj.optBoolean("httpOnly", false)

                val expiry = when {
                    obj.has("expiresAt") -> {
                        val v = obj.optLong("expiresAt", 0L)
                        if (v <= 0L) Long.MAX_VALUE else v
                    }
                    obj.has("expirationDate") -> {
                        val v = obj.optLong("expirationDate", 0L)
                        if (v <= 0L) Long.MAX_VALUE else v * 1000L
                    }
                    else -> Long.MAX_VALUE
                }

                runCatching {
                    Cookie.Builder()
                        .domain(domain.removePrefix("."))
                        .path(path)
                        .name(name)
                        .value(value)
                        .apply {
                            if (secure) secure()
                            if (httpOnly) httpOnly()
                            if (expiry != Long.MAX_VALUE) expiresAt(expiry)
                        }
                        .build()
                }.onSuccess { result.add(it) }
                    .onFailure {
                        Log.w(TAG, "parseJsonCookies skip $name: ${it.message}")
                    }
            }
        } catch (e: Exception) {
            Log.w(TAG, "parseJsonCookies failed: ${e.message}")
        }
        return result
    }

    private fun parseNetscapeCookies(raw: String, host: String): List<Cookie> {
        val result = mutableListOf<Cookie>()
        raw.lines().forEach { line ->
            if (line.isBlank() || line.startsWith("# ")) return@forEach
            if (line.startsWith("#HttpOnly_")) {
                processNetscapeLine(line.removePrefix("#HttpOnly_"), result, host)
            } else if (!line.startsWith("#")) {
                processNetscapeLine(line, result, host)
            }
        }
        return result
    }

    private fun processNetscapeLine(line: String, out: MutableList<Cookie>, host: String) {
        val parts = line.split("\t")
        if (parts.size < 7) return
        val domain = parts[0].trim().removePrefix(".").ifBlank { host }
        val path = parts[2].trim().ifBlank { "/" }
        val secure = parts[3].trim().equals("TRUE", ignoreCase = true)
        val expiresAtSec = parts[4].trim().toLongOrNull() ?: 0L
        val name = parts[5].trim()
        val value = parts[6].trim()
        if (name.isBlank()) return
        runCatching {
            Cookie.Builder()
                .domain(domain)
                .path(path)
                .name(name)
                .value(value)
                .apply {
                    if (secure) secure()
                    if (expiresAtSec > 0L) expiresAt(expiresAtSec * 1000L)
                }
                .build()
        }.onSuccess { out.add(it) }
            .onFailure { Log.w(TAG, "processNetscapeLine skip $name: ${it.message}") }
    }

    private fun parseRawCookieString(raw: String, host: String): List<Cookie> {
        val result = mutableListOf<Cookie>()
        raw.split(';').forEach { entry ->
            val trimmed = entry.trim()
            if (trimmed.isBlank()) return@forEach
            val name = trimmed.substringBefore('=').trim()
            val value = trimmed.substringAfter('=', "").trim()
            if (name.isBlank()) return@forEach
            if (name.lowercase() in junkCookieNames) return@forEach
            runCatching {
                Cookie.Builder()
                    .domain(host)
                    .path("/")
                    .name(name)
                    .value(value)
                    .build()
            }.onSuccess { result.add(it) }
                .onFailure { Log.w(TAG, "parseRawCookieString skip $name: ${it.message}") }
        }
        return result
    }

    companion object {
        private const val TAG = "StrawberryCookieManager"
        private const val PREF_STRAWBERRY_COOKIES = "strawberry_cookies_raw"
        private const val CAPTCHA_SESSION_PREFIX = "eyJjYXB0Y2hh"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryCookieManager = SiteObjectsEntryPoint.get(applicationContext).strawberryCookieManager()
    }
}

enum class CookieFormat {
    JSON,
    NETSCAPE,
    RAW_STRING,
    UNKNOWN,
}
