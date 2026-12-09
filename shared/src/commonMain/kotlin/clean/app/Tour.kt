package clean.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import clean.app.ui.theme.cardShape
import clean.core.TOUR_STEPS
import clean.core.TourCardPlace
import clean.core.tourCardPlace
import clean.core.tourCardTop
import clean.core.tourSpot
import kotlin.math.roundToInt

/** Marks this part of the screen as one the tour can light (`TourTarget` has the keys); its place in the window is kept up to date in [AppModel.tourTargets]. */
fun Modifier.tourTarget(model: AppModel, key: String): Modifier = onGloballyPositioned {
    val bounds = it.boundsInRoot()
    if (model.tourTargets[key] != bounds) model.tourTargets[key] = bounds
}

/** The dim over the app while the tour is up: everything but the lit part. */
private const val SCRIM = 0.72f

/**
 * The tour (rules in docs/design.md, "Round 45"): while it is offered or running, one layer over the whole app that takes every touch, so nothing underneath
 * is pressed by accident. It fades in and out as one. The offer is a card in the middle with two choices. A step dims the screen except the part it is about
 * (a rounded window in the accent's ring); the dim stays up from step to step and the window glides from one part to the next. The card sits on the side of
 * the lit part that has room, sliding there, and its words slide sideways the way the steps go. The steps on the workout are on a practice workout
 * ([TourWorkout]) that grows out of the plus as a workout does and shrinks back into it on Back. Back steps back (and out of the first step); Skip ends it
 * from anywhere. With animations off every change is at once.
 */
@Composable
fun TourOverlay(model: AppModel) {
    val motion = LocalMotion.current
    val up = model.tourOffer || model.tourStep != null
    AnimatedVisibility(
        up,
        enter = if (motion) fadeIn(Motion.arrive()) else EnterTransition.None,
        exit = if (motion) fadeOut(Motion.leave()) else ExitTransition.None,
    ) {
        TourLayer(model)
    }
}

/** The page that grows out of a rectangle (the plus) to fill the screen: its bounds at [grown] (0 the plus, 1 the screen) with its corners easing square. */
private class TourGrowShape(val from: Rect, val grown: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = Rect(lerp(from.left, 0f, grown), lerp(from.top, 0f, grown), lerp(from.right, size.width, grown), lerp(from.bottom, size.height, grown))
        val corner = lerp(minOf(from.width, from.height) / 2f, 0f, grown)
        return Outline.Rounded(RoundRect(r, CornerRadius(corner)))
    }
}

