package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository.BlinkgirlHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class BlinkgirlHistoryViewModel @Inject constructor(
    val repo: BlinkgirlHistoryRepo,
) : ViewModel()
