package clean.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import clean.app.platform.LocalPlatform
import clean.app.platform.Platform
import clean.app.ui.theme.CleanTheme
import clean.app.ui.theme.DEFAULT_TEXT_SCALE

/**
 * The whole app, from the theme down: what Android's `MainActivity` and the iPhone's `MainViewController` both put on screen.
 * [phoneStill] is the phone's own "animations off" setting (Android's animator scale 0): everything is a cut. [reduceMotion] is the iPhone's Reduce Motion
 * (audit round 6, L-14): movement goes and the fades stay, so a page opens by the blink and nothing counts or draws itself in, while what follows the finger
 * (the pager, a sheet's drag, the ruler) still does; the glass and the theme's cross-fade are the user's own. The platform's window work (system bars,
 * launch screen) stays with each platform.
 */
@Composable
fun CleanRoot(model: AppModel, platform: Platform, phoneStill: Boolean, reduceMotion: Boolean = false) {
    val look by model.look.collectAsState()
    val systemDark = isSystemInDarkTheme()
    LaunchedEffect(systemDark) { model.systemDark.value = systemDark }
    // The speed check's fling runs on this composition's frame clock; it is let go with the window (the model outlives it).
    LaunchedEffect(Unit) {
        val clock = coroutineContext[androidx.compose.runtime.MonotonicFrameClock]
        model.frameClock = clock
        try { kotlinx.coroutines.awaitCancellation() } finally { if (model.frameClock === clock) model.frameClock = null }
    }
    // The speed check's start-up: the first frame drawn with the stored data in it, once per process.
    LaunchedEffect(model.loaded) {
        if (model.loaded && model.firstFullFrameAt == null) { androidx.compose.runtime.withFrameNanos { }; model.firstFullFrameAt = platform.uptimeMillis() }
    }
    val textSize by model.textSize.collectAsState()
    val scale = when (textSize) {
        "Smallest" -> 0.72f
        "Small" -> 0.8f
        "Large" -> 1f
        "Largest" -> 1.12f
        else -> DEFAULT_TEXT_SCALE
    }
    val performance by model.performance.collectAsState()
    // Reduce Motion takes the Light tier's motion switches (cards do not grow into pages, no flourishes) and none of its glass.
    val motionTier = if (reduceMotion) Performance.Light else performance
    // The theme cross-fade redraws the whole app twice, so Light has none.
    CleanTheme(look, scale, crossFade = model.loaded && model.flag("ui.motion") && !phoneStill && performance.flourishes) {
        // Glass blurs only on Android 12+, and not with Reduce transparency or the phone's own high-contrast text setting.
        // The performance tier is a floor: Balanced and Light draw glass opaque, and Reduce transparency or the phone's own setting can only add to that.
        val solidGlass = model.flag("glass.reduce", false) || performance.solidGlass || remember(platform) { platform.solidGlassForced }
        val animating = model.flag("ui.motion") && !phoneStill
        androidx.compose.runtime.SideEffect { Motion.moving = animating; MorphProbe.solidGlass = solidGlass; MorphProbe.performance = motionTier; MorphProbe.moving = animating }
        // The iPhone's press is a highlight that fades, not Material's spreading ripple (audit round 11, P-4).
        val onSurface = MaterialTheme.colorScheme.onSurface
        val indication = if (platform.apple) remember(onSurface) { HighlightIndication(onSurface) } else androidx.compose.foundation.LocalIndication.current
        CompositionLocalProvider(androidx.compose.foundation.LocalIndication provides indication, LocalPlatform provides platform, LocalMotion provides (model.flag("ui.motion") && !phoneStill), LocalSolidGlass provides solidGlass, LocalPerformance provides motionTier, LocalHapticTicks provides model.flag("haptic.ticks")) { Surface(Modifier.fillMaxSize()) { App(model) } }
    }
}
