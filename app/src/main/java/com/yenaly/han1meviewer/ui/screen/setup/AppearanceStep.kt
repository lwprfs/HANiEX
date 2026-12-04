package com.yenaly.han1meviewer.ui.screen.setup

import android.content.res.Resources
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.UiDensity
import com.yenaly.han1meviewer.UiStyle
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.logic.setup.AppearanceDraft
import com.yenaly.han1meviewer.ui.theme.AppTypography
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.ui.theme.densityFor
import com.yenaly.han1meviewer.ui.theme.shapesFor

/** Step 5: theme, accent, shape style, font size, density and animations with a live preview. */
@Composable
fun AppearanceStep(vm: SetupViewModel) {
    val d = vm.appearance
    val systemDark = isSystemInDarkTheme()
    val previewDark = when (d.darkMode) {
        "always_on" -> true
        "always_off" -> false
        else -> systemDark
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SetupHeading(title = stringResource(R.string.setup_appearance_title))
        AppearancePreview(d, previewDark)

        SetupLabel(stringResource(R.string.setup_theme))
        SetupChoiceChips(
            options = listOf("follow_system", "always_off", "always_on"),
            selected = d.darkMode,
            onSelect = { v -> vm.updateAppearance { it.copy(darkMode = v) } },
            label = {
                stringResource(
                    when (it) {
                        "always_on" -> R.string.setup_theme_dark
                        "always_off" -> R.string.setup_theme_light
                        else -> R.string.setup_theme_system
                    }
                )
            },
        )

        SetupLabel(stringResource(R.string.setup_accent))
        val presets = ThemeColorPreset.entries.filter {
            it != ThemeColorPreset.SYSTEM || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            presets.forEach { preset ->
                val color = presetColorScheme(preset, previewDark).primary
                val selected = preset.key == d.themeColor
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color)
                        .clickable { vm.updateAppearance { it.copy(themeColor = preset.key) } },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(preset.displayNameRes),
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }

        SetupLabel(stringResource(R.string.setup_ui_style))
        SetupChoiceChips(
            options = UiStyle.entries,
            selected = d.uiStyle,
            onSelect = { v -> vm.updateAppearance { it.copy(uiStyle = v) } },
            label = {
                stringResource(
                    when (it) {
                        UiStyle.DEFAULT -> R.string.setup_style_default
                        UiStyle.MODERN -> R.string.setup_style_modern
                        UiStyle.MINIMAL -> R.string.setup_style_minimal
                    }
                )
            },
        )

        SetupLabel(stringResource(R.string.setup_font_size))
        SetupChoiceChips(
            options = AppFontScale.entries,
            selected = d.fontScale,
            onSelect = { v -> vm.updateAppearance { it.copy(fontScale = v) } },
            label = { stringResource(it.displayNameRes) },
        )

        SetupLabel(stringResource(R.string.setup_density))
        SetupChoiceChips(
            options = UiDensity.entries,
            selected = d.uiDensity,
            onSelect = { v -> vm.updateAppearance { it.copy(uiDensity = v) } },
            label = {
                stringResource(
                    when (it) {
                        UiDensity.COMPACT -> R.string.setup_density_compact
                        UiDensity.COMFORTABLE -> R.string.setup_density_comfortable
                        UiDensity.SPACIOUS -> R.string.setup_density_spacious
                    }
                )
            },
        )

        SetupSwitchRow(
            title = stringResource(R.string.setup_animations),
            summary = stringResource(R.string.setup_animations_sum),
            checked = d.animationsEnabled,
            onCheckedChange = { v -> vm.updateAppearance { it.copy(animationsEnabled = v) } },
        )
    }
}

/** A miniature screen rendered with the draft's colours, shapes, density and font size. */
@Composable
private fun AppearancePreview(d: AppearanceDraft, dark: Boolean) {
    val scheme = presetColorScheme(ThemeColorPreset.fromKey(d.themeColor), dark)
    val systemMetrics = Resources.getSystem().displayMetrics
    val fontScale = remember(d.fontScale) {
        AppFontScale.resolve(Resources.getSystem().configuration.fontScale, d.fontScale)
    }
    val density = remember(d.uiDensity, fontScale) {
        densityFor(systemMetrics.density, fontScale, d.uiDensity)
    }
    CompositionLocalProvider(LocalDensity provides density) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = shapesFor(d.uiStyle)) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Menu, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                        Text(
                            stringResource(R.string.hanime_app_name),
                            modifier = Modifier.padding(start = 12.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.setup_preview_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.setup_preview_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = {}) { Text(stringResource(R.string.setup_preview_button), maxLines = 1) }
                        AssistChip(onClick = {}, label = { Text(stringResource(R.string.setup_preview_chip), maxLines = 1) })
                    }
                }
            }
        }
    }
}
