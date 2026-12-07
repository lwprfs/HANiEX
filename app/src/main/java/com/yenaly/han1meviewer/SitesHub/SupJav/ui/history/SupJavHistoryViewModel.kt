package com.yenaly.han1meviewer.SitesHub.SupJav.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.SupJav.data.repository.SupJavHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SupJavHistoryViewModel @Inject constructor(
    val repo: SupJavHistoryRepo,
) : ViewModel()
