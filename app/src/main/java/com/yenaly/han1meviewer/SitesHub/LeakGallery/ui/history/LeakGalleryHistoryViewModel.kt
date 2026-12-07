package com.yenaly.han1meviewer.SitesHub.LeakGallery.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.LeakGallery.data.repository.LeakGalleryHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LeakGalleryHistoryViewModel @Inject constructor(
    val repo: LeakGalleryHistoryRepo,
) : ViewModel()
