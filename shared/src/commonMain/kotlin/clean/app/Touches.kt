package clean.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

// The touches of 2026-12-25 (the before and after pages he picked from). Each plays once per tap. By performance tier: what draws many things every
// frame ([DrawScope.drawTabLight], the calendar's ripple) is Full only ([lightOn]); the rest is a flourish (Full and Balanced, [flourishOn]) and a cut in Light.

/** The two states of a control that opens into its own words and closes again, "+" and "✓ Added", Share and "✓ Shared": the width follows, the contents cross over. [turned] is how far the one on its way in or out is from rest (0 there, 1 gone). */
@Composable
fun Opening(open: Boolean, modifier: Modifier = Modifier, content: @Composable (open: Boolean, turned: () -> Float) -> Unit) {
    if (!flourishOn()) { Box(modifier, contentAlignment = Alignment.CenterEnd) { content(open) { 0f } }; return }
    AnimatedContent(
        open, modifier, contentAlignment = Alignment.CenterEnd, label = "opening",
        transitionSpec = { fadeIn(Motion.widen()) togetherWith fadeOut(Motion.quick()) using SizeTransform(clip = false) { _, _ -> Motion.widen() } },
    ) { now ->
        val turned by transition.animateFloat({ Motion.widen() }, label = "turned") { if (it == EnterExitState.Visible) 0f else 1f }
        content(now) { turned }
    }
}

/** The pin going in when an exercise is pinned: up and leaning, then down with a light buzz as it lands and a short line under it. Unpinning lifts it out and lets it settle, with no buzz. */
@Composable
fun Modifier.pinDrop(on: Boolean, line: Color): Modifier {
    val motion = flourishOn()
    val haptic = rememberHaptic()
    val t = remember { Animatable(1f) }
    var into by remember { mutableStateOf(on) }
    var was by remember { mutableStateOf(on) }
    LaunchedEffect(on) {
        if (on == was) return@LaunchedEffect
        was = on; into = on
        if (!motion) { if (on) haptic(Haptic.Tick); return@LaunchedEffect }
        t.snapTo(0f)
        if (on) { t.animateTo(PIN_LANDS, Motion.pinFall()); haptic(Haptic.Tick); t.animateTo(1f, Motion.pinRest()) }
        else t.animateTo(1f, Motion.widen())
    }
    return graphicsLayer {
        val p = t.value
        if (p >= 1f) return@graphicsLayer
        // Up over the first part of the way and down by [PIN_LANDS]; out of the board it only bobs, half as high.
        val up = if (into) { if (p < PIN_LANDS) sin(PI.toFloat() * p / PIN_LANDS) else 0f } else 0.5f * sin(PI.toFloat() * p)
        translationY = -6.dp.toPx() * up
        rotationZ = 18f * up
    }.drawWithContent {
        drawContent()
        // The short line under the pin as it lands, spreading and fading.
        val k = if (into && t.value >= PIN_LANDS) (t.value - PIN_LANDS) / (1f - PIN_LANDS) else 1f
        if (k < 1f) {
            val half = (3 + 6 * k).dp.toPx()
            val y = center.y + 12.dp.toPx()
            drawLine(line.copy(alpha = 1f - k), Offset(center.x - half, y), Offset(center.x + half, y), 1.5.dp.toPx(), StrokeCap.Round)
        }
    }
}

/** The share of the pin's way at which it is in. */
const val PIN_LANDS = 0.7f

/** The bin of a swipe: its lid tips open by [open] (0 shut, 1 open), read in the draw phase, so it follows the finger. */
@Composable
fun BinIcon(tint: Color, open: () -> Float) {
    Box(Modifier.size(24.dp)) {
        Icon(CleanIcons.BinBody, null, tint = tint)
        Icon(CleanIcons.BinLid, null, Modifier.graphicsLayer { transformOrigin = TransformOrigin(19.5f / 24f, 7f / 24f); rotationZ = 32f * open() }, tint = tint)
    }
}

/** The dock's light at [p] (0 to 1) of its way: a small comet runs from slot centre [from] to [to] over the first [LIGHT_LANDS], then dots spread round [to] and fade. */
fun DrawScope.drawTabLight(p: Float, from: Float, to: Float, color: Color) {
    if (p <= 0f || p >= 1f) return
    val y = size.height / 2f
    if (p < LIGHT_LANDS) {
        val q = p / LIGHT_LANDS
        for (i in 0 until 9) {
            val e = Motion.Standard.transform((q - i * 0.035f).coerceIn(0f, 1f))
            drawCircle(color.copy(alpha = 1f - i * 0.1f), (4.6f - i * 0.45f).dp.toPx(), Offset(from + (to - from) * e, y - 20.dp.toPx() * sin(PI.toFloat() * e)))
        }
        return
    }
    val k = (p - LIGHT_LANDS) / (1f - LIGHT_LANDS)
    val reach = 9f * Motion.Decelerate.transform((k * 1.6f).coerceAtMost(1f))
    val fade = (1f - k) * (k * 8f).coerceAtMost(1f)
    val step = 6.dp.toPx()
    for (i in -9..9) for (j in -5..5) {
        val near = 1f - hypot(i.toFloat(), j.toFloat()) / (reach + 0.01f)
        val at = Offset(to + i * step, y + j * step)
        // Inside the capsule only: its ends are round, so a dot past them is left out.
        if (near > 0f && at.x > 0f && at.x < size.width && at.y > 0f && at.y < size.height) drawCircle(color.copy(alpha = 0.75f * near * fade), (0.5f + 1.7f * near).dp.toPx(), at)
    }
}

/** The share of the light's way at which it lands on the tab. */
const val LIGHT_LANDS = 0.22f

/**
 * How much the calendar's square [weeks] weeks back and [days] rows from today is lit when the ripple is [p] of its way (0 to 1): a ring leaves today's square,
 * passes each square once and fades over [RIPPLE_WEEKS] weeks. 0 before, after and beyond, so the first and the last frame are the calendar at rest.
 */
fun rippleAt(p: Float, weeks: Int, days: Int): Float {
    if (p <= 0f || p >= 1f || weeks >= RIPPLE_WEEKS) return 0f
    val front = -2f + (RIPPLE_WEEKS + 4f) * p
    val off = hypot(weeks.toFloat(), days.toFloat()) - front
    if (off <= -2f || off >= 2f) return 0f
    val bell = kotlin.math.cos(off * PI.toFloat() / 4f)
    return bell * bell * (1f - weeks / RIPPLE_WEEKS.toFloat())
}

const val RIPPLE_WEEKS = 17
