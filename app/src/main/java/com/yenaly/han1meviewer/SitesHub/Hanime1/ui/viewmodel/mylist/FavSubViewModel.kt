package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.viewmodel.mylist

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.MyListItems
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.MyListType
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.WebsiteState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

class FavSubViewModel @Inject constructor(@ApplicationContext application: Context) : MyListSubViewModel(application) {

    var favVideoPage = 1
    private var csrfToken: String? = null

    val favVideoStateFlow: StateFlow<PageLoadingState<MyListItems<HanimeInfo>>> = itemsStateFlow.asStateFlow()
    val favVideoFlow: StateFlow<List<HanimeInfo>> = itemsFlow.asStateFlow()

    fun getMyFavVideoItems(userId: String, page: Int) {
        loadItems(MyListType.FAV_VIDEO, userId, page) { csrfToken = it.csrfToken }
    }

    private val _deleteMyFavVideoFlow = MutableSharedFlow<WebsiteState<Boolean>>()
    val deleteMyFavVideoFlow = _deleteMyFavVideoFlow.asSharedFlow()

    fun deleteMyFavVideo(videoCode: String) {
        deleteItem(
            deleteCall = {
                NetworkRepo.addToMyFavVideo(
                    videoCode = videoCode,
                    likeStatus = true,
                    currentUserId = Preferences.savedUserId,
                    token = csrfToken,
                )
            },
            emitTo = _deleteMyFavVideoFlow,
            identifier = videoCode,
            mapState = { it },
        )
    }

    override fun clearMyListItems() {
        super.clearMyListItems()
        favVideoPage = 1
    }
}
