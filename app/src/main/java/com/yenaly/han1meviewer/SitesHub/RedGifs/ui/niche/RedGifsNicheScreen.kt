package com.yenaly.han1meviewer.SitesHub.RedGifs.ui.niche

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsImageLoader
import com.yenaly.han1meviewer.SitesHub.RedGifs.common.RedGifsSession
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsNiche
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.model.RedGifsUser
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsAuth
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsFeedSource
import com.yenaly.han1meviewer.SitesHub.RedGifs.data.remote.RedGifsRepo
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.browse.RedGifsUserRow
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsChoiceRow
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsFeedContent
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.RedGifsNicheOrders
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.feed.rememberHasImages
import com.yenaly.han1meviewer.SitesHub.RedGifs.ui.navigation.LocalRedGifsActions
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SiteBackButton
import com.yenaly.han1meviewer.ui.component.SiteEmptyContent
import com.yenaly.han1meviewer.ui.component.SiteTopAppBar
import com.yenaly.han1meviewer.ui.component.social.CollapsingProfileLayout
import com.yenaly.han1meviewer.ui.component.social.SocialActionButton
import com.yenaly.han1meviewer.ui.component.social.SocialButtonStyle
import com.yenaly.han1meviewer.ui.component.social.SocialChip
import com.yenaly.han1meviewer.ui.component.social.SocialDefaults
import com.yenaly.han1meviewer.ui.component.social.SocialProfileHeader
import com.yenaly.han1meviewer.ui.component.social.SocialStat
import com.yenaly.han1meviewer.ui.component.social.SocialTabRow
import com.yenaly.han1meviewer.ui.component.social.SocialTagFlow
import kotlinx.coroutines.launch

private const val TAB_GIFS = "gifs"
private const val TAB_IMAGES = "images"
private const val TAB_CREATORS = "creators"

/**
 * Niche page laid out like a creator profile: header (about, stats, subscribe) with
 * GIFs / Images / Creators tabs underneath, all on one page.
 */
