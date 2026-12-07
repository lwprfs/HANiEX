package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.logic.dao.download.HanimeDownloadDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Gives the download settings screen the download DAO without a static database lookup. */
@HiltViewModel
class DownloadSettingsViewModel @Inject constructor(
    val hanimeDownloadDao: HanimeDownloadDao,
) : ViewModel()
