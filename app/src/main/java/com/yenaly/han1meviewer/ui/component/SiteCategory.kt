package com.yenaly.han1meviewer.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType

/**
 * Site categories, in display order.
 *
 * Built-in sites (Hanime / Javchu) are listed here directly; every SitesHub site declares its
 * category in its own `*Descriptor.kt`. The `sites` list also controls ordering inside a
 * category: listed sites come first, everything else follows alphabetically.
 */
enum class SiteCategory(
    @StringRes val titleRes: Int,
    @DrawableRes val badgeRes: Int,
    val color: Color,
    val sites: List<SiteType>,
) {
    ANIME_HENTAI(
        R.string.site_category_anime, R.drawable.badge_site_category_anime, Color(0xFF8E24AA),
        listOf(SiteType.HANIME, SiteType.HENTAIMAMA),
    ),
    JAV(
        R.string.site_category_jav, R.drawable.badge_site_category_jav, Color(0xFFE53935),
        listOf(SiteType.JAVCHU, SiteType.MISSAV),
    ),

    /** General tube sites (title: "Tube Sites"). */
    VIDEO_PLATFORM(
        R.string.site_category_video, R.drawable.badge_site_category_video, Color(0xFF1E88E5),
        listOf(SiteType.XHAMSTER),
    ),
    AMATEUR_CAM(
        R.string.site_category_amateur, R.drawable.badge_site_category_amateur, Color(0xFF43A047),
        emptyList(),
    ),
    CREATOR(
        R.string.site_category_creator, R.drawable.badge_site_category_creator, Color(0xFFD81B60),
        emptyList(),
    ),
    FETISH(
        R.string.site_category_fetish, R.drawable.badge_site_category_fetish, Color(0xFF6D4C41),
        emptyList(),
    ),
    COSPLAY(
        R.string.site_category_cosplay, R.drawable.badge_site_category_cosplay, Color(0xFFF06292),
        emptyList(),
    ),

    /** Photo albums / galleries (title: "Photo Albums"). */
    GALLERY_COSPLAY(
        R.string.site_category_gallery, R.drawable.badge_site_category_gallery, Color(0xFFFB8C00),
        emptyList(),
    ),
    GIF_SHORTS(
        R.string.site_category_gif, R.drawable.badge_site_category_gif, Color(0xFFE5334B),
        emptyList(),
    ),
    ONION(
        R.string.site_category_onion, R.drawable.badge_site_category_onion, Color(0xFF00897B),
        emptyList(),
    );

    companion object {
        private val builtIn: Map<SiteType, SiteCategory> = mapOf(
            SiteType.HANIME to ANIME_HENTAI,
            SiteType.JAVCHU to JAV,
        )

        fun of(site: SiteType): SiteCategory =
            builtIn[site]
                ?: com.yenaly.han1meviewer.sites.SiteRegistry.getOrNull(site)?.category
                ?: VIDEO_PLATFORM
    }
}

fun SiteType.siteCategory(): SiteCategory = SiteCategory.of(this)

data class SiteCategoryGroup(
    val category: SiteCategory,
    val options: List<SiteSwitchOption>,
)

fun groupSitesByCategory(
    options: List<SiteSwitchOption> = DefaultSiteSwitchOptions,
): List<SiteCategoryGroup> {
    val grouped = options.groupBy { it.siteType.siteCategory() }
    return SiteCategory.entries.mapNotNull { category ->
        val list = grouped[category] ?: return@mapNotNull null
        val order = category.sites
        SiteCategoryGroup(
            category = category,
            options = list.sortedWith(
                compareBy<SiteSwitchOption> {
                    order.indexOf(it.siteType).let { i -> if (i < 0) Int.MAX_VALUE else i }
                }.thenBy { it.name.lowercase() },
            ),
        )
    }
}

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

/** Small coloured pill naming a site's category (used on site tiles / rows). */
@Composable
fun SiteCategoryTag(category: SiteCategory, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = category.color.copy(alpha = 0.16f),
        contentColor = category.color,
    ) {
        Text(
            text = stringResource(category.titleRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/**
 * Filter / jump chip for a category. [category] == null means "All".
 */
@Composable
fun SiteCategoryChip(
    category: SiteCategory?,
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = category?.color ?: MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = if (category != null) 4.dp else 12.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (category != null) SiteCategoryBadge(category, size = 22.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.outline,
            )
        }
    }
}
