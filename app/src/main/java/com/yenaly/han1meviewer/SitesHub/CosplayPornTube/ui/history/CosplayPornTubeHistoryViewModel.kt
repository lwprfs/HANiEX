package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.repository.CosplayPornTubeHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CosplayPornTubeHistoryViewModel @Inject constructor(
    val repo: CosplayPornTubeHistoryRepo,
) : ViewModel()
