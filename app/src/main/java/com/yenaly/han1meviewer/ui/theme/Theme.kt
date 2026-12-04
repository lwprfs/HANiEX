package com.yenaly.han1meviewer.ui.theme

import android.app.Activity
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.UiDensity
import com.yenaly.han1meviewer.UiStyle
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.yenaly.han1meviewer.AppearancePreferences
import com.yenaly.han1meviewer.base.AppDisplayDensity
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.base.AppLocale
import com.yenaly.han1meviewer.base.displayRealWidthPx
import com.yenaly.han1meviewer.util.findActivityOrNull

@Composable
fun HanimeTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val appearance by AppearancePreferences.state.collectAsState()
    val configuration = LocalConfiguration.current
    val isDark = darkTheme ?: when (appearance.darkMode) {
        "always_on" -> true
        "always_off" -> false

        else -> (Resources.getSystem().configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val presetColorScheme = when (val preset = ThemeColorPreset.fromKey(appearance.themeColor)) {
        ThemeColorPreset.SYSTEM -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicColorScheme(isDark)
            } else {
                ThemeColorPreset.DEFAULT.colorScheme(isDark)
            }
        }

        else -> preset.colorScheme(isDark)
    }
    val targetColorScheme =
        if (isDark && appearance.pureBlack) presetColorScheme.toPureBlackColorScheme()
        else presetColorScheme
    val colorScheme = animateColorScheme(targetColorScheme)

    val systemMetrics = Resources.getSystem().displayMetrics
    val fontScale = remember(configuration, appearance.fontScale) {
        AppFontScale.resolve(
            Resources.getSystem().configuration.fontScale,
            appearance.fontScale
        )
    }
    val compatEnabled = appearance.ignoreSystemDisplaySize && !LocalInspectionMode.current

    SyncSystemBars(backgroundColor = colorScheme.background)

    val inspection = LocalInspectionMode.current
    val baseContext = LocalContext.current
    val runtimeConfigContext = remember(
        baseContext,
        configuration,
        appearance.language,
        appearance.fontScale,
        appearance.ignoreSystemDisplaySize,
        inspection,
    ) {
        if (inspection) baseContext else AppLocale.wrapForRuntime(baseContext)
    }
    val localContext = remember(baseContext, runtimeConfigContext, inspection) {
        if (inspection) {
            baseContext
        } else {
            AppLocale.configurationContext(baseContext, runtimeConfigContext)
        }
    }

    val runtimeConfiguration = remember(runtimeConfigContext, inspection, configuration) {
        if (inspection) configuration
        else Configuration(runtimeConfigContext.resources.configuration)
    }

    LaunchedEffect(runtimeConfigContext) {
        if (!inspection) {
            AppLocale.applyRuntimeConfiguration(baseContext)
        }
    }

    CompositionLocalProvider(
        LocalContext provides localContext,
        LocalConfiguration provides runtimeConfiguration,
    ) {

        BoxWithConstraints {
            val resolvedDensity = if (compatEnabled) {
                val displayWidthPx = remember(LocalConfiguration.current) {
                    displayRealWidthPx()
                }
                AppDisplayDensity.resolve(
                    currentDensity = systemMetrics.density,
                    windowWidthPx = constraints.maxWidth,
                    displayWidthPx = displayWidthPx,
                    enabled = true,
                )
            } else {
                systemMetrics.density
            }
            val appDensity = remember(resolvedDensity, fontScale, appearance.uiDensity) {
                densityFor(resolvedDensity, fontScale, appearance.uiDensity)
            }
            AppMaterialTheme(
                colorScheme = colorScheme,
                density = appDensity,
                shapes = shapesFor(appearance.uiStyle),
                content = content,
            )
        }
    }
}

@Composable
private fun AppMaterialTheme(
    colorScheme: ColorScheme,
    density: Density,
    shapes: Shapes,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDensity provides density) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content,
        )
    }
}

/**
 * Builds the [Density] for an interface-density choice. dp values are multiplied by
 * [UiDensity.scale] while the font scale is divided by it, so text keeps the exact on-screen size
 * the font-size setting asks for and only spacing, icons and containers grow or shrink.
 */
fun densityFor(baseDensity: Float, fontScale: Float, uiDensity: UiDensity): Density {
    val factor = uiDensity.scale
    return Density(baseDensity * factor, fontScale / factor)
}

/** Shape set for a [UiStyle]; [UiStyle.DEFAULT] is the app's original [AppShapes]. */
fun shapesFor(style: UiStyle): Shapes = when (style) {
    UiStyle.DEFAULT -> AppShapes
    UiStyle.MODERN -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(30.dp),
        extraLarge = RoundedCornerShape(40.dp),
    )

    UiStyle.MINIMAL -> Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(8.dp),
        extraLarge = RoundedCornerShape(12.dp),
    )
}

private val ThemeColorAnimationSpec: AnimationSpec<Color> =
    tween(durationMillis = 320, easing = FastOutSlowInEasing)

