package com.narezany.prism

import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyMaxRefreshRate()
        enableEdgeToEdge()
        setContent {
            PrismApp(window = window)
        }
    }

    /** Picks the highest refresh rate display mode the phone supports. */
    @Suppress("DEPRECATION")
    private fun applyMaxRefreshRate() {
        try {
            val wm = windowManager
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: wm.defaultDisplay
            } else {
                wm.defaultDisplay
            }
            val modes = currentDisplay.supportedModes
            if (modes == null || modes.isEmpty()) return
            val current = currentDisplay.mode
            val sameResolution = modes.filter {
                it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
            }
            val pool = if (sameResolution.isNotEmpty()) sameResolution else modes.toList()
            val best = pool.maxByOrNull { it.refreshRate } ?: return
            val lp = window.attributes
            lp.preferredDisplayModeId = best.modeId
            lp.preferredRefreshRate = best.refreshRate
            window.attributes = lp
        } catch (_: Throwable) {
        }
    }
}

private enum class RootScreen { CALCULATOR, SETTINGS }

@Composable
private fun PrismApp(window: Window) {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember { Prefs(context.applicationContext) }
    val sound = remember { ClickSound() }

    var settings by remember { mutableStateOf(prefs.loadSettings()) }
    var calc by remember {
        mutableStateOf(
            CalcState(
                memory = prefs.memory,
                memorySet = prefs.memorySet,
                history = prefs.loadHistory()
            )
        )
    }
    var screen by remember { mutableStateOf(RootScreen.CALCULATOR) }
    var panel by remember { mutableStateOf<UtilityPanel?>(null) }
    var entranceKey by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose { sound.release() }
    }

    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val dynamicHue: Float? = if (
        settings.style == StylePreset.MATERIAL &&
        settings.dynamicColor &&
        Build.VERSION.SDK_INT >= 31
    ) {
        val systemAccent = if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_500
        colorHue(Color(context.getColor(systemAccent)))
    } else {
        null
    }

    val accent = accentById(settings.accentId).color
    val palette = remember(settings.style, settings.accentId, dark, dynamicHue) {
        buildPalette(settings.style, accent, dark, dynamicHue)
    }

    SideEffect {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    val feedback: () -> Unit = {
        if (settings.haptics) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (settings.sound) {
            sound.click()
        }
    }

    val applyAction: (CalcAction) -> Unit = { action ->
        val previous = calc
        val next = reduce(previous, action, grouping = settings.grouping)
        calc = next
        if (next.memory != previous.memory || next.memorySet != previous.memorySet) {
            prefs.memory = next.memory
            prefs.memorySet = next.memorySet
        }
        if (next.history != previous.history) {
            prefs.saveHistory(next.history)
        }
    }

    val onSettingsChange: (CalcSettings) -> Unit = { next ->
        val styleChanged = next.style != settings.style
        settings = next
        prefs.saveSettings(next)
        if (styleChanged) entranceKey += 1
    }

    BackHandler(enabled = panel != null || screen == RootScreen.SETTINGS) {
        if (panel != null) {
            panel = null
        } else {
            screen = RootScreen.CALCULATOR
        }
    }

    MaterialTheme(colorScheme = schemeFor(palette)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    rootTransition(
                        forward = targetState == RootScreen.SETTINGS,
                        style = settings.style,
                        motion = settings.motion
                    )
                },
                label = "root-screen"
            ) { target ->
                when (target) {
                    RootScreen.CALCULATOR -> CalculatorScreen(
                        calc = calc,
                        settings = settings,
                        palette = palette,
                        entranceKey = entranceKey,
                        onAction = { action ->
                            feedback()
                            applyAction(action)
                        },
                        onOpenHistory = {
                            feedback()
                            panel = UtilityPanel.HISTORY
                        },
                        onOpenUnits = {
                            feedback()
                            panel = UtilityPanel.UNITS
                        },
                        onOpenCurrency = {
                            feedback()
                            panel = UtilityPanel.CURRENCY
                        },
                        onOpenSettings = {
                            feedback()
                            screen = RootScreen.SETTINGS
                        }
                    )

                    RootScreen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        palette = palette,
                        onSettingsChange = onSettingsChange,
                        onBack = { screen = RootScreen.CALCULATOR },
                        onFeedback = feedback
                    )
                }
            }

            UtilityOverlay(
                panel = panel,
                calc = calc,
                settings = settings,
                palette = palette,
                onDismiss = { panel = null },
                onClearHistory = {
                    calc = calc.copy(history = emptyList())
                    prefs.saveHistory(emptyList())
                },
                onPickHistory = { entry ->
                    feedback()
                    applyAction(CalcAction.RecallValue(entry.resultRaw))
                    panel = null
                },
                onFeedback = feedback
            )
        }
    }
}

private fun rootTransition(forward: Boolean, style: StylePreset, motion: MotionLevel): ContentTransform {
    if (motion == MotionLevel.OFF) {
        return fadeIn(tween(1)) togetherWith fadeOut(tween(1))
    }
    val dir = if (forward) 1 else -1
    val enter = scaledDuration(260, motion)
    val exit = scaledDuration(200, motion)
    return when (style) {
        StylePreset.MATERIAL -> {
            (fadeIn(tween(scaledDuration(220, motion))) +
                slideInHorizontally(tween(enter, easing = FastOutSlowInEasing)) { dir * it / 5 }) togetherWith
                (fadeOut(tween(scaledDuration(150, motion))) +
                    slideOutHorizontally(tween(exit, easing = FastOutSlowInEasing)) { -dir * it / 6 })
        }
        StylePreset.GLASS -> {
            (fadeIn(tween(scaledDuration(240, motion))) +
                slideInHorizontally(tween(enter, easing = FastOutSlowInEasing)) { dir * it / 3 }) togetherWith
                (fadeOut(tween(scaledDuration(160, motion))) +
                    slideOutHorizontally(tween(exit)) { -dir * it / 4 })
        }
        StylePreset.NOTHING -> {
            (fadeIn(tween(scaledDuration(120, motion))) +
                slideInHorizontally(tween(enter)) { dir * it }) togetherWith
                (fadeOut(tween(scaledDuration(100, motion))) +
                    slideOutHorizontally(tween(exit)) { -dir * it })
        }
    }
}
