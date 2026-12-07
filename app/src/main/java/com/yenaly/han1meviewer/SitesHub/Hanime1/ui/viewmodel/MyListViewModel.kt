package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.yenaly.han1meviewer.base.BaseViewModel
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.mylist.FavSubViewModel
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.mylist.WatchLaterSubViewModel
import com.yenaly.han1meviewer.util.unsafeLazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import javax.inject.Provider

@HiltViewModel
class MyListViewModel @Inject constructor(
    @ApplicationContext application: Context,
    watchLaterProvider: Provider<WatchLaterSubViewModel>,
    favProvider: Provider<FavSubViewModel>,
) : BaseViewModel(application) {

    val watchLater by unsafeLazy { adopt(watchLaterProvider.get()) }
    val fav by unsafeLazy { adopt(favProvider.get()) }
}
