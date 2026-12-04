package com.yenaly.han1meviewer.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType

/**
 * Groups of websites shown in the setup wizard and in the "Available sites" setting.
 * The order of [sites] is the order they are displayed in.
 */
enum class SiteCategory(
    @StringRes val titleRes: Int,
    @DrawableRes val badgeRes: Int,
    val sites: List<SiteType>,
) {
    ANIME_HENTAI(
        R.string.site_category_anime, R.drawable.badge_site_category_anime,
        listOf(SiteType.HANIME, SiteType.HENTAIMAMA),
    ),
    JAV(
        R.string.site_category_jav, R.drawable.badge_site_category_jav,
        listOf(SiteType.JAVCHU, SiteType.MISSAV, SiteType.SUPJAV, SiteType.JAVMOST, SiteType.WUMAOBI),
    ),
    ONION(
        R.string.site_category_onion, R.drawable.badge_site_category_onion,
        listOf(SiteType.ONAIR, SiteType.STRAWBERRY),
    ),
    CREATOR(
        R.string.site_category_creator, R.drawable.badge_site_category_creator,
        listOf(SiteType.COOMER, SiteType.LEAKGALLERY, SiteType.FAPFOLDER),
    ),
    GALLERY_COSPLAY(
        R.string.site_category_gallery, R.drawable.badge_site_category_gallery,
        listOf(
            SiteType.BUONDUA, SiteType.BLINKGIRL, SiteType.COSPLAYTELE, SiteType.COSER,
            SiteType.COSPLAYBOOBS, SiteType.STRAWBERRYFIELDS,
        ),
    ),
    GIF_SHORTS(
        R.string.site_category_gif, R.drawable.badge_site_category_gif,
        listOf(SiteType.REDGIFS),
    ),
    VIDEO_PLATFORM(
        R.string.site_category_video, R.drawable.badge_site_category_video,
        listOf(
            SiteType.ROUVIDEO, SiteType.XHAMSTER, SiteType.XXXTUBE, SiteType.FULLVIDEOS,
            SiteType.FUCKINGSESSION, SiteType.HORNYSIMP, SiteType.THOTVID,
        ),
    );

    companion object {
        /** Category of [site]; sites missing from every list fall back to [VIDEO_PLATFORM]. */
        fun of(site: SiteType): SiteCategory =
            entries.firstOrNull { site in it.sites } ?: VIDEO_PLATFORM
    }
}

fun SiteType.siteCategory(): SiteCategory = SiteCategory.of(this)

data class SiteCategoryGroup(
    val category: SiteCategory,
    val options: List<SiteSwitchOption>,
)

/** Splits [options] into non-empty category groups, keeping the category's own site order. */
fun groupSitesByCategory(
    options: List<SiteSwitchOption> = DefaultSiteSwitchOptions,
): List<SiteCategoryGroup> {
    val grouped = options.groupBy { it.siteType.siteCategory() }
    return SiteCategory.entries.mapNotNull { category ->
        val list = grouped[category] ?: return@mapNotNull null
        val order = category.sites
        SiteCategoryGroup(
            category = category,
            options = list.sortedBy { order.indexOf(it.siteType).let { i -> if (i < 0) Int.MAX_VALUE else i } },
        )
    }
}

/** Small coloured rounded badge for a category. */
@Composable
fun SiteCategoryBadge(category: SiteCategory, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Image(
        painter = painterResource(category.badgeRes),
        contentDescription = stringResource(category.titleRes),
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3)),
    )
}

/** Section header: badge, category name and a "x of y" / "n sites" pill. */
@Composable
fun SiteCategoryHeader(
    category: SiteCategory,
    enabledCount: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SiteCategoryBadge(category)
        Text(
            text = stringResource(category.titleRes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Text(
                text = "$enabledCount/$total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}
