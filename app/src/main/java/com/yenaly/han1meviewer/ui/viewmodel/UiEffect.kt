package com.yenaly.han1meviewer.ui.viewmodel

import androidx.annotation.StringRes
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

interface UiEffect {
    data class Toast(
        @StringRes val resId: Int,
        val level: GlobalToasts.ToastLevel = GlobalToasts.ToastLevel.INFO,
        val formatArgs: List<Any> = emptyList(),
    ) : UiEffect

    data class Message(
        val text: String?,
        @StringRes val fallbackResId: Int,
        val level: GlobalToasts.ToastLevel = GlobalToasts.ToastLevel.INFO,
        val formatArgs: List<Any> = emptyList(),
    ) : UiEffect

    data class CommentPosted(val counted: Boolean) : UiEffect
}

internal fun refreshResultEffect(success: Boolean): UiEffect.Toast =
    if (success) UiEffect.Toast(R.string.refresh_success, GlobalToasts.ToastLevel.SUCCESS)
    else UiEffect.Toast(R.string.refresh_failed, GlobalToasts.ToastLevel.ERROR)

internal fun MutableSharedFlow<UiEffect>.emitRefreshResult(success: Boolean) {
    tryEmit(refreshResultEffect(success))
}

internal fun MutableSharedFlow<UiEffect>.emitSuccess(@StringRes resId: Int) {
    tryEmit(UiEffect.Toast(resId, GlobalToasts.ToastLevel.SUCCESS))
}

internal fun MutableSharedFlow<UiEffect>.emitFailure(@StringRes resId: Int) {
    tryEmit(UiEffect.Toast(resId, GlobalToasts.ToastLevel.ERROR))
}

internal suspend fun <T> MutableSharedFlow<UiEffect>.collectActionResult(
    result: Flow<PageState<T>>,
    @StringRes failedResId: Int,
    onSuccess: suspend (T) -> Unit,
) {
    result.collect { state ->
        when (state) {
            is PageState.Success -> onSuccess(state.info)
            PageState.Loading -> Unit
            else -> emitFailure(failedResId)
        }
    }
}
