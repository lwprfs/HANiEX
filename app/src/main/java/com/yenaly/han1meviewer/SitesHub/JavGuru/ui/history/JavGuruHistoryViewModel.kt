package com.yenaly.han1meviewer.SitesHub.JavGuru.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.repository.JavGuruHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class JavGuruHistoryViewModel @Inject constructor(
    val repo: JavGuruHistoryRepo,
) : ViewModel()
