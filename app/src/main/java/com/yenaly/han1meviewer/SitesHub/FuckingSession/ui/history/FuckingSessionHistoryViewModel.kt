package com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.repository.FuckingSessionHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FuckingSessionHistoryViewModel @Inject constructor(
    val repo: FuckingSessionHistoryRepo,
) : ViewModel()
