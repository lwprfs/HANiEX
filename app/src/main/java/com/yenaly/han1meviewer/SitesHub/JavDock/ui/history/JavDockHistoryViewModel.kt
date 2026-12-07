package com.yenaly.han1meviewer.SitesHub.JavDock.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.JavDock.data.repository.JavDockHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class JavDockHistoryViewModel @Inject constructor(
    val repo: JavDockHistoryRepo,
) : ViewModel()