private val NoColorAnimationSpec: AnimationSpec<Color> = snap()

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animateSchemeColor(target.primary, "primary"),
    onPrimary = animateSchemeColor(target.onPrimary, "onPrimary"),
    primaryContainer = animateSchemeColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animateSchemeColor(target.onPrimaryContainer, "onPrimaryContainer"),
    inversePrimary = animateSchemeColor(target.inversePrimary, "inversePrimary"),
    secondary = animateSchemeColor(target.secondary, "secondary"),
    onSecondary = animateSchemeColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animateSchemeColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animateSchemeColor(
        target.onSecondaryContainer,
        "onSecondaryContainer"
    ),
    tertiary = animateSchemeColor(target.tertiary, "tertiary"),
    onTertiary = animateSchemeColor(target.onTertiary, "onTertiary"),
    tertiaryContainer = animateSchemeColor(target.tertiaryContainer, "tertiaryContainer"),
    onTertiaryContainer = animateSchemeColor(
        target.onTertiaryContainer,
        "onTertiaryContainer"
    ),
    background = animateSchemeColor(target.background, "background"),
    onBackground = animateSchemeColor(target.onBackground, "onBackground"),
    surface = animateSchemeColor(target.surface, "surface"),
    onSurface = animateSchemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateSchemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateSchemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceTint = animateSchemeColor(target.surfaceTint, "surfaceTint"),
    inverseSurface = animateSchemeColor(target.inverseSurface, "inverseSurface"),
    inverseOnSurface = animateSchemeColor(target.inverseOnSurface, "inverseOnSurface"),
    error = animateSchemeColor(target.error, "error"),
    onError = animateSchemeColor(target.onError, "onError"),
    errorContainer = animateSchemeColor(target.errorContainer, "errorContainer"),
    onErrorContainer = animateSchemeColor(target.onErrorContainer, "onErrorContainer"),
    outline = animateSchemeColor(target.outline, "outline"),
    outlineVariant = animateSchemeColor(target.outlineVariant, "outlineVariant"),
    scrim = animateSchemeColor(target.scrim, "scrim"),
    surfaceBright = animateSchemeColor(target.surfaceBright, "surfaceBright"),
    surfaceDim = animateSchemeColor(target.surfaceDim, "surfaceDim"),
    surfaceContainer = animateSchemeColor(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animateSchemeColor(
        target.surfaceContainerHigh,
        "surfaceContainerHigh"
    ),
    surfaceContainerHighest = animateSchemeColor(
        target.surfaceContainerHighest,
        "surfaceContainerHighest"
    ),
    surfaceContainerLow = animateSchemeColor(target.surfaceContainerLow, "surfaceContainerLow"),
    surfaceContainerLowest = animateSchemeColor(
        target.surfaceContainerLowest,
        "surfaceContainerLowest"
    ),
    primaryFixed = animateSchemeColor(target.primaryFixed, "primaryFixed"),
    primaryFixedDim = animateSchemeColor(target.primaryFixedDim, "primaryFixedDim"),
    onPrimaryFixed = animateSchemeColor(target.onPrimaryFixed, "onPrimaryFixed"),
    onPrimaryFixedVariant = animateSchemeColor(
        target.onPrimaryFixedVariant,
        "onPrimaryFixedVariant"
    ),
    secondaryFixed = animateSchemeColor(target.secondaryFixed, "secondaryFixed"),
    secondaryFixedDim = animateSchemeColor(target.secondaryFixedDim, "secondaryFixedDim"),
    onSecondaryFixed = animateSchemeColor(target.onSecondaryFixed, "onSecondaryFixed"),
    onSecondaryFixedVariant = animateSchemeColor(
        target.onSecondaryFixedVariant,
        "onSecondaryFixedVariant"
    ),
    tertiaryFixed = animateSchemeColor(target.tertiaryFixed, "tertiaryFixed"),
    tertiaryFixedDim = animateSchemeColor(target.tertiaryFixedDim, "tertiaryFixedDim"),
    onTertiaryFixed = animateSchemeColor(target.onTertiaryFixed, "onTertiaryFixed"),
    onTertiaryFixedVariant = animateSchemeColor(
        target.onTertiaryFixedVariant,
        "onTertiaryFixedVariant"
    ),
)

@Composable
private fun animateSchemeColor(target: Color, label: String): Color =
    animateColorAsState(
        targetValue = target,
        // HanimeTheme already collects the appearance state, so a change recomposes through here.
        animationSpec = if (AppearancePreferences.state.value.animationsEnabled) {
            ThemeColorAnimationSpec
        } else {
            NoColorAnimationSpec
        },
        label = label,
    ).value

@Composable
private fun SyncSystemBars(backgroundColor: Color) {
    val lightIcons = backgroundColor.luminance() > 0.5f
    val view = LocalView.current
    if (view.isInEditMode) return
    val activity = view.context.findActivityOrNull<Activity>() ?: return
    LaunchedEffect(lightIcons) {
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = lightIcons
            isAppearanceLightNavigationBars = lightIcons
        }
    }
}

private fun ColorScheme.toPureBlackColorScheme(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF232323),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1B1B1B),
    surfaceContainerHighest = Color(0xFF242424),
)
