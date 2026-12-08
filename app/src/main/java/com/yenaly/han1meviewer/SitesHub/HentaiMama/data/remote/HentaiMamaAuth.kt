package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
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
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class HentaiMamaAuth @Inject constructor(
    private val hentaiMamaAccountRepo: Lazy<HentaiMamaAccountRepo>,
    private val hentaiMamaNetwork: Lazy<HentaiMamaNetwork>,
) {


    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sp get() = Preferences.preferenceSp

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<HentaiMamaAuthState> = _state.asStateFlow()

    val isLoggedIn: Boolean get() = _state.value.loggedIn

    private fun readState(): HentaiMamaAuthState {
        if (!HentaiMamaCookieJar.hasSession(hentaiMamaNetwork.get().hostName())) {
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
        HentaiMamaCookieJar.importHeader(hentaiMamaNetwork.get().hostName(), cookieHeader)
        hentaiMamaAccountRepo.get().invalidate()
        _state.value = readState()
        appScope.launch { refresh() }
    }

    suspend fun refresh(): HentaiMamaSessionCheck {
        if (!HentaiMamaCookieJar.hasSession(hentaiMamaNetwork.get().hostName())) {
            clearLocal()
            return HentaiMamaSessionCheck.LoggedOut
        }
        val check = hentaiMamaAccountRepo.get().checkSession()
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
        hentaiMamaAccountRepo.get().signOutRemote()
        clearLocal()
        withContext(Dispatchers.Main) { clearWebCookies() }
    }

    private fun clearLocal() {
        HentaiMamaCookieJar.clearAuth()
        hentaiMamaAccountRepo.get().invalidate()
        saveProfile(null, null)
        _state.value = HentaiMamaAuthState()
    }

    private fun clearWebCookies() {
        ignoreErrors {
            val manager = CookieManager.getInstance()
            val base = hentaiMamaNetwork.get().baseUrl
            manager.getCookie(base)?.split(';')?.forEach { part ->
                val name = part.substringBefore('=').trim()
                if (name.startsWith("wordpress_") || name.startsWith("wp-settings")) {
                    manager.setCookie(base, "$name=; Max-Age=0; Path=/")
                }
            }
            manager.flush()
        }
    }

    companion object {
        private const val KEY_USER_NAME = "hentaimama_user_name"
        private const val KEY_USER_AVATAR = "hentaimama_user_avatar"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): HentaiMamaAuth = SiteObjectsEntryPoint.get(applicationContext).hentaiMamaAuth()
    }
}
