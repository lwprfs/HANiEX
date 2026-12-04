package com.yenaly.han1meviewer.ui.screen.setup

import android.content.res.Resources
import android.graphics.drawable.ColorDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yenaly.han1meviewer.AppearancePreferences
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.base.AppFontScale
import com.yenaly.han1meviewer.logic.setup.SetupStep
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import kotlinx.coroutines.launch

/**
 * The first-time setup wizard. Shown once, before the normal application UI.
 *
 * It is one continuous experience: a single progress header, one shared background, and steps
 * that slide into each other. All choices are drafts inside [SetupViewModel] until the user
 * finishes on the review screen.
 *
 * @param onFinished called once setup is complete. The result is null when the user chose to set
 * everything up later (nothing was applied).
 */
@Composable
fun SetupWizardHost(
    activity: FragmentActivity,
    onFinished: (SetupFinishResult?) -> Unit,
) {
    val vm: SetupViewModel = viewModel()
    val accent = presetColorScheme(ThemeColorPreset.fromKey(vm.appearance.themeColor), dark = true)
    val scheme = remember(accent) { cinematicColorScheme(accent) }

    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
        CompositionLocalProvider(LocalDensity provides accessibleDensity()) {
            WizardScaffold(vm = vm, activity = activity, onFinished = onFinished)
        }
    }
}

/**
 * The wizard follows the system font size (capped like the "follow system" option, to keep
 * layouts intact) until the user explicitly picked an in-app size.
 */
@Composable
private fun accessibleDensity(): Density {
    val base = LocalDensity.current
    val appearance by AppearancePreferences.state.collectAsState()
    val explicit = Preferences.preferenceSp.contains(SettingsPreferenceKeys.APP_FONT_SCALE)
    val scale = AppFontScale.resolve(
        Resources.getSystem().configuration.fontScale,
        if (explicit) appearance.fontScale else AppFontScale.System,
    )
    // base already carries the interface-density factor; keep text at its absolute size.
    return Density(base.density, scale / appearance.uiDensity.scale)
}

@Composable
private fun WizardScaffold(
    vm: SetupViewModel,
    activity: FragmentActivity,
    onFinished: (SetupFinishResult?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    val animations = vm.appearance.animationsEnabled
    val step = vm.step
    val busy = vm.backupState is BackupUiState.Reading || vm.backupState is BackupUiState.Restoring
    var showSkipAll by rememberSaveable { mutableStateOf(false) }
    var finishing by rememberSaveable { mutableStateOf(false) }

    val background = MaterialTheme.colorScheme.background
    val view = LocalView.current
    LaunchedEffect(background) {
        // The wizard is always dark: keep window background and system bar icons consistent.
        activity.window.setBackgroundDrawable(ColorDrawable(background.toArgb()))
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    // Keep the live FLAG_SECURE in sync with the draft (also when a skipped step resets it).
    LaunchedEffect(vm.security.screenshotProtection) {
        if (vm.security.screenshotProtection) {
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    BackHandler(enabled = vm.stepIndex > 0 && !busy && !finishing) { vm.back() }

    val finishFailed = stringResource(R.string.setup_finish_failed)
    val finish: () -> Unit = {
        if (!finishing) {
            finishing = true
            vm.finish()
                .onSuccess { onFinished(it) }
                .onFailure {
                    finishing = false
                    showMessage(finishFailed)
                }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B0B12), MaterialTheme.colorScheme.background, Color(0xFF050508))
                )
            ),
    ) {
        AmbientGlow(accent = MaterialTheme.colorScheme.primary, animated = animations)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            if (step != SetupStep.WELCOME) {
                WizardTopBar(
                    stepIndex = vm.stepIndex,
                    step = step,
                    busy = busy,
                    onSkip = {
                        vm.resetStep(step)
                        vm.next()
                    },
                )
            }

            AnimatedContent(
                targetState = vm.stepIndex,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    if (!animations) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(320)) { full -> if (forward) full / 5 else -full / 5 } +
                                fadeIn(tween(320))) togetherWith
                                (slideOutHorizontally(tween(240)) { full -> if (forward) -full / 5 else full / 5 } +
                                        fadeOut(tween(200))) using SizeTransform(clip = false)
                    }
                },
                label = "setupStep",
            ) { index ->
                Box(Modifier.fillMaxSize()) {
                    when (SetupStep.entries[index]) {
                        SetupStep.WELCOME -> WelcomeStep(
                            animated = animations,
                            onGetStarted = vm::next,
                            onSkipAll = { showSkipAll = true },
                        )

                        SetupStep.BACKUP -> BackupStep(vm, showMessage)
                        SetupStep.WEBSITES -> WebsitesStep(vm, showMessage)
                        SetupStep.STORAGE -> StorageStep(vm, showMessage)
                        SetupStep.APPEARANCE -> AppearanceStep(vm)
                        SetupStep.SECURITY -> SecurityStep(vm, activity, showMessage)
                        SetupStep.REVIEW -> ReviewStep(vm)
                    }
                }
            }

            if (step != SetupStep.WELCOME) {
                WizardBottomBar(
                    isReview = step == SetupStep.REVIEW,
                    busy = busy || finishing,
                    onBack = vm::back,
                    onContinue = vm::next,
                    onFinish = finish,
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
        )
    }

    if (showSkipAll) {
        AlertDialog(
            onDismissRequest = { showSkipAll = false },
            title = { Text(stringResource(R.string.setup_skip_all_title)) },
            text = { Text(stringResource(R.string.setup_skip_all_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showSkipAll = false
                    vm.skipSetup()
                    onFinished(null)
                }) { Text(stringResource(R.string.setup_skip_all_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showSkipAll = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun WizardTopBar(
    stepIndex: Int,
    step: SetupStep,
    busy: Boolean,
    onSkip: () -> Unit,
) {
    // The welcome screen is not counted: steps 1..N are the ones with a progress segment.
    val total = SetupStep.entries.size - 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.setup_progress, stepIndex, total) +
                        "  ·  " + stringResource(step.titleRes),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (step.isOptional) {
                TextButton(onClick = onSkip, enabled = !busy) {
                    Text(stringResource(R.string.setup_skip))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(total) { i ->
                val reached = i < stepIndex
                val color by animateColorAsState(
                    targetValue = if (reached) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                    label = "progressSegment",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun WizardBottomBar(
    isReview: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onFinish: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack, enabled = !busy) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            Text(stringResource(R.string.back), modifier = Modifier.padding(start = 6.dp))
        }
        Button(
            onClick = if (isReview) onFinish else onContinue,
            enabled = !busy,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Text(
                text = stringResource(
                    if (isReview) R.string.setup_finish else R.string.setup_continue
                ),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            Icon(
                imageVector = if (isReview) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/** Slow drifting glow behind everything; static when animations are turned off. */
@Composable
private fun AmbientGlow(accent: Color, animated: Boolean) {
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "ambientGlow")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ambientGlowPhase",
        ).value
    } else {
        0.5f
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = size.width * 1.0f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(size.width * (0.15f + 0.25f * phase), size.height * (0.10f + 0.06f * phase)),
                radius = radius,
            ),
            radius = radius,
            center = Offset(size.width * (0.15f + 0.25f * phase), size.height * (0.10f + 0.06f * phase)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * (0.95f - 0.2f * phase), size.height * (0.92f - 0.05f * phase)),
                radius = radius * 0.9f,
            ),
            radius = radius * 0.9f,
            center = Offset(size.width * (0.95f - 0.2f * phase), size.height * (0.92f - 0.05f * phase)),
        )
    }
}
