package com.yenaly.han1meviewer.ui.viewmodel

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Hands the process-wide [AppViewModel] to composables (update state, update dialog, version check).
 * Composables cannot be constructor-injected, so they read `hiltViewModel<AppStateViewModel>().app`.
 */
@HiltViewModel
class AppStateViewModel @Inject constructor(
    val app: AppViewModel,
) : ViewModel()