@Composable
private fun TourLayer(model: AppModel) {
    val motion = LocalMotion.current
    val density = LocalDensity.current
    // What the layer shows: the step, or the offer (null). Kept while the layer fades away, so its card does not empty first.
    var shown by remember { mutableStateOf(model.tourStep) }
    if (model.tourOffer || model.tourStep != null) shown = model.tourStep
    val step = shown
    val live = model.tourOffer || model.tourStep != null
    androidx.compose.ui.backhandler.BackHandler(enabled = live) { if (step == null) model.declineTour() else if (step > 0) model.tourMove(-1) else model.endTour(false) }
    val accent = MaterialTheme.colorScheme.primary
    var screen by remember { mutableStateOf(IntSize.Zero) }
    var cardHeight by remember { mutableStateOf(0) }

    // The practice workout grows out of the plus (the workout's own container transform, `Motion.cardBounds`) and shrinks back into it.
    val onWorkout = step != null && TOUR_STEPS[step].onWorkout
    val grown = remember { Animatable(if (onWorkout) 1f else 0f) }
    LaunchedEffect(onWorkout) {
        val to = if (onWorkout) 1f else 0f
        if (motion) grown.animateTo(to, Motion.cardBounds(onWorkout)) else grown.snapTo(to)
    }
    val plus = model.tourTargets[clean.core.TourTarget.PLUS]
        ?: Rect(Offset(screen.width / 2f, screen.height.toFloat()), Size(1f, 1f))

    // The lit part. The workout's parts are only looked up once its page is there; until a part has a place the window stays where it was.
    val litNow = if (step == null) null else model.tourTargets[TOUR_STEPS[step].target]?.takeIf { !onWorkout || grown.targetValue == 1f }
    var lit by remember { mutableStateOf<Rect?>(null) }
    if (step == null) lit = null else if (litNow != null && litNow.width > 0f && litNow.height > 0f) lit = litNow

    // The window: it glides from part to part (on the emphasized curve, over the page's growth when the page changes) and fades in the first time.
    val pad = with(density) { 6.dp.toPx() }
    val inset = with(density) { 2.dp.toPx() }
    val spot = remember { Animatable(Rect.Zero, Rect.VectorConverter) }
    val ring = remember { Animatable(0f) }
    var placedOnce by remember { mutableStateOf(false) }
    val window = lit?.let { l ->
        val (a, b, c, d) = tourSpot(l.left, l.top, l.right, l.bottom, pad, screen.width.toFloat(), screen.height.toFloat(), inset).toList()
        Rect(a, b, c, d)
    }
    var lastWorkout by remember { mutableStateOf(onWorkout) }
    LaunchedEffect(window) {
        val target = window ?: run { if (motion) ring.animateTo(0f, Motion.quick()) else ring.snapTo(0f); return@LaunchedEffect }
        val pageChanged = lastWorkout != onWorkout
        lastWorkout = onWorkout
        if (!placedOnce || !motion) {
            spot.snapTo(target)
            placedOnce = true
            if (motion) ring.animateTo(1f, Motion.short()) else ring.snapTo(1f)
        } else kotlinx.coroutines.coroutineScope {
            launch { ring.animateTo(1f, Motion.short()) }
            spot.animateTo(target, if (pageChanged) Motion.cardBounds(true) else Motion.glide())
        }
    }

    // The card's place: the top, the middle or the bottom, slid between (0 the top, 1 the bottom, the middle half way).
    val safeTop = WindowInsets.statusBars.getTop(density).toFloat()
    val safeBottom = WindowInsets.navigationBars.getBottom(density).toFloat()
    val margin = with(density) { Space.l.toPx() }
    // The rest step lights the bar at the foot of the screen, and the card would go to the top over the set that was just ticked; the middle keeps that set in view
    // (the lit bar is at the bottom, so the middle never covers it either) unless the screen is so short that the middle would reach it.
    val litPlace = tourCardPlace(screen.height.toFloat(), cardHeight.toFloat(), window?.top, window?.bottom, safeTop, safeBottom, margin)
    val middleClear = window != null && tourCardTop(TourCardPlace.MIDDLE, screen.height.toFloat(), cardHeight.toFloat(), safeTop, safeBottom, margin) + cardHeight + margin <= window.top
    val place = if (step == clean.core.TOUR_REST_STEP && middleClear) TourCardPlace.MIDDLE else litPlace
    val side = remember { Animatable(placeValue(place)) }
    LaunchedEffect(place) { if (motion) side.animateTo(placeValue(place), Motion.glide()) else side.snapTo(placeValue(place)) }

    Box(
        Modifier.fillMaxSize().testTag("tour")
            .onSizeChanged { screen = it }
            // Every touch lands here: the app underneath is only to look at.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    ) {
        if (grown.value > 0f || onWorkout) {
            val from = plus
            TourWorkout(
                model, step ?: 0,
                Modifier.testTag("tour workout").graphicsLayer {
                    clip = true
                    shape = TourGrowShape(from, grown.value)
                },
                contentAlpha = { Motion.pageContentAlpha(grown.value) },
            )
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(Color.Black.copy(alpha = SCRIM))
            val a = ring.value
            if (a > 0f) {
                val r = spot.value
                val round = CornerRadius(minOf(r.height, 56.dp.toPx()) / 2f)
                drawRoundRect(Color.Black, r.topLeft, r.size, round, alpha = a, blendMode = BlendMode.DstOut)
                drawRoundRect(accent, r.topLeft, r.size, round, alpha = a, style = Stroke(2.dp.toPx()))
            }
        }
        Column(
            Modifier
                .offset {
                    val h = screen.height.toFloat()
                    val top = tourCardTop(TourCardPlace.TOP, h, cardHeight.toFloat(), safeTop, safeBottom, margin)
                    val bottom = tourCardTop(TourCardPlace.BOTTOM, h, cardHeight.toFloat(), safeTop, safeBottom, margin)
                    IntOffset(0, lerp(top, bottom, side.value).roundToInt())
                }
                .onSizeChanged { cardHeight = it.height }
                .fillMaxWidth().padding(horizontal = Space.l).testTag("tour card")
                .clip(cardShape()).background(MaterialTheme.colorScheme.surfaceContainerHigh, cardShape())
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, cardShape()),
        ) {
            AnimatedContent(
                step,
                transitionSpec = {
                    val from = initialState
                    val to = targetState
                    if (!motion) ContentTransform(EnterTransition.None, ExitTransition.None, sizeTransform = null)
                    else {
                        // Forward the new words come in from the right; Back from the left.
                        val ahead = (to ?: -1) >= (from ?: -1)
                        val dir = if (ahead) 1 else -1
                        (fadeIn(Motion.arrive()) + slideInHorizontally(Motion.glide()) { dir * it / 6 }) togetherWith
                            (fadeOut(Motion.leave()) + slideOutHorizontally(Motion.glide()) { -dir * it / 6 }) using SizeTransform(clip = false) { _, _ -> Motion.glide() }
                    }
                },
                label = "tour card",
            ) { at ->
                TourCardContent(model, at)
            }
        }
    }
}

/** 0 for the top, half way for the middle, 1 for the bottom. */
private fun placeValue(place: TourCardPlace) = when (place) {
    TourCardPlace.TOP -> 0f
    TourCardPlace.MIDDLE -> 0.5f
    TourCardPlace.BOTTOM -> 1f
}

@Composable
private fun TourCardContent(model: AppModel, step: Int?) {
    Column(Modifier.fillMaxWidth().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        val quiet = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
        if (step == null) {
            Text("Want a quick tour?", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Six short steps on the real screens and a practice workout, ending with your first workout. It takes a minute, and it is in Settings, About and help any time.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            MainButton("Show me", { model.startTour() }, Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = Space.s).testTag("tour show"))
            TextButton({ model.declineTour() }, Modifier.fillMaxWidth().minTouch().testTag("tour not now"), colors = quiet) { Text("Not now") }
        } else {
            val current = TOUR_STEPS[step]
            val last = step == TOUR_STEPS.lastIndex
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Caption("Step ${step + 1} of ${TOUR_STEPS.size}")
                TextButton({ model.endTour(false) }, Modifier.minTouch().testTag("tour skip"), colors = quiet) { Text(if (last) "Done" else "Skip") }
            }
            Text(current.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            // With a workout running the plus is its pill, and the step says so.
            val words = if (current.target == clean.core.TourTarget.PLUS && model.draft != null) clean.core.TOUR_PLUS_RUNNING_TEXT else current.text
            Text(words, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().padding(top = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) TextButton({ model.tourMove(-1) }, Modifier.minTouch().testTag("tour back"), colors = quiet) { Text("Back") }
                if (last) MainButton("Start my first workout", { model.endTour(true) }, Modifier.weight(1f).heightIn(min = 52.dp).testTag("tour start"))
                else MainButton("Next", { model.tourMove(1) }, Modifier.weight(1f).heightIn(min = 52.dp).testTag("tour next"))
            }
        }
    }
}
