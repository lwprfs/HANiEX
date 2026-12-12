package com.yenaly.han1meviewer.SitesHub.OnAir.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.FormBody
import okhttp3.Request
import okhttp3.ResponseBody
import org.jsoup.Jsoup
import retrofit2.Response
import dagger.Lazy

@Singleton
class OnAirAuthRepo @Inject constructor(
    private val onAirCookieManager: Lazy<OnAirCookieManager>,
    private val onAirNetwork: Lazy<OnAirNetwork>,
) {

    data class CaptchaChallenge(
        val csrfToken: String,
        val honeypotName: String,
        val captchaImageUrl: String,
        val extraFields: Map<String, String> = emptyMap(),
        val formAction: String = "",
        val hiddenFields: Map<String, String> = emptyMap(),
        val usernameField: String = "username",
        val passwordField: String = "password",
        val confirmField: String = "confirm",
        val captchaField: String = "captcha_answer",
    )

    sealed interface AuthResult {
        data object Success : AuthResult
        data class FormError(val message: String) : AuthResult
        data class NetworkError(val throwable: Throwable) : AuthResult
        data object LoginRequired : AuthResult
    }

    fun fetchLoginCaptcha() = flow {
        try {
            val response = onAirNetwork.get().service.getRaw(onAirNetwork.get().baseUrl.trimEnd('/') + "/login")
            val html = response.checkedHtml()
            emit(parseCaptchaChallenge(html, "login"))
        } catch (e: Exception) {
            Log.e(TAG, "fetchLoginCaptcha failed", e)
            throw e
        }
    }.flowOn(Dispatchers.IO)

    fun fetchRegisterCaptcha() = flow {
        try {
            val response = onAirNetwork.get().service.getRaw(onAirNetwork.get().baseUrl.trimEnd('/') + "/register")
            val html = response.checkedHtml()
            emit(parseCaptchaChallenge(html, "register"))
        } catch (e: Exception) {
            Log.e(TAG, "fetchRegisterCaptcha failed", e)
            throw e
        }
    }.flowOn(Dispatchers.IO)

    fun login(
        challenge: CaptchaChallenge,
        username: String,
        password: String,
        captchaAnswer: String,
    ) = flow {
        try {
            val body = buildAuthBody(challenge) {
                add(challenge.usernameField, username)
                add(challenge.passwordField, password)
                add(challenge.captchaField, captchaAnswer)
            }

            val request = Request.Builder()
                .url(challenge.formAction.ifBlank { onAirNetwork.get().baseUrl.trimEnd('/') + "/login" })
                .post(body)
                .build()

            onAirNetwork.get().sharedOkHttpClient.newCall(request).execute().use { res ->
                val code = res.code
                val location = res.header("Location").orEmpty()
                val finalHtml = res.body.string().orEmpty()

                Log.d(
                    TAG,
                    "login response: code=$code, location=$location, htmlLen=${finalHtml.length}",
                )

                val looksLikeLoginPage = isLoginForm(finalHtml)
                val isAuthenticatedPage = hasAuthenticatedMarker(finalHtml)

                if (code in 200..399 && isAuthenticatedPage) {
                    saveJarSnapshot()
                    emit(AuthResult.Success)
                    return@use
                }

                if (code in 200..399 && !looksLikeLoginPage) {
                    saveJarSnapshot()
                    emit(AuthResult.Success)
                    return@use
                }

                if (code == 401 || code == 403) {
                    emit(AuthResult.LoginRequired)
                    return@use
                }

                val error = parseFormError(finalHtml)
                emit(
                    AuthResult.FormError(
                        error ?: buildFallback("Login failed", code, location)
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "login failed", e)
            emit(AuthResult.NetworkError(e))
        }
    }.flowOn(Dispatchers.IO)

    fun register(
        challenge: CaptchaChallenge,
        username: String,
        password: String,
        confirm: String,
        captchaAnswer: String,
        refCode: String = "",
    ) = flow {
        try {
            val body = buildAuthBody(challenge) {
                add(challenge.usernameField, username)
                add(challenge.passwordField, password)
                add(challenge.confirmField, confirm)
                add(challenge.captchaField, captchaAnswer)
                if ("ref_code" !in challenge.hiddenFields) add("ref_code", refCode)
            }

            val request = Request.Builder()
                .url(challenge.formAction.ifBlank { onAirNetwork.get().baseUrl.trimEnd('/') + "/register" })
                .post(body)
                .build()

            onAirNetwork.get().sharedOkHttpClient.newCall(request).execute().use { res ->
                val code = res.code
                val location = res.header("Location").orEmpty()
                val finalHtml = res.body.string().orEmpty()

                Log.d(
                    TAG,
                    "register response: code=$code, location=$location, htmlLen=${finalHtml.length}",
                )

                val looksLikeRegisterPage = isRegisterForm(finalHtml)
                val isAuthenticatedPage = hasAuthenticatedMarker(finalHtml)

                if (code in 200..399 && isAuthenticatedPage) {
                    saveJarSnapshot()
                    emit(AuthResult.Success)
                    return@use
                }

                if (code in 200..399 && !looksLikeRegisterPage) {
                    saveJarSnapshot()
                    emit(AuthResult.Success)
                    return@use
                }

                if (code == 401 || code == 403) {
                    emit(AuthResult.LoginRequired)
                    return@use
                }

                val error = parseFormError(finalHtml)
                emit(
                    AuthResult.FormError(
                        error ?: buildFallback("Registration failed", code, location)
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "register failed", e)
            emit(AuthResult.NetworkError(e))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun performLogout(): AuthResult {
        onAirCookieManager.get().clearCookies()
        return AuthResult.Success
    }

    fun currentUsernameHint(): String? {
        val raw = onAirCookieManager.get().cookiesRaw
        if (raw.isBlank()) return null
        val remember = onAirCookieManager.get().parseToCookies(raw, onAirNetwork.get().baseUrl)
            .firstOrNull { it.name.startsWith("remember_web_") }
        if (remember != null) {
            val decoded = runCatching {
                java.net.URLDecoder.decode(remember.value, "UTF-8")
            }.getOrNull()
            val m2 = decoded?.let { Regex(""""username":"([^"]+)"""").find(it) }
            if (m2 != null) return m2.groupValues[1]
        }
        return null
    }

    fun captchaImageUrl(): String = onAirNetwork.get().baseUrl.trimEnd('/') + "/captcha.jpg"

    private fun buildAuthBody(
        challenge: CaptchaChallenge,
        fields: FormBody.Builder.() -> Unit,
    ): FormBody {
        val builder = FormBody.Builder()
        challenge.hiddenFields.forEach { (name, value) ->
            if (name.isNotBlank()) builder.add(name, value)
        }
        if (challenge.csrfToken.isNotBlank() && "csrf_token" !in challenge.hiddenFields) {
            builder.add("csrf_token", challenge.csrfToken)
        }
        if (challenge.honeypotName.isNotBlank() && challenge.honeypotName !in challenge.hiddenFields) {
            builder.add(challenge.honeypotName, "")
        }
        builder.fields()
        return builder.build()
    }

    private fun Response<ResponseBody>.checkedHtml(): String {
        if (!isSuccessful) throw IllegalStateException("HTTP ${code()}: ${message()}")
        return body()?.string().orEmpty()
    }

    private fun saveJarSnapshot() {
        onAirCookieManager.get().replaceWithJarSnapshot()
        Log.d(
            TAG,
            "saveJarSnapshot: names=${
                onAirCookieManager.get().parseToCookies(
                    onAirCookieManager.get().cookiesRaw, onAirNetwork.get().baseUrl
                ).map { it.name }
            }",
        )
    }

    private fun parseCaptchaChallenge(html: String, kind: String): CaptchaChallenge {
        val baseUrl = onAirNetwork.get().baseUrl
        val doc = Jsoup.parse(html, baseUrl)
        val form = doc.select("form").firstOrNull { candidate ->
            candidate.selectFirst("input[type=password]") != null
        } ?: doc.selectFirst("form") ?: error("Missing /$kind form")

        val csrfInput = form.selectFirst("input[name*=csrf i]")
            ?: doc.selectFirst("input[name*=csrf i]")
        val csrfToken = csrfInput?.attr("value").orEmpty()

        val hiddenFields = linkedMapOf<String, String>()
        form.select("input[type=hidden][name]").forEach { input ->
            val name = input.attr("name")
            if (name.isNotBlank()) hiddenFields[name] = input.attr("value")
        }
        if (csrfToken.isNotBlank() && csrfInput?.attr("name").orEmpty() !in hiddenFields) {
            csrfInput?.attr("name")?.takeIf { it.isNotBlank() }?.let { hiddenFields[it] = csrfToken }
        }

        val passwordInputs = form.select("input[type=password][name]")
        val passwordField = passwordInputs.firstOrNull()?.attr("name")
            ?.takeIf { it.isNotBlank() } ?: "password"
        val confirmField = passwordInputs.getOrNull(1)?.attr("name")
            ?.takeIf { it.isNotBlank() } ?: "confirm"

        val usernameField = form.select("input[name]").firstOrNull { input ->
            val type = input.attr("type").lowercase()
            val name = input.attr("name").lowercase()
            type in setOf("text", "email", "") &&
                !name.contains("captcha") && !name.contains("code") &&
                !name.contains("csrf") && !name.contains("ref") &&
                !name.startsWith("hp_")
        }?.attr("name")?.takeIf { it.isNotBlank() } ?: "username"

        val captchaInput = form.select("input[name]").firstOrNull { input ->
            val name = input.attr("name").lowercase()
            val type = input.attr("type").lowercase()
            type != "hidden" && (name.contains("captcha") || name.contains("verification") ||
                name.contains("verify") || name.contains("answer") || name == "code")
        }
        val captchaField = captchaInput?.attr("name")?.takeIf { it.isNotBlank() } ?: "captcha_answer"

        val honeypot = form.selectFirst("input[name^=hp_]")?.attr("name")
            ?.takeIf { it.isNotBlank() }
            ?: form.selectFirst("input[name=company], input[name=website], input[name=url]")
                ?.attr("name")?.takeIf { it.isNotBlank() }.orEmpty()

        val captchaImage = form.selectFirst(
            "img[src*=captcha i], img[id*=captcha i], img[class*=captcha i], img[alt*=captcha i]"
        ) ?: doc.selectFirst(
            "img[src*=captcha i], img[id*=captcha i], img[class*=captcha i], img[alt*=captcha i]"
        ) ?: form.selectFirst("img[src]")
        val imageUrl = captchaImage?.let { image ->
            image.absUrl("src").takeIf { it.isNotBlank() }
        } ?: (baseUrl.trimEnd('/') + "/captcha.jpg")

        val action = form.absUrl("action").ifBlank {
            baseUrl.trimEnd('/') + if (kind == "register") "/register" else "/login"
        }
        val refCode = form.selectFirst("input[name=ref_code]")?.attr("value").orEmpty()
        val extra = if (kind == "register") mapOf("ref_code" to refCode) else emptyMap()

        return CaptchaChallenge(
            csrfToken = csrfToken,
            honeypotName = honeypot,
            captchaImageUrl = imageUrl,
            extraFields = extra,
            formAction = action,
            hiddenFields = hiddenFields,
            usernameField = usernameField,
            passwordField = passwordField,
            confirmField = confirmField,
            captchaField = captchaField,
        )
    }

    private fun isLoginForm(html: String): Boolean {
        if (html.isBlank()) return false
        val hasPassword = html.contains("name=\"password\"", ignoreCase = true)
        val hasCsrf = html.contains("name=\"csrf_token\"", ignoreCase = true)
        if (!hasPassword || !hasCsrf) return false
        val titleLogin = html.contains(">Log in<", ignoreCase = true) ||
                html.contains(">Login<", ignoreCase = true)
        val actionLogin = html.contains("action=\"/login\"", ignoreCase = true)
        return titleLogin || actionLogin
    }

    private fun isRegisterForm(html: String): Boolean {
        if (html.isBlank()) return false
        val hasConfirm = html.contains("name=\"confirm\"", ignoreCase = true)
        val hasCsrf = html.contains("name=\"csrf_token\"", ignoreCase = true)
        if (!hasConfirm || !hasCsrf) return false
        val titleSignup = html.contains(">Sign up<", ignoreCase = true) ||
                html.contains(">Register<", ignoreCase = true)
        val actionRegister = html.contains("action=\"/register\"", ignoreCase = true)
        return titleSignup || actionRegister
    }

    private fun hasAuthenticatedMarker(html: String): Boolean {
        if (html.isBlank()) return false
        return html.contains("summary class=\"nav-username\"", ignoreCase = true) ||
                html.contains("class=\"nav-username\"", ignoreCase = true) ||
                html.contains("action=\"/logout\"", ignoreCase = true)
    }

    private fun buildFallback(prefix: String, code: Int, location: String): String {
        val suffix = if (location.isNotBlank()) " → $location" else ""
        return "$prefix (HTTP $code$suffix)"
    }

    private fun parseFormError(html: String): String? {
        if (html.isBlank()) return null
        val doc = Jsoup.parse(html, onAirNetwork.get().baseUrl)
        val selectors = listOf(
            ".form-error",
            "p.form-error",
            ".alert-danger",
            ".invalid-feedback",
            ".text-danger",
            ".help-block",
            ".error",
            ".error-message",
            ".msg-error",
            ".field-error",
            ".flash-error",
            "#error",
            "#form-error",
        )
        for (sel in selectors) {
            doc.select(sel).map { it.text().trim() }
                .firstOrNull { it.isNotBlank() }
                ?.let { return it }
        }
        val attrCandidates = doc.select("[data-error], [data-error-message]")
        for (el in attrCandidates) {
            val txt = el.attr("data-error").ifBlank { el.attr("data-error-message") }.trim()
            if (txt.isNotBlank()) return txt
        }
        return null
    }

    companion object {
        private const val TAG = "OnAirAuthRepo"

        fun instance(): OnAirAuthRepo = SiteObjectsEntryPoint.get(applicationContext).onAirAuthRepo()
    }
}
