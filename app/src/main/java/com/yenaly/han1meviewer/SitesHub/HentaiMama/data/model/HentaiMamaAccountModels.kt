package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model

data class HentaiMamaAuthState(
    val loggedIn: Boolean = false,
    val userName: String = "",
    val avatarUrl: String = "",
)

data class HentaiMamaAccountPlaylist(
    val id: String,
    val title: String,
    val url: String,
)

data class HentaiMamaAccountInfo(
    val userId: String,
    val name: String,
    val avatarUrl: String,
    val email: String,
    val nonce: String,
    val joined: String,
    val favoriteSeries: Int,
    val favoriteEpisodes: Int,
    val logoutUrl: String?,
    val playlists: List<HentaiMamaAccountPlaylist>,
    val seriesPublic: Boolean = true,
    val episodesPublic: Boolean = true,
)

data class HentaiMamaAccountEpisode(
    val url: String,
    val slug: String,
    val title: String,
    val thumb: String?,
    val subtitle: String?,
)

data class HentaiMamaAccountPage<T>(
    val items: List<T>,
    val page: Int,
    val hasNext: Boolean,
)

enum class HentaiMamaLibraryTab { SERIES, EPISODES, PLAYLISTS, HISTORY }

enum class HentaiMamaLoginMode(val action: String) {
    LOGIN("log-in"),
    SIGN_UP("sign-up"),
    FORGOT_PASSWORD("lost-password"),

    ACCOUNT("account"),
}

sealed interface HentaiMamaSessionCheck {
    data class LoggedIn(val info: HentaiMamaAccountInfo) : HentaiMamaSessionCheck
    data object LoggedOut : HentaiMamaSessionCheck
    data class Unknown(val error: Throwable) : HentaiMamaSessionCheck
}

class HentaiMamaNotSignedInException : IllegalStateException("Not signed in to HentaiMama")
