package com.yenaly.han1meviewer.SitesHub.CandidShiny.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.repository.CandidShinyHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CandidShinyHistoryViewModel @Inject constructor(
    val repo: CandidShinyHistoryRepo,
) : ViewModel()
