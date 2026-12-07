package com.yenaly.han1meviewer.SitesHub.PerverZija.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.repository.PerverZijaHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PerverZijaHistoryViewModel @Inject constructor(
    val repo: PerverZijaHistoryRepo,
) : ViewModel()
