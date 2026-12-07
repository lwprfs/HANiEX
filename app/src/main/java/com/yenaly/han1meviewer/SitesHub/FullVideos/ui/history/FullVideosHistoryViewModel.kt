package com.yenaly.han1meviewer.SitesHub.FullVideos.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.FullVideos.data.repository.FullVideosHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FullVideosHistoryViewModel @Inject constructor(
    val repo: FullVideosHistoryRepo,
) : ViewModel()
