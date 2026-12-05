package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.EpisodeInfo
import com.yenaly.han1meviewer.ui.component.SiteVideoMetaRow
import com.yenaly.han1meviewer.ui.component.SiteVideoTitle

@Composable
fun HentaiMamaEpisodeHandler(
    info: EpisodeInfo,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SiteVideoTitle(title = info.title)

        val rating: Double? = info.rating
        val votes: Int? = info.voteCount
        val ratingText: String? = rating?.let {
            val formatted = if (it % 1.0 == 0.0) it.toInt().toString() else "%.1f".format(it)
            if (votes != null && votes > 0) "$formatted ($votes)" else formatted
        }
        SiteVideoMetaRow(
            likeText = ratingText,
            views = info.views?.toString(),
            date = (info.airedOn?.takeIf { it.isNotBlank() }
                ?.let { stringResource(R.string.hm_aired, it) })
                ?: info.addedOn?.takeIf { it.isNotBlank() }
                    ?.let { stringResource(R.string.hm_added, it) },
        )
    }
}
