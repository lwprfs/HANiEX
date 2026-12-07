package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import dagger.Lazy

enum class StrawberryProbeFailure {
    NoCookies,
    RateLimited,
    ServerError,
    SiteDown,
    NotFound,
    SessionExpired,
    Network,
    Unknown,
}

data class StrawberryProbeResult(
    val ok: Boolean,
    val failure: StrawberryProbeFailure? = null,
    val userMessage: String? = null,
    val httpCode: Int? = null,
    val suggestSwitchSite: Boolean = false,
    val suggestWait: Boolean = false,
    val suggestRelogin: Boolean = false,
)

@Singleton
class StrawberryAuthProbe @Inject constructor(
    private val strawberryCookieManager: Lazy<StrawberryCookieManager>,
    private val strawberryNetwork: Lazy<StrawberryNetwork>,
) {


    private val rateLimitPattern = Regex(
        "too many requests|too much request|rate.?limit|request limit exceeded|" +
            "temporarily blocked|slow down|try again later|requests are being limited",
        RegexOption.IGNORE_CASE,
    )

    suspend fun probe(context: Context): StrawberryProbeResult = withContext(Dispatchers.IO) {
        if (!strawberryCookieManager.get().hasCookies || !strawberryCookieManager.get().hasSessionCookie()) {
            return@withContext StrawberryProbeResult(
                ok = false,
                failure = StrawberryProbeFailure.NoCookies,
                userMessage = "Your Strawberry login cookies are missing or incomplete. Sign in again.",
                suggestRelogin = true,
            )
        }
        try {
            val url = strawberryNetwork.get().baseUrl.trimEnd('/') + "/"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "text/html")
                .build()
            strawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                val code = resp.code
                val body = resp.body.string().orEmpty()
                val finalUrl = resp.request.url.toString()
                val lowerBody = body.lowercase()
                Log.d(TAG, "probe /: code=$code finalUrl=$finalUrl htmlLen=${body.length}")

                val rateLimited = code == 429 || rateLimitPattern.containsMatchIn(lowerBody)
                if (rateLimited) {
                    return@withContext StrawberryProbeResult(
                        ok = false,
                        failure = StrawberryProbeFailure.RateLimited,
                        userMessage = "Strawberry is limiting requests (HTTP $code). Your session has not been cleared. Wait before retrying.",
                        httpCode = code,
                        suggestWait = true,
                    )
                }

                val doc = Jsoup.parse(body, finalUrl)
                val hasLoginForm = doc.select("form").any { form ->
                    form.selectFirst("input[type=password]") != null
                }
                val redirectedToLogin = resp.request.url.encodedPath
                    .contains("login", ignoreCase = true)
                val hasAuthMarker =
                    body.contains("/exit.php", ignoreCase = true) ||
                        body.contains("nav-username", ignoreCase = true) ||
                        body.contains("action=\"/logout\"", ignoreCase = true)

                when {
                    code == 401 || redirectedToLogin || hasLoginForm -> {
                        strawberryCookieManager.get().clearCookies()
                        StrawberryProbeResult(
                            ok = false,
                            failure = StrawberryProbeFailure.SessionExpired,
                            userMessage = "Your Strawberry session has expired or was rejected. Sign in again; your saved username and password will be filled in.",
                            httpCode = code,
                            suggestRelogin = true,
                        )
                    }

                    code == 403 -> StrawberryProbeResult(
                        ok = false,
                        failure = StrawberryProbeFailure.ServerError,
                        userMessage = "Strawberry refused this request (HTTP 403), but it did not return a login form. Wait or switch mirrors; your saved session was kept.",
                        httpCode = code,
                        suggestSwitchSite = true,
                        suggestWait = true,
                    )

                    code in 500..599 -> StrawberryProbeResult(
                        ok = false,
                        failure = StrawberryProbeFailure.ServerError,
                        userMessage = "Strawberry returned a server error (HTTP $code). Wait a bit or switch mirrors; your session was kept.",
                        httpCode = code,
                        suggestSwitchSite = true,
                        suggestWait = true,
                    )

                    code == 404 -> StrawberryProbeResult(
                        ok = false,
                        failure = StrawberryProbeFailure.SiteDown,
                        userMessage = "This Strawberry mirror returned 404. Switch mirrors.",
                        httpCode = code,
                        suggestSwitchSite = true,
                    )

                    !resp.isSuccessful -> StrawberryProbeResult(
                        ok = false,
                        failure = StrawberryProbeFailure.Unknown,
                        userMessage = "Unexpected response (HTTP $code). Try again.",
                        httpCode = code,
                        suggestSwitchSite = true,
                    )

                    !hasAuthMarker -> {

                        strawberryCookieManager.get().clearCookies()
                        StrawberryProbeResult(
                            ok = false,
                            failure = StrawberryProbeFailure.SessionExpired,
                            userMessage = "Strawberry no longer recognizes your session. Sign in again; your saved username and password will be filled in.",
                            httpCode = code,
                            suggestRelogin = true,
                        )
                    }

                    else -> StrawberryProbeResult(ok = true)
                }
            }
        } catch (e: SocketTimeoutException) {
            Log.e(TAG, "probe timeout", e)
            StrawberryProbeResult(
                ok = false,
                failure = StrawberryProbeFailure.Network,
                userMessage = "The request timed out. Tor might be slow. Your saved cookies were kept.",
                suggestWait = true,
            )
        } catch (e: UnknownHostException) {
            Log.e(TAG, "probe DNS failure", e)
            StrawberryProbeResult(
                ok = false,
                failure = StrawberryProbeFailure.Network,
                userMessage = "Cannot resolve the .onion address. Confirm Tor is running.",
                suggestSwitchSite = true,
            )
        } catch (e: Exception) {
            Log.e(TAG, "probe failed", e)
            StrawberryProbeResult(
                ok = false,
                failure = StrawberryProbeFailure.Unknown,
                userMessage = "Could not reach Strawberry: " +
                    (e.message ?: e.javaClass.simpleName),
                suggestSwitchSite = true,
            )
        }
    }

    companion object {
        private const val TAG = "StrawberryAuthProbe"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryAuthProbe = SiteObjectsEntryPoint.get(applicationContext).strawberryAuthProbe()
    }
}
