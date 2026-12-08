package com.yenaly.han1meviewer.SitesHub.FapFolder.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderSecurePrefs
import com.yenaly.han1meviewer.SitesHub.FapFolder.data.local.FapFolderSessionCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class FapFolderCredentialStore @Inject constructor(
    private val fapFolderSecurePrefs: Lazy<FapFolderSecurePrefs>,
) {

    fun canStore(): Boolean = fapFolderSecurePrefs.get().isEncrypted

    fun save(username: String, password: String): Boolean {
        if (username.isBlank() || password.isEmpty()) return false
        if (!canStore()) {
            clear()
            return false
        }
        fapFolderSecurePrefs.get().instance.edit(commit = true) {
            putString(KEY_USER, username.trim())
            putString(KEY_PASS, password)
            remove(KEY_REJECTED)
        }
        return true
    }

    fun load(): Pair<String, String>? {
        if (!canStore()) return null
        val prefs = fapFolderSecurePrefs.get().instance
        if (prefs.getBoolean(KEY_REJECTED, false)) return null
        val user = prefs.getString(KEY_USER, null)?.takeIf { it.isNotBlank() } ?: return null
        val pass = prefs.getString(KEY_PASS, null)?.takeIf { it.isNotEmpty() } ?: return null
        return user to pass
    }

    fun hasSaved(): Boolean = load() != null

    internal fun markRejected() {
        if (!canStore()) return
        fapFolderSecurePrefs.get().instance.edit(commit = true) { putBoolean(KEY_REJECTED, true) }
    }

    fun clear() {
        ignoreErrors {
            fapFolderSecurePrefs.get().instance.edit(commit = true) {
                remove(KEY_USER)
                remove(KEY_PASS)
                remove(KEY_REJECTED)
            }
        }
    }

    companion object {
        private const val KEY_USER = "fapfolder_auto_user"
        private const val KEY_PASS = "fapfolder_auto_pass"
        private const val KEY_REJECTED = "fapfolder_auto_rejected"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): FapFolderCredentialStore = SiteObjectsEntryPoint.get(applicationContext).fapFolderCredentialStore()
    }
}

sealed interface FapFolderGuardResult {
    val probe: FapFolderProbeResult

    data class Valid(
        override val probe: FapFolderProbeResult,
        val reSignedIn: Boolean = false,
    ) : FapFolderGuardResult

    data class Transient(override val probe: FapFolderProbeResult) : FapFolderGuardResult

    data class NeedsManualLogin(
        val message: String,
        override val probe: FapFolderProbeResult = FapFolderProbeResult(
            ok = false,
            failure = FapFolderProbeFailure.SessionExpired,
            userMessage = message,
            suggestRelogin = true,
        ),
    ) : FapFolderGuardResult
}

