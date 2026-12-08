package com.yenaly.han1meviewer.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.work.WorkManager
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.crashlytics.setCustomKeys
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.IHCsrfToken
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.logic.state.WebsiteState
import com.yenaly.han1meviewer.worker.HUpdateWorker
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2
import com.yenaly.han1meviewer.worker.HanimeDownloadWorker
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Process-lifetime app state (CSRF token, update check, running-download counter).
 *
 * This used to be an `object : BaseViewModel(application)`. It is now a Hilt `@Singleton` that is no
 * longer a `ViewModel`: it was never created by a `ViewModelProvider`, so nothing was ever scoped to
 * it. Its own scope reproduces `viewModelScope` (`SupervisorJob() + Dispatchers.Main.immediate`) and
 * it is never cancelled, as before. The side effects still start the first time it is requested.
 *
 * Composables reach it through [AppStateViewModel]; Hilt-built classes inject it as `Lazy`.
 */
@Singleton
class AppViewModel @Inject constructor(
    @ApplicationContext private val application: Context,
    private val preferences: Lazy<Preferences>,
    private val networkRepo: Lazy<NetworkRepo>,
    private val downloadManager: Lazy<HanimeDownloadManagerV2>,
) : IHCsrfToken {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override var csrfToken: String? = null

    private val _versionFlow = MutableStateFlow<WebsiteState<Latest?>>(WebsiteState.Loading)
    val versionFlow = _versionFlow.asStateFlow()

    private val _pendingUpdateDialog = MutableSharedFlow<Latest>(extraBufferCapacity = 1)
    val pendingUpdateDialog = _pendingUpdateDialog.asSharedFlow()

    val runningWorkInfoCountFlow = MutableStateFlow(0)

    init {

        WorkManager.getInstance(application).pruneWork()

        scope.launch(Dispatchers.IO) {

            downloadManager.get().init()
        }

        scope.launch(Dispatchers.Main) {
            preferences.get().loginStateFlow.collect { isLogin ->
                Log.d("LoginState", "isLogin: $isLogin")
                // 登出 / 登录态失效后不再保留旧会话的 CSRF token，避免后续请求带旧令牌被 419
                if (!isLogin) csrfToken = null
                Firebase.crashlytics.setCustomKeys {
                    key(FirebaseConstants.LOGIN_STATE, isLogin)
                }
            }
        }

        scope.launch(Dispatchers.Main) {
            HUpdateWorker.collectOutput(application)
        }

        scope.launch(Dispatchers.IO) {
            HanimeDownloadWorker.getRunningWorkInfoCount(application).collect { count ->
                Log.d(HanimeDownloadWorker.TAG, "getRunningWorkInfoCount: $count")
                runningWorkInfoCountFlow.value = count
                Firebase.crashlytics.setCustomKeys {
                    key(FirebaseConstants.RUNNING_DOWNLOAD_WORK_COUNT, count)
                }
            }
        }
    }

    fun showUpdateDialogIfAvailable() {
        val state = _versionFlow.value
        if (state is WebsiteState.Success) {
            state.info?.let { latest ->
                scope.launch { _pendingUpdateDialog.emit(latest) }
            }
        }
    }

    fun getLatestVersion(
        forceCheck: Boolean = true,
        delayMillis: Long = 0,
        forceShow: Boolean = false,
        silent: Boolean = false,
    ) {
        scope.launch {
            delay(delayMillis.milliseconds)
            getLatestVersionSuspend(forceCheck, forceShow, silent)
        }
    }

    private suspend fun getLatestVersionSuspend(
        forceCheck: Boolean = true,
        forceShow: Boolean = false,
        silent: Boolean = false,
    ) {
        networkRepo.get().getLatestVersion(forceCheck).collect {
            _versionFlow.value = it
            if (!silent && it is WebsiteState.Success && (forceShow || preferences.get().isUpdateDialogVisible)) {
                it.info?.let { info -> _pendingUpdateDialog.emit(info) }
            }
        }
    }
}
