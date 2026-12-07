package com.yenaly.han1meviewer.SitesHub.XXXTube.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.XXXTube.data.repository.XXXTubeHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class XXXTubeHistoryViewModel @Inject constructor(
    val repo: XXXTubeHistoryRepo,
) : ViewModel()
