package clean.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import clean.app.ui.theme.orange
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.GlassWindowShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.drawBehind
import clean.app.ui.theme.workoutSkin
import clean.core.parseRestPresets
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What a workout's rows do when a set is ticked: the tick's buzz (light, off with Animations off) and the swipes (left removes, with Undo; right does nothing since round 28: a set is finished by its tick box only). */
class Feel(val tick: String = "light", val swipeRight: String = "off", val swipeLeft: String = "delete")

val LocalFeel = compositionLocalOf { Feel() }

/** The set that comes next in the workout, for the rest to name: the card's exercise, the set's place in it and its typed weight and reps, if any. */
class NextSet(val exercise: String, val number: Int, val values: String?) {
    /** "Next: Bench press · set 3 · 85 × 5". */
    fun words(withExercise: Boolean = true) = "Next: " + listOfNotNull(exercise.takeIf { withExercise }, "set $number", values).joinToString(", ")
}

/** [hintOf] gives what the set (card index, item index) will log when ticked, as the row shows it in grey; a value typed in both boxes wins. */
fun nextSetOf(draft: Draft, hintOf: (Int, Int) -> String? = { _, _ -> null }): NextSet? {
    val card = nextBlock(draft) ?: return null
    val block = draft.blocks.getOrNull(card) ?: return null
    val sets = block.items.filterIsInstance<DraftSet>()
    val at = sets.indexOfFirst { !it.done }
    if (at < 0) return null
    val set = sets[at]
    val values = if (set.weight.isNotEmpty() && set.reps.isNotEmpty()) "${set.weight} × ${set.reps}" else hintOf(card, block.items.indexOfFirst { it is DraftSet && !it.done })
    return NextSet(block.exercise, at + 1, values)
}

/** The rest lengths as chips; tapping one starts the rest again at that length. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestPresets(presets: List<Int>, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        for (seconds in presets) CleanChip(selected = false, onClick = { onPick(seconds) }, label = { Text("$seconds s") }, modifier = Modifier.semantics { contentDescription = "Rest again for $seconds seconds" })
    }
}


/**
 * The rest in progress: a glass bar floating at the bottom of the workout, never over it (the full-screen panel is gone, by the user's word,
 * 2026-11-20). The time (tap it for the rest's options, [onOptions]), the next set in words, -15 s, +15 s and Skip, and a thin line draining
 * along its bottom edge. Swiping it down hides it for this rest, following the finger with resistance; a small pill in its place brings it back.
 * It reports its height ([onBarHeight], pixels; 0 when nothing shows) so the list can leave room for it, and sits [above] the number pad when
 * that is up. The top bar's own time stays, and the glow on the edges when a rest runs out.
 */
@Composable
fun RestDisplay(
    model: AppModel, draft: Draft, onOptions: () -> Unit, modifier: Modifier = Modifier, above: androidx.compose.ui.unit.Dp = 0.dp,
    onBarHeight: (Int) -> Unit = {}, solid: Boolean = LocalSolidGlass.current, hintOf: (Int, Int) -> String? = { _, _ -> null }, content: @Composable () -> Unit,
) {
    val running = model.restEnd != null
    // Per rest: the bar was swiped down.
    var hidden by remember(running) { mutableStateOf(false) }
    val motion = LocalMotion.current
    // The last values of a rest, so the bar can fade out showing what it showed.
    val kept = remember { longArrayOf(0, 1) }
    model.restEnd?.let { kept[0] = it; kept[1] = model.restTotal.coerceAtLeast(1).toLong() }
    // Read on every draw: the hints come from the rows and change as the rows do.
    val next = nextSetOf(draft, hintOf)
    // D6: when a rest runs out (not when it is skipped), a soft glow of the accent on the screen's edges fades in and out, about 1.2 s, bar up or not.
    val edge = remember { Animatable(0f) }
    val ranOut = remember { model.restRanOut }
    LaunchedEffect(model.restRanOut) {
        if (model.restRanOut == ranOut || !motion) return@LaunchedEffect
        edge.animateTo(1f, Motion.restGlowIn())
        edge.animateTo(0f, Motion.restGlowOut())
    }
    val accent = clean.app.ui.theme.LocalLook.current.orange
    Box(
        modifier.fillMaxSize().drawWithContent {
            drawContent()
            val lit = edge.value
            if (lit > 0f) {
                val d = 56.dp.toPx()
                val c = accent.copy(alpha = 0.45f * lit)
                val clear = androidx.compose.ui.graphics.Color.Transparent
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c, clear), 0f, d), size = androidx.compose.ui.geometry.Size(size.width, d))
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(clear, c), size.height - d, size.height), Offset(0f, size.height - d), androidx.compose.ui.geometry.Size(size.width, d))
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(c, clear), 0f, d), size = androidx.compose.ui.geometry.Size(d, size.height))
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(clear, c), size.width - d, size.width), Offset(size.width - d, 0f), androidx.compose.ui.geometry.Size(d, size.height))
            }
        },
    ) {
        content()
        // The bar and the pill are floating glass over the page (a sibling drawn after the page, which is the blur source); [solid] is the app's own setting, not the workout page's quiet one.
        androidx.compose.runtime.CompositionLocalProvider(LocalSolidGlass provides solid) {
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = above).onSizeChanged { onBarHeight(it.height) }) {
            AnimatedVisibility(running && !hidden, enter = Motion.appear(motion), exit = Motion.vanish(motion)) {
                RestBar(kept, next, motion, { model.changeRest(it) }, { model.startRest(0) }, { hidden = true }, onOptions, joined = above > 0.dp)
            }
            // The pill that stands in for the hidden bar.
            AnimatedVisibility(running && hidden, enter = Motion.appear(motion), exit = Motion.vanish(motion)) {
                // Reads the clock itself, so only the pill is redrawn each second.
                RestPill(((kept[0] - nowMillis()) / 1000).coerceAtLeast(0)) { hidden = false }
            }
        }
        }
    }
}

