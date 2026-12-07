package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel

import android.app.Application
import com.yenaly.han1meviewer.base.BaseViewModel
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.mylist.FavSubViewModel
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.mylist.WatchLaterSubViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MyListViewModel @Inject constructor(application: Application) : BaseViewModel(application) {

    val watchLater by sub<WatchLaterSubViewModel>()
    val fav by sub<FavSubViewModel>()
}