@Singleton
class FapFolderSessionGuard @Inject constructor(
    private val fapFolderAuthRepo: Lazy<FapFolderAuthRepo>,
    private val fapFolderNetwork: Lazy<FapFolderNetwork>,
    private val fapFolderSessionCache: Lazy<FapFolderSessionCache>,
) {

    private val mutex = Mutex()

    @Volatile
    private var lastReSignInOkAt = 0L

    @Volatile
    private var lastReSignInFailAt = 0L

    suspend fun validateOrSignIn(
        context: Context,
        allowAutoLogin: Boolean = true,
    ): FapFolderGuardResult = withContext(Dispatchers.IO) {
        mutex.withLock { validateLocked(context, allowAutoLogin) }
    }

    suspend fun recoverAfterDeadSession(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {

            if (System.currentTimeMillis() - lastReSignInOkAt < RECENT_RESIGNIN_WINDOW_MS &&
                fapFolderNetwork.get().hasAuthCookies()
            ) {
                return@withLock true
            }
            val result = runCatching {
                validateLocked(fapFolderNetwork.get().context(), allowAutoLogin = true)
            }.getOrNull()
            result is FapFolderGuardResult.Valid && result.reSignedIn
        }
    }

    private suspend fun validateLocked(
        context: Context,
        allowAutoLogin: Boolean,
    ): FapFolderGuardResult {
        val first = fapFolderAuthRepo.get().probe(context).first()
        if (first.ok) return FapFolderGuardResult.Valid(first)

        when (first.failure) {
            FapFolderProbeFailure.NoCookies, FapFolderProbeFailure.SessionExpired -> Unit
            else -> return FapFolderGuardResult.Transient(first)
        }

        val deadMessage = first.userMessage ?: "Session expired. Sign in again."

        if (first.failure == FapFolderProbeFailure.SessionExpired) {
            Log.d(TAG, "session dead, clearing auth cookies (Cloudflare cookies kept)")
            fapFolderNetwork.get().clearAuthCookies()
            fapFolderSessionCache.get().clear()
        }

        if (!allowAutoLogin) return FapFolderGuardResult.NeedsManualLogin(deadMessage)

        val credentials = FapFolderCredentialStore.instance().load()
            ?: return FapFolderGuardResult.NeedsManualLogin(deadMessage)

        if (System.currentTimeMillis() - lastReSignInFailAt < FAILED_RESIGNIN_BACKOFF_MS) {
            return FapFolderGuardResult.NeedsManualLogin(deadMessage)
        }

        val login = fapFolderAuthRepo.get().login(credentials.first, credentials.second, remember = true)
            .toList()
            .firstOrNull()
            ?: FapFolderAuthResult.NetworkError(IllegalStateException("No login response"))

        return when (login) {
            is FapFolderAuthResult.Success -> {
                val second = fapFolderAuthRepo.get().probe(context).first()
                when {
                    second.ok -> {
                        lastReSignInOkAt = System.currentTimeMillis()
                        Log.d(TAG, "re-signed in with saved credentials")
                        FapFolderGuardResult.Valid(second, reSignedIn = true)
                    }
                    second.failure == FapFolderProbeFailure.SessionExpired ||
                            second.failure == FapFolderProbeFailure.NoCookies -> {
                        lastReSignInFailAt = System.currentTimeMillis()
                        fapFolderNetwork.get().clearAuthCookies()
                        fapFolderSessionCache.get().clear()
                        FapFolderGuardResult.NeedsManualLogin(deadMessage)
                    }
                    else -> FapFolderGuardResult.Transient(second)
                }
            }

            is FapFolderAuthResult.InvalidCredentials,
            is FapFolderAuthResult.FormError -> {
                lastReSignInFailAt = System.currentTimeMillis()
                FapFolderCredentialStore.instance().markRejected()
                FapFolderGuardResult.NeedsManualLogin(
                    "Saved sign-in was rejected. Please sign in again."
                )
            }

            is FapFolderAuthResult.SessionExpired -> {
                lastReSignInFailAt = System.currentTimeMillis()
                FapFolderGuardResult.NeedsManualLogin(deadMessage)
            }

            is FapFolderAuthResult.CloudflareChallenge -> FapFolderGuardResult.Transient(
                FapFolderProbeResult(
                    ok = false,
                    failure = FapFolderProbeFailure.CloudflareChallenge,
                    userMessage = "Cloudflare challenge. Wait a moment and try again.",
                    suggestWait = true,
                )
            )

            is FapFolderAuthResult.NetworkError -> FapFolderGuardResult.Transient(
                FapFolderProbeResult(
                    ok = false,
                    failure = FapFolderProbeFailure.Network,
                    userMessage = "Could not reach FapFolder: " +
                            (login.throwable.message ?: login.throwable::class.simpleName),
                    suggestWait = true,
                )
            )
        }
    }

    companion object {
        private const val TAG = "FapFolderSessionGuard"
        private const val RECENT_RESIGNIN_WINDOW_MS = 20_000L
        private const val FAILED_RESIGNIN_BACKOFF_MS = 60_000L
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): FapFolderSessionGuard = SiteObjectsEntryPoint.get(applicationContext).fapFolderSessionGuard()
    }
}
