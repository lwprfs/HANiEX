package com.yenaly.han1meviewer.SitesHub.AzNude.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.AzNude.data.repository.AzNudeHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AzNudeHistoryViewModel @Inject constructor(
    val repo: AzNudeHistoryRepo,
) : ViewModel()