/**
 * How much of a rest is left, 1 at its start and 0 at its end, for a line or a ring that drains while it runs ([end] in epoch ms, [totalMillis] its
 * length). It drains in [steps] even steps, the drawn length in pixels, each at its exact moment, and changes only when it reaches the next one: so the
 * screen is drawn again only when the line can be seen to move (a two-minute rest across a 1080-pixel phone is 9 times a second), where following it
 * frame by frame redrew the bar and its blur 60 to 120 times a second for the whole rest (measured on the emulator, 2026-12-03). A change of the
 * rest's end or length (+15 s, -15 s) glides to the new place. With animations off it moves once a second with the clock ([now]); nothing then waits
 * on a frame, so a screen with a rest running still comes to rest. Read the value when drawing, not in composition.
 */
@Composable
internal fun rememberRestLeft(end: Long?, totalMillis: Long, now: Long, steps: Int, motion: Boolean): State<Float> {
    fun at(time: Long) = if (end == null || totalMillis <= 0) 0f else ((end - time) / totalMillis.toFloat()).coerceIn(0f, 1f)
    if (!motion) return rememberUpdatedState(at(now))
    val left = remember { Animatable(at(currentMillis())) }
    LaunchedEffect(end, totalMillis, steps) {
        if (end == null || totalMillis <= 0) { left.snapTo(0f); return@LaunchedEffect }
        val n = steps.coerceAtLeast(1)
        val stepMs = totalMillis.toDouble() / n
        var first = true
        while (true) {
            val remaining = end - currentMillis()
            val stepsLeft = if (remaining <= 0) 0.0 else ceil(remaining / stepMs).coerceAtMost(n.toDouble())
            val target = (stepsLeft / n).toFloat()
            // A jump of more than a step (the rest changed, or the screen came back to it) glides there; the steps themselves are drawn at once.
            if (first && abs(left.value - target) * n > 2f) left.animateTo(target, Motion.short()) else left.snapTo(target)
            first = false
            if (stepsLeft <= 0.0) break
            val untilNext = remaining - (stepsLeft - 1) * stepMs
            delay(untilNext.toLong().coerceAtLeast(16L) + 1)
        }
    }
    return left.asState()
}

