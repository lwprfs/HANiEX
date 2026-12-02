package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote

import android.webkit.CookieManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAuthState
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaSessionCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Login state for HentaiMama. Sign-in, sign-up and password reset run inside a WebView
 * (the site's forms are protected by Cloudflare Turnstile); this object keeps the
 * resulting session cookies and the cached profile name.
 */
object HentaiMamaAuth {

    private const val KEY_USER_NAME = "hentaimama_user_name"
    private const val KEY_USER_AVATAR = "hentaimama_user_avatar"

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sp get() = Preferences.preferenceSp

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<HentaiMamaAuthState> = _state.asStateFlow()

    val isLoggedIn: Boolean get() = _state.value.loggedIn

    private fun readState(): HentaiMamaAuthState {
        if (!HentaiMamaCookieJar.hasSession(HentaiMamaNetwork.hostName())) {
            return HentaiMamaAuthState()
        }
        return HentaiMamaAuthState(
            loggedIn = true,
            userName = sp.getString(KEY_USER_NAME, null).orEmpty(),
            avatarUrl = sp.getString(KEY_USER_AVATAR, null).orEmpty(),
        )
    }

    fun reload() {
        _state.value = readState()
    }

    private fun saveProfile(name: String?, avatar: String?) {
        sp.edit().apply {
            if (name == null) remove(KEY_USER_NAME) else putString(KEY_USER_NAME, name)
            if (avatar == null) remove(KEY_USER_AVATAR) else putString(KEY_USER_AVATAR, avatar)
        }.apply()
    }

    fun onWebLoginFinished(cookieHeader: String) {
        HentaiMamaCookieJar.importHeader(HentaiMamaNetwork.hostName(), cookieHeader)
        HentaiMamaAccountRepo.invalidate()
        _state.value = readState()
        appScope.launch { refresh() }
    }

    suspend fun refresh(): HentaiMamaSessionCheck {
        if (!HentaiMamaCookieJar.hasSession(HentaiMamaNetwork.hostName())) {
            clearLocal()
            return HentaiMamaSessionCheck.LoggedOut
        }
        val check = HentaiMamaAccountRepo.checkSession()
        when (check) {
            is HentaiMamaSessionCheck.LoggedOut -> clearLocal()
            is HentaiMamaSessionCheck.LoggedIn -> {
                saveProfile(check.info.name, check.info.avatarUrl)
                _state.value = HentaiMamaAuthState(
                    loggedIn = true,
                    userName = check.info.name,
                    avatarUrl = check.info.avatarUrl,
                )
            }
            is HentaiMamaSessionCheck.Unknown -> Unit
        }
        return check
    }

    fun onSessionRejected() {
        clearLocal()
    }

    suspend fun logout() {
        HentaiMamaAccountRepo.signOutRemote()
        clearLocal()
        withContext(Dispatchers.Main) { clearWebCookies() }
    }

    private fun clearLocal() {
        HentaiMamaCookieJar.clearAuth()
        HentaiMamaAccountRepo.invalidate()
        saveProfile(null, null)
        _state.value = HentaiMamaAuthState()
    }

    private fun clearWebCookies() {
        runCatching {
            val manager = CookieManager.getInstance()
            val base = HentaiMamaNetwork.baseUrl
            manager.getCookie(base)?.split(';')?.forEach { part ->
                val name = part.substringBefore('=').trim()
                if (name.startsWith("wordpress_") || name.startsWith("wp-settings")) {
                    manager.setCookie(base, "$name=; Max-Age=0; Path=/")
                }
            }
            manager.flush()
        }
    }
}
