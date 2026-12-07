package com.yenaly.han1meviewer.SitesHub.RouVideo.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.repository.RouVideoHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class RouVideoHistoryViewModel @Inject constructor(
    val repo: RouVideoHistoryRepo,
) : ViewModel()