@Composable
fun RedGifsNicheScreen(
    id: String,
    title: String,
    onBack: () -> Unit,
    onLogin: () -> Unit,
) {
    val context = LocalContext.current
    val imageLoader = remember { RedGifsImageLoader.get(context) }
    val scope = rememberCoroutineScope()
    val actions = LocalRedGifsActions.current
    val epoch by RedGifsSession.epoch.collectAsStateWithLifecycle()
    val loginRequired = stringResource(R.string.site_shorts_login_required)
    val actionFailed = stringResource(R.string.site_shorts_action_failed)

    var niche by remember(id) { mutableStateOf<RedGifsNiche?>(RedGifsRepo.cachedNiche(id)) }
    var subscribed by remember(id) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var related by remember(id) { mutableStateOf<List<RedGifsNiche>>(emptyList()) }
    var creators by remember(id) { mutableStateOf<List<RedGifsUser>?>(null) }
    var tabKey by rememberSaveable(id) { mutableStateOf(TAB_GIFS) }
    val hasImages = rememberHasImages(RedGifsFeedSource.Niche(id), id)
    var order by rememberSaveable(id) { mutableStateOf(RedGifsNicheOrders.first().key) }

    LaunchedEffect(id) {
        RedGifsRepo.niche(id).onSuccess { niche = it }
        RedGifsRepo.relatedNiches(id).onSuccess { related = it }
        RedGifsRepo.nicheTopCreators(id).onSuccess { creators = it }.onFailure { creators = emptyList() }
    }
    LaunchedEffect(id, epoch) {
        subscribed = RedGifsRepo.subscribedNicheIds().contains(id)
    }

    val n = niche
    val shownName = n?.name ?: title.ifBlank { id }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SiteTopAppBar(
                title = { Text(shownName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { SiteBackButton(onClick = onBack) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val toggleSubscribe: () -> Unit = {
                if (!RedGifsAuth.isLoggedIn) {
                    GlobalToasts.show(loginRequired, level = GlobalToasts.ToastLevel.ERROR)
                    onLogin()
                } else if (!busy) {
                    busy = true
                    val want = !subscribed
                    scope.launch {
                        RedGifsRepo.setNicheSubscribed(id, want)
                            .onSuccess { subscribed = want }
                            .onFailure {
                                GlobalToasts.show(it.message ?: actionFailed, level = GlobalToasts.ToastLevel.ERROR)
                            }
                        busy = false
                    }
                }
            }
            val tabs = buildList {
                add(TAB_GIFS to stringResource(R.string.redgifs_search_gifs))
                if (hasImages) add(TAB_IMAGES to stringResource(R.string.redgifs_tab_images))
                if (creators?.isEmpty() != true) add(TAB_CREATORS to stringResource(R.string.redgifs_creators))
            }
            val tab = tabs.firstOrNull { it.first == tabKey }?.first ?: TAB_GIFS

            CollapsingProfileLayout(
                modifier = Modifier.fillMaxSize(),
                header = {
                    SocialProfileHeader(
                        name = shownName,
                        avatarUrl = n?.thumbnailUrl,
                        avatarShape = SocialDefaults.CommunityAvatarShape,
                        bio = n?.description?.takeIf { it.isNotBlank() },
                        chips = n?.preferences.orEmpty().map { SocialChip(it.replaceFirstChar { c -> c.uppercase() }) },
                        imageLoader = imageLoader,
                        isCommunity = true,
                        actions = {
                            SocialActionButton(
                                label = stringResource(
                                    if (subscribed) R.string.site_subscribed else R.string.site_subscribe
                                ),
                                onClick = toggleSubscribe,
                                style = if (subscribed) SocialButtonStyle.Tonal else SocialButtonStyle.Primary,
                                loading = busy,
                                modifier = Modifier.weight(1f),
                            )
                        },
                        stats = if (n == null) emptyList() else listOf(
                            SocialStat(stringResource(R.string.redgifs_subscribers), n.subscribers),
                            SocialStat(stringResource(R.string.redgifs_posts), n.gifs),
                        ),
                        extra = if (n == null || (n.tags.isEmpty() && related.isEmpty())) null else {
                            {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SocialTagFlow(n.tags.take(14), prefix = "#", onClick = { actions.openTag(it) })
                                    if (related.isNotEmpty()) {
                                        Text(
                                            stringResource(R.string.redgifs_related_niches),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        SocialTagFlow(
                                            related.take(8).map { it.name },
                                            onClick = { name ->
                                                related.firstOrNull { it.name == name }?.let { actions.openNiche(it.id, it.name) }
                                            },
                                        )
                                    }
                                }
                            }
                        },
                    )
                },
                pinned = {
                    SocialTabRow(
                        labels = tabs.map { it.second },
                        selectedIndex = tabs.indexOfFirst { it.first == tab }.coerceAtLeast(0),
                        onSelect = { tabKey = tabs[it].first },
                        community = true,
                    )
                },
            ) {
                when (tab) {
                    TAB_CREATORS -> NicheCreators(creators, onOpen = { actions.openCreator(it.username) })
                    else -> Column(Modifier.fillMaxSize()) {
                        RedGifsChoiceRow(RedGifsNicheOrders, order, onSelect = { order = it })
                        key(tab, order) {
                            RedGifsFeedContent(
                                source = RedGifsFeedSource.Niche(id),
                                onLogin = onLogin,
                                images = tab == TAB_IMAGES,
                                order = order,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NicheCreators(creators: List<RedGifsUser>?, onOpen: (RedGifsUser) -> Unit) {
    when {
        creators == null -> com.yenaly.han1meviewer.ui.component.SiteLoadingContent()
        creators.isEmpty() -> SiteEmptyContent(hint = stringResource(R.string.redgifs_empty))
        else -> LazyColumn(Modifier.fillMaxSize()) {
            items(creators, key = { it.username }) { user -> RedGifsUserRow(user) { onOpen(user) } }
        }
    }
}
