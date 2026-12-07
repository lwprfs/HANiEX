package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.creator

import com.yenaly.han1meviewer.ui.component.social.SocialActionButton
import com.yenaly.han1meviewer.ui.component.social.SocialButtonStyle
import com.yenaly.han1meviewer.ui.component.social.SocialLinkFlow
import com.yenaly.han1meviewer.ui.component.social.CollapsingProfileLayout
import com.yenaly.han1meviewer.ui.component.social.SocialProfileHeader
import com.yenaly.han1meviewer.ui.component.social.SocialStat
import com.yenaly.han1meviewer.ui.component.social.SocialTabRow
import com.yenaly.han1meviewer.ui.component.social.SocialTagFlow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import com.yenaly.han1meviewer.ui.component.SiteChipRow
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.LocalRedGifsActions
import androidx.compose.runtime.key
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsSession
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsUser
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsFeedSource
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsChoiceRow
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsCreatorFeedOrders
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsFeedContent
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsTagFilter
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.rememberHasImages
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteAvatar
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteSubscribeButton
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.SiteVerifiedBadge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RedGifsCreatorScreen(
    name: String,
    onBack: () -> Unit,
    onLogin: () -> Unit,
) {
    val context = LocalContext.current
    val imageLoader = remember { RedGifsImageLoader.get(context) }
    val scope = rememberCoroutineScope()
    val epoch by RedGifsSession.instance().epoch.collectAsStateWithLifecycle()
    val loginRequired = stringResource(R.string.site_shorts_login_required)
    val actionFailed = stringResource(R.string.site_shorts_action_failed)

    var user by remember(name) { mutableStateOf<RedGifsUser?>(RedGifsRepo.instance().cachedUser(name)) }
    var following by remember(name) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var socials by remember(name) { mutableStateOf<List<String>>(emptyList()) }
    var creatorTags by remember(name) { mutableStateOf<List<String>>(emptyList()) }
    var imageTags by remember(name) { mutableStateOf<List<String>>(emptyList()) }
    var tabKey by rememberSaveable(name) { mutableStateOf("gifs") }
    var order by rememberSaveable(name) { mutableStateOf(RedGifsCreatorFeedOrders.first().key) }
    var selectedTags by rememberSaveable(name) { mutableStateOf(emptyList<String>()) }
    val hasImages = rememberHasImages(RedGifsFeedSource.Creator(name), name)
    val actions = LocalRedGifsActions.current
    val pinsLabel = stringResource(R.string.redgifs_pinned)
    val gifsLabel = stringResource(R.string.redgifs_search_gifs)
    val imagesLabel = stringResource(R.string.redgifs_tab_images)

    LaunchedEffect(name) {
        RedGifsRepo.instance().user(name).onSuccess { user = it }
        RedGifsRepo.instance().socials(name).onSuccess { socials = it }
        RedGifsRepo.instance().creatorTags(name, "gifs").onSuccess { creatorTags = it.take(40) }
        RedGifsRepo.instance().creatorTags(name, "images").onSuccess { imageTags = it.take(40) }
    }
    LaunchedEffect(name, epoch) {
        following = RedGifsRepo.instance().followingNames().contains(name.lowercase())
    }

    LaunchedEffect(name) {
        while (true) {
            delay(1000)
            if (!busy && RedGifsAuth.instance().isLoggedIn) following = RedGifsRepo.instance().isFollowingCached(name)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val u = user
            val toggleFollow: () -> Unit = {
                if (!RedGifsAuth.instance().isLoggedIn) {
                    GlobalToasts.show(loginRequired, level = GlobalToasts.ToastLevel.ERROR)
                    onLogin()
                } else if (!busy) {
                    busy = true
                    val want = !following
                    scope.launch {
                        RedGifsRepo.instance().setFollowing(name, want)
                            .onSuccess { following = want }
                            .onFailure {
                                GlobalToasts.show(it.message ?: actionFailed, level = GlobalToasts.ToastLevel.ERROR)
                            }
                        busy = false
                    }
                }
            }
            val viewsLikes = listOfNotNull(
                u?.views?.takeIf { it > 0 }?.let { stringResource(R.string.redgifs_dash_views, it) },
                u?.likes?.takeIf { it > 0 }?.let { stringResource(R.string.redgifs_dash_likes, it) },
            ).joinToString(" · ")
            val shownName = u?.displayName?.takeIf { it.isNotBlank() && !it.equals(name, true) }

            CollapsingProfileLayout(
                modifier = Modifier.fillMaxSize(),
                header = {
                SocialProfileHeader(
                    name = shownName ?: u?.username ?: name,
                    username = "@${u?.username ?: name}".takeIf { shownName != null },
                    avatarUrl = u?.avatarUrl,
                    verified = u?.verified == true,
                    bio = u?.description?.takeIf { it.isNotBlank() },
                    metaLines = listOf(viewsLikes),
                    imageLoader = imageLoader,
                    actions = {
                        SocialActionButton(
                            label = stringResource(
                                if (following) R.string.site_subscribed else R.string.site_subscribe
                            ),
                            onClick = toggleFollow,
                            style = if (following) SocialButtonStyle.Tonal else SocialButtonStyle.Primary,
                            loading = busy,
                            modifier = Modifier.weight(1f),
                        )
                    },
                    stats = if (u == null) emptyList() else listOf(
                        SocialStat(stringResource(R.string.redgifs_followers), u.followers),
                        SocialStat(stringResource(R.string.site_following), u.following),
                        SocialStat(stringResource(R.string.redgifs_search_gifs), u.gifs),
                    ),
                    extra = if (socials.isEmpty()) null else {
                        {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SocialLinkFlow(
                                    socials.take(4).map { url ->
                                        url.removePrefix("https://").removePrefix("http://")
                                            .removePrefix("www.").substringBefore('/') to url
                                    },
                                )
                            }
                        }
                    },
                )
                },
                pinned = {
                    val tabs = buildList {
                        add("gifs" to gifsLabel)
                        if (hasImages) add("images" to imagesLabel)
                        add("pins" to pinsLabel)
                    }
                    SocialTabRow(
                        labels = tabs.map { it.second },
                        selectedIndex = tabs.indexOfFirst { it.first == tabKey }.coerceAtLeast(0),
                        onSelect = { tabKey = tabs[it].first },
                    )
                },
            ) {
                val tab = if (tabKey == "images" && !hasImages) "gifs" else tabKey
                LaunchedEffect(tab) { selectedTags = emptyList() }
                Column(Modifier.fillMaxSize()) {
                    if (tab != "pins") {
                        RedGifsChoiceRow(RedGifsCreatorFeedOrders, order, onSelect = { order = it })
                        RedGifsTagFilter(
                            tags = if (tab == "images") imageTags else creatorTags,
                            selected = selectedTags,
                            onToggle = { t ->
                                selectedTags = if (t in selectedTags) selectedTags - t else selectedTags + t
                            },
                            onClear = { selectedTags = emptyList() },
                        )
                    }
                    key(tab, order, selectedTags) {
                        RedGifsFeedContent(
                            source = if (tab == "pins") RedGifsFeedSource.Pins(name) else RedGifsFeedSource.Creator(name),
                            onLogin = onLogin,
                            images = tab == "images",
                            order = order.takeIf { tab != "pins" },
                            tags = if (tab == "pins") emptyList() else selectedTags,
                        )
                    }
                }
            }
        }
    }
}

private fun compactCount(n: Long): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000.0)
    n >= 1_000 -> String.format("%.1fK", n / 1_000.0)
    else -> n.toString()
}