/** The bar itself, with E14's swipe: down follows the finger with resistance, then either hides it or springs back. [kept] is the rest's end and its length in seconds. */
@Composable
fun RestBar(kept: LongArray, next: NextSet?, motion: Boolean, onAdd: (Int) -> Unit, onSkip: () -> Unit, onHide: () -> Unit, onOptions: () -> Unit, mark: Modifier = Modifier, joined: Boolean = false) {
    val now = nowMillis()
    val left = ((kept[0] - now) / 1000).coerceAtLeast(0)
    var width by remember { mutableStateOf(0) }
    val drain = rememberRestLeft(kept[0], kept[1] * 1000L, now, width, motion)
    val drag = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var height by remember { mutableStateOf(1) }
    var raw by remember { mutableStateOf(0f) }
    // Round 20: one light tick as the swipe down passes the point where letting go hides the bar.
    val tick = rememberTick()
    var wasFar by remember { mutableStateOf(false) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val limit = with(density) { 120.dp.toPx() }
    val line = with(density) { 3.dp.toPx() }
    val away = with(density) { 80.dp.toPx() }
    val track = MaterialTheme.colorScheme.primary
    val compact = androidx.compose.foundation.layout.PaddingValues(horizontal = Space.m, vertical = Space.xs)
    // 2026-12-25: "+15" flies from its button into the clock and the digits roll up; −15 rolls them down. The rest itself changes on the tap.
    // [was] is what the clock showed then, while it rolls; the places are the clock's and the button's middles, plain holders.
    val flourish = flourishOn()
    var was by remember { mutableStateOf<String?>(null) }
    var less by remember { mutableStateOf(false) }
    val rolled = remember { Animatable(1f) }
    val flown = remember { Animatable(1f) }
    val spots = remember { arrayOf(Offset.Zero, Offset.Zero) }
    val base = remember { arrayOf(Offset.Zero) }
    val turn = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    fun step(by: Int) {
        if (flourish) {
            turn[0]?.cancel()
            was = was ?: clock(left); less = by < 0
            turn[0] = scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                try {
                    rolled.snapTo(0f)
                    if (by > 0) { flown.snapTo(0f); flown.animateTo(1f, Motion.fly()) }
                    rolled.animateTo(1f, Motion.widen())
                } finally { if (turn[0] === coroutineContext[kotlinx.coroutines.Job]) { was = null } }
            }
        }
        onAdd(by)
    }
    // B2 WO-5: over the number pad the bar is the pad's own top strip (full width, no gap, square below), not a second floating card.
    val shape = if (joined) clean.app.ui.theme.SheetTopShape else GlassWindowShape
    Box(
        Modifier.fillMaxWidth().then(if (joined) Modifier else Modifier.padding(horizontal = Space.m, vertical = Space.s)).onSizeChanged { height = it.height.coerceAtLeast(1) }.graphicsLayer { translationY = drag.value }.pointerInput(motion) {
            detectVerticalDragGestures(
                onDragEnd = {
                    val far = drag.value > limit * 0.4f
                    raw = 0f; wasFar = false
                    if (far && !motion) onHide()
                    else scope.launch { if (far) { drag.animateTo(height.toFloat() + away, Motion.leave()); onHide() } else drag.animateTo(0f, Motion.follow()) }
                },
                onDragCancel = { raw = 0f; wasFar = false; scope.launch { drag.animateTo(0f, Motion.follow()) } },
            ) { change, amount ->
                change.consume()
                raw = (raw + amount).coerceAtLeast(0f)
                val shown = if (motion) Motion.rubber(raw, limit) else raw
                val pastIt = shown > limit * 0.4f
                if (pastIt && !wasFar) tick()
                wasFar = pastIt
                scope.launch { drag.snapTo(shown) }
            }
        },
    ) {
        Column(
            Modifier.fillMaxWidth().testTag("rest bar").then(mark).onSizeChanged { width = it.width }.glass(shape, lift = 12.dp).clip(shape)
                .drawBehind { drawRect(track, Offset(0f, size.height - line), androidx.compose.ui.geometry.Size(size.width * drain.value, line)) }
                .padding(start = Space.l, end = Space.s, top = Space.xs, bottom = Space.m),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                Box(Modifier.weight(1f).onPlaced { spots[0] = it.positionInRoot() + Offset(0f, it.size.height / 2f) }, contentAlignment = Alignment.CenterStart) {
                val rolling = was
                Text(
                    clock(left), Modifier.fillMaxWidth().graphicsLayer { alpha = if (rolling != null) 0f else 1f }.clickable(onClickLabel = "Rest options", onClick = onOptions).minTouch().wrapContentHeight(Alignment.CenterVertically)
                        .semantics { contentDescription = "Rest, ${clock(left)} left" },
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                )
                if (rolling != null) RollOverlay(
                    androidx.compose.ui.text.AnnotatedString(rolling), androidx.compose.ui.text.AnnotatedString(clock(left)), { rolled.value },
                    MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.primary), FontWeight.Bold, down = less,
                )
                }
                // B2 WO-6: each button 48 dp tall to the finger, and Skip no louder than the two that adjust, a gap away from +15 s.
                val tall = Modifier.heightIn(min = 48.dp)
                QuietButton("−15 s", { step(-15) }, tall, contentPadding = compact)
                QuietButton("+15 s", { step(15) }, tall.onPlaced { spots[1] = it.positionInRoot() + Offset(0f, it.size.height / 2f) }, contentPadding = compact)
                Spacer(Modifier.width(Space.s))
                QuietButton("Skip", onSkip, tall, contentPadding = compact)
            }
            if (next != null) Text(next.words(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        val flying by remember { androidx.compose.runtime.derivedStateOf { flown.value < 1f } }
        if (flying) Text(
            "+15", Modifier.onPlaced { base[0] = it.parentLayoutCoordinates?.positionInRoot() ?: Offset.Zero }.graphicsLayer {
                val p = flown.value
                val from = spots[1] - base[0] + Offset(12.dp.toPx(), 0f)
                val to = spots[0] - base[0]
                translationX = from.x + (to.x - from.x) * p
                translationY = from.y + (to.y - from.y) * p - size.height / 2f - 14.dp.toPx() * kotlin.math.sin(kotlin.math.PI.toFloat() * p)
                alpha = ((1f - p) * 4f).coerceAtMost(1f)
            },
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun RestPill(left: Long, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(vertical = Space.s), contentAlignment = Alignment.Center) {
        Surface(Modifier.glass(clean.app.ui.theme.PillShape, lift = 8.dp).minTouch().clickable(onClickLabel = "Show the rest", onClick = onClick), shape = clean.app.ui.theme.PillShape, color = androidx.compose.ui.graphics.Color.Transparent) {
            Text("Rest ${clock(left)}", Modifier.padding(horizontal = Space.l, vertical = Space.s), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
