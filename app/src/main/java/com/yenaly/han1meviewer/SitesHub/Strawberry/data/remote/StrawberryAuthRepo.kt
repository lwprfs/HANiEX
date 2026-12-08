package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONArray
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLDecoder
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class StrawberryAuthRepo @Inject constructor(
    private val strawberryCookieManager: Lazy<StrawberryCookieManager>,
    private val strawberryCredentialsStore: Lazy<StrawberryCredentialsStore>,
    private val strawberryNetwork: Lazy<StrawberryNetwork>,
) {


    private val CAPTCHA_NAME = Regex("captcha|capcha|kcaptcha|antibot|verify|secret|code|kod|answer|check|sec_?code", RegexOption.IGNORE_CASE)
    private val CAPTCHA_SRC = Regex("captcha|capcha|verify|secur|antibot|code|rand|image\\.php|img\\.php|kcaptcha|\\.php\\?", RegexOption.IGNORE_CASE)
    private val USER_NAME = Regex("login|user|nick|name|mail", RegexOption.IGNORE_CASE)
    private val HONEYPOT_NAMES = setOf("company", "website", "url", "homepage", "phone")
    private val REGISTER_HREF = Regex("regist|signup|sign-up|sign_up|join|reg\\.php|/reg(/|$|\\?)|реги", RegexOption.IGNORE_CASE)
    private val AUTH_COOKIE_NAMES = setOf("id", "session_id")

    private val REGISTER_FALLBACK_PATHS = listOf(
        "/registration.php",
        "/register.php",
        "/reg.php",
        "/registr.php",
        "/signup.php",
        "/user/registration.php",
        "/user/reg.php",
        "/register",
        "/registration",
    )

    data class CaptchaChallenge(
        val csrfToken: String,
        val honeypotName: String,
        val captchaImageUrl: String,
        val extraFields: Map<String, String> = emptyMap(),
        val formAction: String = "",
        val usernameField: String = "login",
        val passwordField: String = "password",
        val confirmField: String = "confirm",
        val captchaField: String = "captcha",
        val submitName: String = "submit",
        val submitValue: String = "Login",
        val hiddenFields: Map<String, String> = emptyMap(),

        val captchaImage: ByteArray? = null,

        val captchaRequired: Boolean = true,

        val blankFields: List<String> = emptyList(),

        val checkedBoxes: Map<String, String> = emptyMap(),
    )

    sealed interface AuthResult {
        data object Success : AuthResult
        data class FormError(val message: String) : AuthResult
        data class NetworkError(val throwable: Throwable) : AuthResult
        data object LoginRequired : AuthResult
    }

    private class Page(val html: String, val url: String, val code: Int) {
        val doc: Document by lazy { Jsoup.parse(html, url) }
    }

    fun fetchLoginCaptcha() = flow {
        try {
            emit(loadLoginChallenge())
        } catch (e: Exception) {
            Log.e(TAG, "fetchLoginCaptcha failed", e)
            throw e
        }
    }.flowOn(Dispatchers.IO)

    fun fetchRegisterCaptcha() = flow {
        try {
            emit(loadRegisterChallenge())
        } catch (e: Exception) {
            Log.e(TAG, "fetchRegisterCaptcha failed", e)
            throw e
        }
    }.flowOn(Dispatchers.IO)

    private fun loadLoginChallenge(): CaptchaChallenge {
        val root = strawberryNetwork.get().baseUrl.trimEnd('/')
        val candidates = listOf("$root/", "$root/login.php")
        var clearedStaleSession = false
        var lastError: Exception? = null
        for (attempt in 0..1) {
            var sawAuthenticated = false
            for (url in candidates) {
                val page = try {
                    fetchPage(url)
                } catch (e: Exception) {
                    lastError = e
                    continue
                }
                val form = findLoginForm(page.doc)
                if (form != null) return buildChallenge(page, form, "login")
                if (hasAuthenticatedMarker(page.html)) sawAuthenticated = true
            }
            if (!sawAuthenticated || clearedStaleSession) break

            clearedStaleSession = true
            ignoreErrors { fetchPage("$root/exit.php") }
            strawberryCookieManager.get().clearCookies()
        }
        throw lastError
            ?: IllegalStateException("Login form not found on the Strawberry page. Check the mirror address.")
    }

    private fun loadRegisterChallenge(): CaptchaChallenge {
        val root = strawberryNetwork.get().baseUrl.trimEnd('/')

        if (strawberryCookieManager.get().hasCookies) {
            ignoreErrors { fetchPage("$root/exit.php") }
            strawberryCookieManager.get().clearCookies()
        }

        val tried = LinkedHashSet<String>()
        val queue = ArrayDeque<String>()
        var home: Page? = null
        runCatching { fetchPage("$root/") }.onSuccess { home = it }
        home?.let { page ->
            tried += normalizeForCompare(page.url)
            findRegisterForm(page.doc)?.let { return buildChallenge(page, it, "register") }
            discoverRegisterLinks(page).forEach { queue.addLast(it) }
        }
        REGISTER_FALLBACK_PATHS.forEach { queue.addLast(root + it) }

        var lastError: Exception? = null
        while (queue.isNotEmpty()) {
            val url = queue.removeFirst()
            if (!tried.add(normalizeForCompare(url))) continue
            val page = try {
                fetchPage(url)
            } catch (e: Exception) {
                lastError = e
                continue
            }
            val form = findRegisterForm(page.doc) ?: continue
            return buildChallenge(page, form, "register")
        }
        throw IllegalStateException(
            "Registration form not found. Registration may be closed on this mirror" +
                (lastError?.message?.let { " ($it)" } ?: ""),
        )
    }

    private fun discoverRegisterLinks(page: Page): List<String> {
        val host = page.url.toHttpHost()
        return page.doc.select("a[href]")
            .filter { a ->
                val href = a.attr("href")
                !href.startsWith("mailto:", true) && !href.startsWith("javascript:", true) &&
                    (REGISTER_HREF.containsMatchIn(href) || REGISTER_HREF.containsMatchIn(a.text()))
            }
            .map { it.absUrl("href") }
            .filter { it.isNotBlank() && it.toHttpHost() == host }
            .distinct()
    }

    private fun passwordInputs(form: Element) = form.select("input[type=password]")

    private fun findLoginForm(doc: Document): Element? {
        val forms = doc.select("form").filter { passwordInputs(it).isNotEmpty() }
        if (forms.isEmpty()) return null
        return forms.firstOrNull { it.attr("action").contains("login", true) && passwordInputs(it).size == 1 }
            ?: forms.firstOrNull { passwordInputs(it).size == 1 && !looksLikeRegister(it) }
            ?: forms.firstOrNull { !looksLikeRegister(it) }
    }

    private fun findRegisterForm(doc: Document): Element? {
        val forms = doc.select("form").filter { passwordInputs(it).isNotEmpty() }
        return forms.firstOrNull { looksLikeRegister(it) }
    }

    private fun looksLikeRegister(form: Element): Boolean {
        if (passwordInputs(form).size >= 2) return true
        val names = form.select("input[name]").map { it.attr("name").lowercase() }
        if (names.any { it.contains("confirm") || it.contains("repeat") || it.contains("password2") || it.contains("pass2") || it == "re_password" }) return true
        return form.attr("action").contains("reg", true) && !form.attr("action").contains("login", true)
    }

    private fun buildChallenge(page: Page, form: Element, kind: String): CaptchaChallenge {
        val isRegister = kind == "register"
        val allInputs = form.select("input[name]")

        val hiddenFields = LinkedHashMap<String, String>()
        form.select("input[type=hidden][name]").forEach { hiddenFields[it.attr("name")] = it.attr("value") }

        val passwords = passwordInputs(form).filter { it.attr("name").isNotBlank() }

        val textInputs = allInputs.filter {
            val type = it.attr("type").lowercase()
            type.isEmpty() || type in setOf("text", "email", "tel", "number", "search")
        }
        val (honeypotInputs, visibleText) = textInputs.partition { isHoneypot(it) }

        val captchaInput = visibleText.firstOrNull { CAPTCHA_NAME.containsMatchIn(it.attr("name")) && !USER_NAME.containsMatchIn(it.attr("name")) }
            ?: visibleText.firstOrNull { CAPTCHA_NAME.containsMatchIn(it.attr("name")) }
            ?: (if (visibleText.size >= 2) visibleText.last() else null)

        val usernameInput = visibleText.firstOrNull { it !== captchaInput && USER_NAME.containsMatchIn(it.attr("name")) && !it.attr("name").contains("mail", true) }
            ?: visibleText.firstOrNull { it !== captchaInput }

        val blankFields = visibleText
            .filter { it !== captchaInput && it !== usernameInput }
            .map { it.attr("name") }

        val checkedBoxes = LinkedHashMap<String, String>()
        form.select("input[type=checkbox][name]").forEach {
            val n = it.attr("name")
            if (it.hasAttr("checked") || Regex("agree|rule|term|accept|confirm_age|adult", RegexOption.IGNORE_CASE).containsMatchIn(n)) {
                checkedBoxes[n] = it.attr("value").ifBlank { "on" }
            }
        }

        val submitEl = form.selectFirst("input[type=submit], button[type=submit], button:not([type])")
        val submitName = submitEl?.attr("name").orEmpty()
        val submitValue = submitEl?.let {
            it.attr("value").ifBlank { it.text() }
        }.orEmpty()

        val formAction = form.absUrl("action").takeIf { it.isNotBlank() }
            ?: page.url.substringBefore('#').substringBefore('?').let { current ->
                if (!isRegister) strawberryNetwork.get().baseUrl.trimEnd('/') + "/login.php" else current
            }

        var image: ByteArray? = null
        var imageUrl = ""
        if (captchaInput != null) {
            val img = findCaptchaImage(page.doc, form, captchaInput)
            if (img != null) {
                val raw = img.attr("src").trim()
                if (raw.startsWith("data:", ignoreCase = true)) {
                    image = decodeDataUri(raw)
                    imageUrl = "data-uri"
                } else {
                    imageUrl = img.absUrl("src").ifBlank { strawberryNetwork.get().baseUrl.trimEnd('/') + "/" + raw.trimStart('/') }
                    image = downloadImage(imageUrl, page.url)
                }
            }
            if (image == null || !isDecodableImage(image)) {
                throw IllegalStateException(
                    "Captcha image could not be loaded from the Strawberry page" +
                        (if (imageUrl.isNotBlank()) " ($imageUrl)" else " (no image found next to the captcha field)"),
                )
            }
        }

        Log.d(
            TAG,
            "challenge[$kind] page=${page.url} action=$formAction user=${usernameInput?.attr("name")} " +
                "pass=${passwords.map { it.attr("name") }} captcha=${captchaInput?.attr("name")} " +
                "hidden=${hiddenFields.keys} blank=$blankFields boxes=${checkedBoxes.keys} " +
                "submit=$submitName/$submitValue imageBytes=${image?.size}",
        )

        val defaultSubmit = if (isRegister) "Register" else "Login"
        return CaptchaChallenge(
            csrfToken = hiddenFields["csrf_token"].orEmpty(),
            honeypotName = honeypotInputs.firstOrNull()?.attr("name").orEmpty(),
            captchaImageUrl = imageUrl,
            extraFields = emptyMap(),
            formAction = formAction,
            usernameField = usernameInput?.attr("name")?.takeIf { it.isNotBlank() } ?: "login",
            passwordField = passwords.firstOrNull()?.attr("name")?.takeIf { it.isNotBlank() } ?: "password",
            confirmField = passwords.getOrNull(1)?.attr("name")?.takeIf { it.isNotBlank() }
                ?: allInputs.firstOrNull { it.attr("name").contains("confirm", true) || it.attr("name").contains("repeat", true) }?.attr("name")
                ?: "confirm",
            captchaField = captchaInput?.attr("name")?.takeIf { it.isNotBlank() } ?: "captcha",
            submitName = submitName.ifBlank { if (submitEl == null) "submit" else "" },
            submitValue = submitValue.ifBlank { defaultSubmit },
            hiddenFields = hiddenFields,
            captchaImage = image,
            captchaRequired = captchaInput != null,
            blankFields = blankFields,
            checkedBoxes = checkedBoxes,
        )
    }

    private fun isHoneypot(el: Element): Boolean {
        val name = el.attr("name").lowercase()
        if (name.startsWith("hp_") || name in HONEYPOT_NAMES) return true
        if (el.attr("tabindex") == "-1") return true
        var cur: Element? = el
        var depth = 0
        while (cur != null && depth < 4 && cur.tagName() != "form") {
            val style = cur.attr("style").replace(" ", "").lowercase()
            if (style.contains("display:none") || style.contains("visibility:hidden") ||
                style.contains("left:-") || style.contains("opacity:0")
            ) return true
            cur = cur.parent()
            depth++
        }
        return false
    }

    private fun findCaptchaImage(doc: Document, form: Element, captchaInput: Element): Element? {
        fun usable(img: Element): Boolean = img.attr("src").isNotBlank()

        var parent: Element? = captchaInput.parent()
        var depth = 0
        while (parent != null && depth < 3 && parent.tagName() != "form" && parent.tagName() != "body") {
            parent.select("img").firstOrNull { usable(it) }?.let { return it }
            parent = parent.parent()
            depth++
        }

        form.select("img[src^=data:image]").firstOrNull { usable(it) }?.let { return it }

        form.select("img").firstOrNull { usable(it) && (CAPTCHA_SRC.containsMatchIn(it.attr("src")) || CAPTCHA_SRC.containsMatchIn(it.attr("id") + it.attr("class") + it.attr("alt"))) }
            ?.let { return it }

        form.select("img").firstOrNull { usable(it) }?.let { return it }

        doc.select("img[src*=captcha], img[id*=captcha], img[class*=captcha], img[alt*=captcha]")
            .firstOrNull { usable(it) }?.let { return it }

        doc.select("img[src^=data:image/jpeg], img[src^=data:image/jpg]").firstOrNull { usable(it) }?.let { return it }
        return null
    }

    private fun decodeDataUri(uri: String): ByteArray? {
        val comma = uri.indexOf(',')
        if (comma < 0) return null
        val meta = uri.substring(5, comma)
        var payload = uri.substring(comma + 1).trim()
        if (payload.contains('%')) payload = runCatching { URLDecoder.decode(payload.replace("+", "%2B"), "UTF-8") }.getOrDefault(payload)
        return runCatching {
            if (meta.contains("base64", ignoreCase = true)) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                payload.toByteArray(Charsets.ISO_8859_1)
            }
        }.getOrNull()
    }

    private fun downloadImage(url: String, referer: String): ByteArray? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            .build()
        return strawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().use { res ->
            if (!res.isSuccessful) {
                Log.w(TAG, "captcha image HTTP ${res.code} for $url (page $referer)")
                null
            } else {
                res.body.bytes()
            }
        }
    }

    private fun isDecodableImage(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        return opts.outWidth > 0 && opts.outHeight > 0
    }

    fun login(
        challenge: CaptchaChallenge,
        username: String,
        password: String,
        captchaAnswer: String,
    ) = flow {
        try {
            val bodyBuilder = FormBody.Builder()
            challenge.hiddenFields.forEach { (name, value) -> bodyBuilder.add(name, value) }
            bodyBuilder
                .add(challenge.usernameField, username)
                .add(challenge.passwordField, password)
            if (challenge.captchaRequired) bodyBuilder.add(challenge.captchaField, captchaAnswer.trim())
            challenge.checkedBoxes.forEach { (n, v) -> bodyBuilder.add(n, v) }
            if (challenge.submitName.isNotBlank()) {
                bodyBuilder.add(challenge.submitName, challenge.submitValue.ifBlank { "Login" })
            }

            val request = Request.Builder()
                .url(challenge.formAction.ifBlank { strawberryNetwork.get().baseUrl.trimEnd('/') + "/login.php" })
                .post(bodyBuilder.build())
                .build()

            emit(submit(request, "login", isRegister = false))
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
            val bodyBuilder = FormBody.Builder()
            challenge.hiddenFields.forEach { (name, value) -> bodyBuilder.add(name, value) }
            challenge.extraFields.forEach { (name, value) ->
                if (name !in challenge.hiddenFields) bodyBuilder.add(name, if (name == "ref_code") refCode else value)
            }
            if (challenge.honeypotName.isNotBlank()) bodyBuilder.add(challenge.honeypotName, "")
            challenge.blankFields.forEach { bodyBuilder.add(it, "") }
            bodyBuilder
                .add(challenge.usernameField, username)
                .add(challenge.passwordField, password)
                .add(challenge.confirmField, confirm)
            if (challenge.captchaRequired) bodyBuilder.add(challenge.captchaField, captchaAnswer.trim())
            challenge.checkedBoxes.forEach { (n, v) -> bodyBuilder.add(n, v) }
            if (challenge.submitName.isNotBlank()) {
                bodyBuilder.add(challenge.submitName, challenge.submitValue.ifBlank { "Register" })
            }

            val request = Request.Builder()
                .url(challenge.formAction.ifBlank { strawberryNetwork.get().baseUrl.trimEnd('/') + "/registration.php" })
                .post(bodyBuilder.build())
                .build()

            emit(submit(request, "register", isRegister = true))
        } catch (e: Exception) {
            Log.e(TAG, "register failed", e)
            emit(AuthResult.NetworkError(e))
        }
    }.flowOn(Dispatchers.IO)

    private fun submit(request: Request, label: String, isRegister: Boolean): AuthResult {
        strawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().use { res ->
            val code = res.code
            val finalUrl = res.request.url.toString()
            val html = res.body.string()
            Log.d(TAG, "$label response: code=$code, finalUrl=$finalUrl, htmlLen=${html.length}")

            val doc = Jsoup.parse(html, finalUrl)
            val stillHasForm = if (isRegister) findRegisterForm(doc) != null else findLoginForm(doc) != null
            val authenticatedPage = hasAuthenticatedMarker(html)
            val authCookie = jarHasAuthCookie()

            if (code in 200..399 && authenticatedPage) {
                saveJarSnapshot()
                return AuthResult.Success
            }
            if (code in 200..399 && !stillHasForm && authCookie) {
                saveJarSnapshot()
                return AuthResult.Success
            }
            if (code == 401) return AuthResult.LoginRequired

            val error = parseFormError(doc)
            if (error != null) return AuthResult.FormError(error)

            if (code == 403) return AuthResult.LoginRequired

            if (isRegister && code in 200..399 && !stillHasForm) {

                return AuthResult.FormError("Account created. Please log in with your new account.")
            }
            return AuthResult.FormError(
                when {
                    stillHasForm && isRegister -> "Registration was rejected. Check the fields and the captcha, then try again."
                    stillHasForm -> "Wrong username, password or captcha."
                    else -> buildFallback(if (isRegister) "Registration failed" else "Login failed", code, res.header("Location").orEmpty())
                },
            )
        }
    }

    suspend fun performLogout(): AuthResult {

        ignoreErrors {
            val request = Request.Builder().url(strawberryNetwork.get().baseUrl.trimEnd('/') + "/exit.php").build()
            strawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().close()
        }
        strawberryCookieManager.get().clearCookies()
        return AuthResult.Success
    }

    fun currentUsernameHint(): String? =
        strawberryCredentialsStore.get().username().takeIf { it.isNotBlank() }

    fun captchaImageUrl(): String = strawberryNetwork.get().baseUrl.trimEnd('/') + "/"

    private fun fetchPage(url: String): Page {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()
        return strawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("HTTP ${res.code}: ${res.message} ($url)")
            Page(res.body.string(), res.request.url.toString(), res.code)
        }
    }

    private fun jarHasAuthCookie(): Boolean {
        val snapshot = runCatching { strawberryNetwork.get().snapshotCookies() }.getOrNull().orEmpty()
        if (snapshot.isBlank()) return false
        return runCatching {
            val arr = JSONArray(snapshot)
            (0 until arr.length()).any {
                val o = arr.optJSONObject(it) ?: return@any false
                o.optString("name") in AUTH_COOKIE_NAMES && o.optString("value").isNotBlank()
            }
        }.getOrDefault(false)
    }

    private fun saveJarSnapshot() {
        strawberryCookieManager.get().replaceWithJarSnapshot()
        Log.d(
            TAG,
            "saveJarSnapshot: names=${
                strawberryCookieManager.get().parseToCookies(strawberryCookieManager.get().cookiesRaw, strawberryNetwork.get().baseUrl).map { it.name }
            }",
        )
    }

    private fun String.toHttpHost(): String =
        substringAfter("://").substringBefore('/').substringBefore('?').substringBefore(':').lowercase()

    private fun normalizeForCompare(url: String): String = url.substringBefore('#').trimEnd('/').lowercase()

    private fun hasAuthenticatedMarker(html: String): Boolean {
        if (html.isBlank()) return false
        return html.contains("href=\"/exit.php\"", ignoreCase = true) ||
            html.contains("/exit.php", ignoreCase = true) ||
            html.contains("summary class=\"nav-username\"", ignoreCase = true) ||
            html.contains("class=\"nav-username\"", ignoreCase = true) ||
            html.contains("action=\"/logout\"", ignoreCase = true)
    }

    private fun buildFallback(prefix: String, code: Int, location: String): String {
        val suffix = if (location.isNotBlank()) " → $location" else ""
        return "$prefix (HTTP $code$suffix)"
    }

    private val ERROR_WORDS = Regex(
        "incorrect|wrong|invalid|error|failed|captcha|already|taken|exists|too short|too long|must|not match|" +
            "неверн|ошибк|уже|занят|не совпад|капч|слишком|falsch|fehler|ungültig",
        RegexOption.IGNORE_CASE,
    )

    private fun parseFormError(doc: Document): String? {
        val selectors = listOf(
            ".form-error", "p.form-error", ".alert-danger", ".invalid-feedback", ".text-danger",
            ".help-block", ".error", ".error-message", ".msg-error", ".field-error", ".flash-error",
            "#error", "#form-error", ".err", ".errors", ".message_error", ".msg_error", ".warning",
            ".alert", ".notice", ".info_error", "[class*=error]", "[class*=alert]", "[class*=warn]",
            "[class*=err_]", "[id*=error]",
        )
        for (sel in selectors) {
            doc.select(sel)
                .filter { it.select("input, form").isEmpty() }
                .map { it.text().trim() }
                .firstOrNull { it.isNotBlank() && it.length <= 300 }
                ?.let { return it }
        }
        for (el in doc.select("[data-error], [data-error-message]")) {
            val txt = el.attr("data-error").ifBlank { el.attr("data-error-message") }.trim()
            if (txt.isNotBlank()) return txt
        }

        val scope = doc.selectFirst("main") ?: doc.body()
        return scope.select("div, p, b, span, font, li")
            .filter { it.children().none { c -> c.tagName() in setOf("div", "p", "form", "input", "ul") } }
            .map { it.text().trim() }
            .firstOrNull { it.isNotBlank() && it.length in 3..200 && ERROR_WORDS.containsMatchIn(it) }
    }

    companion object {
        private const val TAG = "StrawberryAuthRepo"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryAuthRepo = SiteObjectsEntryPoint.get(applicationContext).strawberryAuthRepo()
    }
}
