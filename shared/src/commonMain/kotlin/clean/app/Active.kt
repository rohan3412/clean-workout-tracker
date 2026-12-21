package clean.app

import androidx.compose.foundation.lazy.LazyListState
import clean.core.time.*
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalDate
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.requiredSizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import clean.core.asFirstSession
import clean.core.setLabels
import clean.core.numbered
import clean.core.roundCounts
import clean.core.roundKind
import clean.core.spokenSetName
import clean.core.acceptHints
import clean.core.tickProblem
import clean.core.carriedSets
import clean.core.setsAbove
import clean.core.focusAfter
import clean.core.focusStart
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow

import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import clean.core.WARMUP_SCHEMES
import clean.core.warmupSets
import clean.core.PrKind
import clean.core.parseRestPresets
import androidx.compose.runtime.produceState
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.composed
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onPlaced
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import clean.app.ui.theme.PillShape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.PaddingValues
import clean.app.ui.theme.SheetTopShape
import clean.app.ui.theme.SmallShape
import clean.app.ui.theme.cardShape
import clean.app.ui.theme.LocalLook
import clean.app.ui.theme.orange
import clean.app.ui.theme.LocalCleanColors
import clean.app.ui.theme.workoutSkin
import androidx.compose.foundation.BorderStroke
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.border
import clean.core.weightStep
import clean.core.nextTarget
import clean.core.Progression
import clean.core.nextFor
import clean.core.parseGoal
import clean.core.goalReachedOn
import clean.core.exerciseGoalProgress
import clean.core.Target
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import clean.app.platform.LocalPlatform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import clean.core.BODYWEIGHT_WINDOW_DAYS
import clean.core.ExerciseRecords
import clean.core.LoadType
import clean.core.SetType
import clean.core.Workout
import clean.core.decimalText
import clean.core.OneRm
import clean.core.PrSet
import clean.core.Side
import clean.core.SideRecords
import clean.core.SidedBests
import clean.core.nextForSides
import clean.core.prBestsBySide
import clean.core.kgToLb
import clean.core.recordsBySide
import clean.core.sidesOf
import clean.core.pairHolding
import clean.core.setsToAddPair
import clean.core.sidePairs
import clean.core.startsSidesRest
import clean.core.shortNumber

/** The tab an exercise opens on when it is reached from a workout in progress: History. */
const val WORKOUT_EXERCISE_TAB = 1

/**
 * A set row (or a round) with the swipes: right finishes, left removes.
 * Finishing is the box's own tick, so hints are accepted and the rest starts as for a tap; on a set already done the
 * same swipe un-ticks it, like the checkbox. The buzz at the threshold is the tick's.
 */
@Composable
private fun SetSwipe(done: Boolean, onTick: () -> Unit, onRemove: () -> Unit, content: @Composable () -> Unit) {
    val feel = LocalFeel.current
    val colors = LocalCleanColors.current
    fun action(kind: String) = when (kind) {
        "finish" -> SwipeAction(if (done) "Not done" else "Done", CleanIcons.Check, colors.done, false, onTick)
        "delete" -> SwipeAction("Remove", CleanIcons.Delete, colors.danger, true, onRemove)
        else -> null
    }
    // The colour has the row's shape: it starts where the row's own edge does (the row's highlight and tint are drawn there).
    SwipeRow(left = action(feel.swipeLeft), right = action(feel.swipeRight), haptic = if (feel.tick != "off") Haptic.Tick else null, inset = PaddingValues(horizontal = Space.xs), content = content)
}

/** Whether a swipe set to [kind] removes an exercise when made on its name: only "delete" does. */
fun removesExercise(kind: String) = kind == "delete"

/** [content] in a [SwipeRow], which takes no sideways drag while it has no swipe to make (focus mode, or both swipes off). */
@Composable
private fun OptionalSwipe(left: SwipeAction?, right: SwipeAction?, content: @Composable () -> Unit) {
    val tick = LocalFeel.current.tick
    SwipeRow(left = left, right = right, haptic = if (tick != "off") Haptic.Tick else null, content = content)
}

/**
 * What focus mode shows of the set to do next in a card, and what its Done button does: the same tick the row's own box does.
 * [side] is "Left" or "Right" for a half of a pair; [weight] and [reps] are the typed values, else the hint the row shows in grey.
 */
private class FocusInfo(
    val number: Int, val total: Int, val side: String?, val weight: String, val reps: String, val weightTyped: Boolean, val repsTyped: Boolean,
    val weightUnit: String, val repsUnit: String, val last: String?, val spoken: String, val onEdit: (Boolean) -> Unit, val onDone: () -> Unit,
    /** "+" before the weight of a weighted bodyweight exercise and "−" before an assisted one, as the hint and the goal line write it. */
    val weightSign: String = "",
)

/** A card hands its next set to the page that holds it (focus mode), which draws it large above the card. */
private class FocusSlot {
    var info by mutableStateOf<FocusInfo?>(null)
}

/**
 * Round 55: the order of [current]'s variations in "Switch variation": most words in common with [current]'s own (its equipment and grip,
 * what tells variations apart) first, then the one done most lately ([lastDone], a stored date or null), then A to Z.
 */
fun variationOrder(current: String, lastDone: (String) -> String?): Comparator<String> {
    fun words(name: String) = name.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()
    val mine = words(current)
    return compareByDescending<String> { v -> (words(v) intersect mine).size }
        .thenByDescending { lastDone(it).orEmpty() }
        .thenBy { it.lowercase() }
}

/** Round 55: a hold on a card's weight unit switches [exercise] between kg and lb ([AppModel.flipUnit]); a tap does nothing. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.unitHold(model: AppModel, exercise: String, unit: String): Modifier = combinedClickable(
    onLongClickLabel = if (unit == "lb") "Show this exercise in kg" else "Show this exercise in lb",
    onLongClick = { model.buzz(Haptic.Tick); model.flipUnit(exercise) }, onClick = {},
)

/**
 * Round 55: a typed [weight] in [from] as it reads in [to], for switching an exercise's unit mid-workout. Into lb it is the nearest half pound,
 * as everywhere; into kg the nearest quarter kilo, so a load typed in kg and switched to lb and back is the same number again (100 kg is
 * 220.5 lb, which is 100.02 kg: 100), as for any plate's weight. A quarter kilo is smaller than the smallest plate.
 */
fun flipWeight(weight: Double, from: String, to: String): String = when {
    from == to -> shortNumber(weight)
    to == "lb" -> entryWeight(toKg(weight, from), "lb")
    else -> decimalText(kotlin.math.round(toKg(weight, from) * 4) / 4).removeSuffix(".0")
}

/** A stored weight as text for an entry box: exact in kg, nearest half pound in lb. */
fun entryWeight(kg: Double, unit: String): String =
    if (unit == "lb") shortNumber(kgToLb(kg)) else decimalText(kg).removeSuffix(".0")

/** Where the next exercise's card comes to rest after a tick, as a share of the room above the pad: about a third down, so its first open set is near the middle (audit E-5). */
private const val NEXT_CARD_AT = 0.3f

/** The workout the cards below belong to; null is the workout in progress (`AppModel.liveSlot`). */
private val LocalDraftSlot = staticCompositionLocalOf<AppModel.DraftSlot?> { null }

/** The number pad's keys acting on the set it is on, in the workout of [slot]; [keys] are its cards' ids, in order. */
private class PadActions(val pad: Pad, val slot: AppModel.DraftSlot, val keys: () -> List<String>) {
    /** Changes the set the pad is on. */
    fun set(change: (DraftSet) -> DraftSet) {
        val t = pad.target ?: return
        val current = slot.draft ?: return
        val at = keys().indexOf(t.card)
        val block = current.blocks.getOrNull(at) ?: return
        val item = block.items.getOrNull(t.item) as? DraftSet ?: return
        val items = block.items.toMutableList().also { it[t.item] = change(item) }
        slot.put(current.copy(blocks = current.blocks.toMutableList().also { it[at] = block.copy(items = items) }))
    }

    fun edit(change: (String) -> String) {
        val reps = pad.target?.reps ?: return
        // B2: reps take four digits (a point in a time box does not count); the weight box keeps eight characters.
        set { s -> if (reps) change(s.reps).let { r -> if (r.count { it.isDigit() } > 4) s else s.copy(reps = r.take(8)) } else s.copy(weight = change(s.weight).take(8)) }
    }

    fun key(key: String) {
        val fresh = pad.fresh
        val meta = pad.meta
        when (key) {
            "back" -> edit { if (fresh) "" else it.dropLast(1) }
            "." -> if (meta.decimal) edit { old -> (if (fresh) "" else old).let { if ('.' in it) it else it.ifEmpty { "0" } + "." } }
            // A step up or down starts from what the box shows, which for an empty one is last time's value.
            "+", "-" -> edit { old ->
                val now = parseNumber(old.ifEmpty { meta.hint }) ?: 0.0
                // The weights the gym has (settings), when set for this exercise: a step goes to the next one that exists.
                shortNumber(meta.gym.step(now, key == "+", meta.gear) ?: (now + if (key == "+") meta.step else -meta.step).coerceAtLeast(0.0))
            }
            // The value of the same box in the set above.
            "same" -> if (meta.above.isNotEmpty()) edit { meta.above }
            else -> edit { (if (fresh) "" else it) + key }
        }
        // After a step (or "Same") the next digit still starts afresh; after anything typed it adds on.
        pad.fresh = key == "+" || key == "-" || key == "same"
    }

    /** Whether the set the pad is on can be logged from the pad: it is not ticked yet (a ticked one is un-ticked by its row, never by the pad). */
    fun canLog(): Boolean {
        val t = pad.target ?: return false
        val set = slot.draft?.blocks?.getOrNull(keys().indexOf(t.card))?.items?.getOrNull(t.item) as? DraftSet
        return set != null && !set.done
    }

    /**
     * 2026-12-09 (audit E-4): ticks the set the pad is on as its row's tick does (rest, buzz, PR badges). B2 WO-4 (Rohan's pick, 2026-12-16): once the set
     * is logged the pad goes on to the next open set's weight, into the next exercise after the last set of a card, and closes after the last open set
     * of the workout; a set that could not be ticked (no reps) keeps the pad where it is. The row's own tick still leaves the pad alone.
     */
    fun log() {
        val t = pad.target ?: return
        if (!canLog()) return
        pad.ticks[t.card to t.item]?.invoke()
        val now = slot.draft ?: return
        val at = keys().indexOf(t.card)
        if ((now.blocks.getOrNull(at)?.items?.getOrNull(t.item) as? DraftSet)?.done != true) return
        fun open(items: List<DraftItem>, after: Int) = items.withIndex().firstOrNull { it.index > after && it.value is DraftSet && !(it.value as DraftSet).done }?.index
        val keys = keys()
        open(now.blocks[at].items, t.item)?.let { return pad.focus(t.card, it, false) }
        for (k in at + 1 until now.blocks.size) open(now.blocks[k].items, -1)?.let { return pad.focus(keys[k], it, false) }
        pad.close()
    }

    /** Weight, then reps, then the next set's weight, into the next exercise; after the last box the pad closes. */
    fun next() {
        val t = pad.target ?: return
        val current = slot.draft ?: return
        if (!t.reps) return pad.focus(t.card, t.item, true)
        val keys = keys()
        val at = keys.indexOf(t.card)
        val later = current.blocks.getOrNull(at)?.items.orEmpty().withIndex().firstOrNull { it.index > t.item && it.value is DraftSet }
        val first = current.blocks.getOrNull(at + 1)?.items?.indexOfFirst { it is DraftSet } ?: -1
        when {
            later != null -> pad.focus(t.card, later.index, false)
            first >= 0 -> pad.focus(keys[at + 1], first, false)
            else -> pad.close()
        }
    }
}

@Composable
fun ActiveScreen(model: AppModel) {
    val draft = model.draft
    if (draft == null) {
        // Only while this page is the one on top: as it slides away it must not take the page under it along.
        LaunchedEffect(Unit) { if (model.stack.lastOrNull() == Screen.Active) model.back() }
        return
    }
    // Asked once, at the first workout, for the notification that shows it on the lock screen (Android 13 and later); refused, it stays off.
    val platform = LocalPlatform.current
    val askNotice = platform.rememberNotificationPermissionRequest { granted ->
        if (!granted) model.setOption("workout.notif", "off")
    }
    LaunchedEffect(Unit) {
        val o = model.options.value
        if (clean.core.workoutNotifOn(o["workout.notif"]) && o["workout.notif.asked"] == null && !platform.notificationsPermitted) {
            model.setOption("workout.notif.asked", "yes")
            askNotice()
        }
    }
    val workouts by model.workouts.collectAsState()
    var picking by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    // Read once and flipped when the five minutes are up; the ticking clock is read only where a time is shown,
    // so the whole screen is not redrawn every second.
    val early by produceState(draft.isEarly(currentMillis()), draft.startMillis) {
        val left = draft.startMillis + 5 * 60_000 - currentMillis()
        if (left > 0) delay(left)
        value = false
    }
    val highlight = model.flag("workout.highlight")
    val next = if (highlight) nextBlock(draft) else null
    // What was just removed can be put back from the app's one Undo bar.
    val offerUndo = { what: String, restore: () -> Unit -> model.say(what) { restore() } }
    // After a set is ticked the card with the next one comes into view.
    val stored by model.options.collectAsState()
    // Layout: one exercise at a time (the All / Focus switch in the top bar) or the whole list.
    val focus = (stored["workout.focus"] ?: "off") == "on"
    val list = rememberLazyListState()
    val moving = LocalMotion.current
    // D10, changed 2026-12-09 (audit E-5, the user's pick): the next exercise eases on the glide curve (not the stock scroll) to about a third of the way down the
    // room above the pad and rest bar, not the very top, so its first open set sits near the middle of the screen where a thumb reaches (the finished card's last
    // rows stay in sight above it); a finger on the list wins over it, and a card already at or above that place stays.
    LaunchedEffect(next, focus) {
        if (focus || next == null || draft.lastDoneMillis == null) return@LaunchedEffect
        val info = list.layoutInfo
        val rest = ((info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding) * NEXT_CARD_AT).toInt().coerceAtLeast(0)
        if (!moving) { list.scrollToItem(next + 1, -rest); return@LaunchedEffect }
        val item = info.visibleItemsInfo.firstOrNull { it.index == next + 1 }
        if (item == null) { list.animateScrollToItem(next + 1, -rest); return@LaunchedEffect }
        // Round 28 held the next card where it stood so the finished card above it folding (its height shrinking over the same frames) could not carry it anywhere.
        // Here each frame puts the card where the glide says it should be, measured from where it is now, so the fold cannot carry it either and it ends exactly at
        // its place: an item's offset counts from the top of the room the list leaves, so [rest] below that. A card already above that place is held where it is.
        val from = item.offset
        val to = minOf(from, rest)
        list.scroll {
            androidx.compose.animation.core.animate(0f, 1f, animationSpec = Motion.glide()) { v, _ ->
                val now = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == next + 1 } ?: return@animate
                scrollBy(now.offset - (from + (to - from) * v))
            }
        }
    }
    // Round 52: opening at the top of the list, the first frame draws the bar, the title and the first exercise; the other cards and the buttons
    // under them come in the next frame. A list coming back to where it was scrolled, or about to scroll to the next exercise (the effect above),
    // is drawn whole at once, so it is never cut short under its own position. Cards that join in that second frame do not fade in ([fadeIns]):
    // they look as they always did; only a card added later fades in.
    var bodyNow by remember { mutableStateOf(false) }
    var fadeIns by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { withFrameNanos { }; bodyNow = true; withFrameNanos { }; fadeIns = true }
    // Read in this order so that, once [bodyNow] is set, the list's position is no longer read here (scrolling never redraws the page).
    val whole = bodyNow || list.firstVisibleItemIndex != 0 || list.firstVisibleItemScrollOffset != 0 || (next != null && next > 0 && draft.lastDoneMillis != null)
    // Focus mode: a page per exercise, then a last page for adding one. It opens on the first exercise with a set to do,
    // and moves on by itself when the one on show is finished.
    val open = draft.blocks.map { b -> b.items.any { it is DraftSet && !it.done } }
    val pager = rememberPagerState(focusStart(open)) { draft.blocks.size + 1 }
    if (focus) {
        LaunchedEffect(Unit) { pager.scrollToPage(focusStart(open)) }
        val animated = LocalMotion.current
        val here = pager.currentPage
        val hereOpen = open.getOrNull(here) == true
        var wasOpen by remember(here) { mutableStateOf(hereOpen) }
        LaunchedEffect(here, hereOpen) {
            val to = if (wasOpen && !hereOpen) focusAfter(open, here) else null
            wasOpen = hereOpen
            if (to != null) {
                // A beat to see the tick, then the next exercise's page in place (no slide).
                if (animated) delay(Motion.SLOW.toLong())
                pager.scrollToPage(to)
            }
        }
        // An exercise just added is the one to show.
        var count by remember { mutableStateOf(draft.blocks.size) }
        LaunchedEffect(draft.blocks.size) {
            if (draft.blocks.size > count) pager.scrollToPage(draft.blocks.size - 1)
            count = draft.blocks.size
        }
    }
    var restOptions by remember { mutableStateOf(false) }
    if (restOptions) {
        if (model.restEnd == null) restOptions = false
        else CleanDialog(
            onDismissRequest = { restOptions = false },
            // The ticking clock is read in here, so the screen behind is not redrawn each second.
            title = { Text("Rest ${clock(((model.restEnd ?: 0L) - nowMillis()).coerceAtLeast(0) / 1000)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Choice(listOf(-30, -15, 15, 30, 60), 0, { (if (it > 0) "+" else "−") + (if (kotlin.math.abs(it) == 60) "1 min" else "${kotlin.math.abs(it)} s") }) { model.changeRest(it) }
                    // An exact time left, whatever it is now.
                    RestChoice("Set the time left", null, emptyList(), { model.startRest(it, changing = true) }, custom = "Set…")
                    // Start the rest again at a usual length.
                    Text("Rest again for", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RestPresets(parseRestPresets(null), { model.startRest(it) })
                    Text("How long the rest is to begin with is set per exercise (Rest timer, in its options) and for all exercises in Settings, which also holds these lengths.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { restOptions = false }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { model.startRest(0); restOptions = false }) { Text("Skip rest") } },
        )
    }
    // No unlocking the phone between sets.
    val screenPlatform = LocalPlatform.current
    DisposableEffect(Unit) {
        screenPlatform.keepScreenOn(true)
        onDispose { screenPlatform.keepScreenOn(false) }
    }

    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val motion = LocalMotion.current
    val density = LocalDensity.current
    // The number pad and the rest bar float over the list's end, so the list's visible bottom is above them.
    val pad = remember { Pad() }
    var restBarPx by remember { mutableStateOf(0) }
    val cards = rememberCardDrag(list, draft.blocks.size, { pad.height + restBarPx.toFloat() }) { i, by -> model.moveExercise(i, by) }

    // A card is known by its own id, so it glides when the order changes and the pad stays on it, even with an exercise there twice.
    val keys = remember(draft.blocks) { cardKeys(draft.blocks) }

    // Weights and reps are typed on the app's own number pad. It closes on Back, and when the phone's keyboard comes up for a name or a note.
    FrontBackHandler(enabled = pad.target != null) { pad.close() }
    // The inset is read outside composition, so its animation does not redraw the whole screen.
    val ime = WindowInsets.ime
    LaunchedEffect(ime, density) {
        snapshotFlow { ime.getBottom(density) > 0 }.distinctUntilChanged().collect { if (it) pad.close() }
    }
    val keysNow by rememberUpdatedState(keys)
    val padActions = remember(pad) { PadActions(pad, model.liveSlot) { keysNow } }

    val summary = model.flag("workout.summary")
    fun finish() {
        val name = shownName(model.draft?.name ?: "")
        val leftOut = model.draft?.let { model.notDoneSets(it) } ?: 0
        val saved = model.finishWorkout()
        if (saved != null) {
            // D16: the optional finish sound (the chosen one, Rising triad until another is picked), off unless switched on beside the rest sound.
            model.buzz(Haptic.Heavy)
            if (model.options.value["finish.chime"] == "on") model.platform.finishSound(FinishTone.of(model.options.value["finish.tone"]), 0.7f)
            model.back()
            // What the workout came to, or just a word that it is saved.
            if (summary) model.open(Screen.Summary(saved))
            model.saidSaved(name, saved, leftOut)
        } else {
            confirm = "discard"
        }
    }

    // Round 30: the dock pill's Finish and Cancel open this page and ask for its own buttons' work, after the page has grown out of the pill.
    val request = model.activeRequest
    val grew = LocalMotion.current
    LaunchedEffect(request) {
        if (request == null) return@LaunchedEffect
        if (grew) delay(Motion.CARD_TO_PAGE.toLong())
        model.activeRequest = null
        if (model.stack.lastOrNull() != Screen.Active) return@LaunchedEffect
        if (request == "cancel") confirm = "cancel" else if (request == "finish") { if (model.validUnfinished(draft) > 0) confirm = "finish" else finish() }
    }

    /** A card changed (or was removed, when [changed] is null): saved, and a set just ticked starts the rest (the model's own). */
    fun blockChanged(index: Int, block: DraftBlock, changed: DraftBlock?) = model.blockChanged(index, block, changed)

    val feel = Feel(if (LocalMotion.current) "light" else "off")
    val rowDialogs = remember { RowDialogs() }
    // What floats (the number pad, the rest panel) is glass over the list, which is the blur source and scrolls under the pad.
    val haze = dev.chrisbanes.haze.rememberHazeState()
    val padDp = with(LocalDensity.current) { pad.height.toDp() }
    // The room at the list's ends is read by the list when it measures, not here: the settle of the folded list's room (a few frames, every
    // time a card is dropped) then re-measures the list and nothing else, instead of recomposing this whole screen each frame.
    val padNow = rememberUpdatedState(padDp)
    // The rest bar floats over the list's bottom, so the list leaves room for it (0 while no bar shows).
    val restBarDp = with(LocalDensity.current) { restBarPx.toDp() }
    val barNow = rememberUpdatedState(restBarDp)
    val listRoom = remember(density) {
        object : PaddingValues {
            override fun calculateLeftPadding(layoutDirection: androidx.compose.ui.unit.LayoutDirection) = 0.dp
            override fun calculateRightPadding(layoutDirection: androidx.compose.ui.unit.LayoutDirection) = 0.dp
            override fun calculateTopPadding() = with(density) { cards.roomTop().toDp() }
            override fun calculateBottomPadding() = with(density) { cards.roomBottom().toDp() } + padNow.value + barNow.value
        }
    }
    // A keyboard plugged into the phone types into the box the pad is on (C4): digits, point, Backspace; Enter is Next.
    val keyFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(pad.target != null) { if (pad.target != null) runCatching { keyFocus.requestFocus() } }
    // The page itself is quiet (no blur on the number pad); the rest bar and pill are the floating layer and follow the app's own setting.
    val appSolid = LocalSolidGlass.current
    CompositionLocalProvider(LocalFeel provides feel, LocalPad provides pad, LocalRowDialogs provides rowDialogs, LocalHaze provides haze, LocalSolidGlass provides true) {
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.closePadOnTap(pad).imePadding().focusRequester(keyFocus).focusable().onPreviewKeyEvent { e ->
            if (pad.target == null || e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) false
            else {
                val code = e.key
                val key = padKeyOf(code)
                when {
                    key != null -> { padActions.key(key); true }
                    code == Key.Enter || code == Key.NumPadEnter -> { padActions.next(); true }
                    else -> false
                }
            }
        }, containerColor = pageGround(),
        topBar = {
            Column(Modifier.statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = model::back) { Icon(CleanIcons.ChevronDown, "Minimise workout") }
                // For the first five minutes cancelling is at hand up here, for a workout started by mistake; after that it is at the bottom.
                if (early) DangerButton("Cancel", { confirm = "cancel" })
                BarClock(model.restEnd, draft.lastDoneMillis, draft.startMillis, draft.pastDate) { restOptions = true }
                // Back and forth between one exercise at a time and the whole list.
                QuietButton(
                    if (focus) "All" else "Focus", { model.setOption("workout.focus", if (focus) "off" else "on") },
                    Modifier.padding(end = Space.s).semantics { contentDescription = if (focus) "Show all exercises" else "Focus on one exercise" },
                    contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
                )
                // Sets that hold values but were not ticked are asked about; empty and incomplete ones go without asking.
                MainButton(
                    "Finish", { if (model.validUnfinished(draft) > 0) confirm = "finish" else finish() },
                    Modifier.padding(end = Space.s).breathing(everySetDone(draft.blocks)), contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
                )
            }
            // The rest draining away, as a line under the bar.
            val end = model.restEnd
            if (end != null && model.restTotal > 0) {
                RestLine(end, model.restTotal * 1000L, LocalMotion.current)
            }
            }
        },
    ) { padding ->
        RestDisplay(model, draft, { restOptions = true }, Modifier.padding(padding), above = padDp, hintOf = { card, item -> keys.getOrNull(card)?.let { pad.hints[it to item] } }, onBarHeight = { restBarPx = it; pad.restBar = it }, solid = appSolid) {
        BoxWithConstraints(Modifier.fillMaxSize().hazeSource(haze)) {
        if (focus) Box(Modifier.fillMaxSize().padding(bottom = padDp + restBarDp)) { FocusPages(
            model, workouts, draft, keys, pad, next, pager, offerUndo,
            { i, b, changed -> blockChanged(i, b, changed) }, { picking = true }, if (early) null else ({ confirm = "cancel" }),
            { if (model.validUnfinished(draft) > 0) confirm = "finish" else finish() },
        ) }
        else LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = listRoom) {
            item { WorkoutTitle(model, draft) }
            itemsIndexed(if (whole) draft.blocks else draft.blocks.take(1), key = { i, _ -> keys[i] }) { index, block ->
                if (!whole) TopFirstProbe.cards = maxOf(TopFirstProbe.cards, index + 1)
                // Kept between redraws while nothing about it changes, so a key press redraws only the card it changed.
                val collapsed = cards.dragging() != null
                val lifted = cards.dragging() == index
                // Held from the pick-up until it has settled; it is not moved by the list's own placement.
                val held = cards.held() == index
                val last = draft.blocks.lastIndex
                val isNext = next == index
                val reorder = remember(index, collapsed, lifted, held, last, isNext) {
                    Reorder(
                        collapsed = collapsed, lifted = lifted, held = held, canUp = index > 0, canDown = index < last,
                        move = { model.moveExercise(index, it) },
                        start = { grab -> cards.start(index, grab) }, drag = cards.drag, end = cards.end, offset = cards.offset,
                        next = isNext, superset = { model.toggleSuperset(index) },
                    )
                }
                val glide = if (motion && !held) Modifier.animateItem(fadeInSpec = if (fadeIns) Motion.gap() else null, fadeOutSpec = Motion.gap(), placementSpec = Motion.part()) else Modifier
                BlockCard(model, workouts, block, reorder, keys[index], pad, glide, onSwitch = { model.switchVariation(index, it) }, onUndo = offerUndo) { changed -> blockChanged(index, block, changed) }
            }
            // B2 WO-2 (mockup 04, frame 3): the list ends on Finish, with Add exercise quiet and Cancel small and apart; the top-right Finish stays.
            if (whole) item {
                Column(Modifier.fillMaxWidth().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s), horizontalAlignment = Alignment.CenterHorizontally) {
                    MainButton("Finish workout", { if (model.validUnfinished(draft) > 0) confirm = "finish" else finish() }, Modifier.fillMaxWidth().testTag("finish at end"))
                    QuietButton("Add exercise", { picking = true }, Modifier.fillMaxWidth())
                    if (!early) {
                        Spacer(Modifier.height(Space.xl))
                        DangerButton("Cancel workout", { confirm = "cancel" })
                    }
                    Spacer(Modifier.height(120.dp))
                }
            }
        }
        // B2 WO-1: once the top card's own name row is out of sight, its name and place in it stay pinned under the top bar.
        if (!focus && whole) {
            val nameRow = with(LocalDensity.current) { 48.dp.toPx() }
            val current by rememberUpdatedState(draft)
            val pinned by remember(list) {
                androidx.compose.runtime.derivedStateOf {
                    list.layoutInfo.visibleItemsInfo.firstOrNull { it.offset + it.size > 0 && it.index in 1..current.blocks.size }
                        ?.takeIf { it.offset < -nameRow }?.let { current.blocks.getOrNull(it.index - 1) }
                }
            }
            pinned?.let { PinnedExercise(model, it, Modifier.align(Alignment.TopCenter)) }
        }
        }
        }
    }
    // The number pad floats over the bottom of the list (glass over the blur of the rows scrolling under it).
    AnimatedVisibility(pad.target != null, Modifier.align(Alignment.BottomCenter).imePadding(), enter = Motion.appear(LocalMotion.current), exit = Motion.vanish(LocalMotion.current)) {
        val rpeOn = model.flag("workout.rpe")
        val rpeNow = pad.target?.let { t -> (draft.blocks.getOrNull(keys.indexOf(t.card))?.items?.getOrNull(t.item) as? DraftSet)?.rpe }.orEmpty()
        DisposableEffect(pad) { onDispose { pad.height = 0 } }
        Box(Modifier.testTag("number pad").onGloballyPositioned { pad.bounds = it.boundsInWindow() }.onSizeChanged { pad.height = it.height }) {
            // canLog reads the draft here, so the key greys out the moment its set is ticked.
            val canLog = pad.target?.let { t -> draft.blocks.getOrNull(keys.indexOf(t.card))?.items?.getOrNull(t.item) }.let { it is DraftSet && !it.done }
            // B2 WO-11: for a barbell lift, what goes on the bar for the weight in the box (or its grey hint) while it is typed.
            val exerciseSettings by model.settings.collectAsState()
            val plates = pad.target?.let { t ->
                val block = draft.blocks.getOrNull(keys.indexOf(t.card)) ?: return@let null
                val set = block.items.getOrNull(t.item) as? DraftSet ?: return@let null
                val name = set.exercise ?: block.exercise
                if (!usesBarbell(exerciseSettings[name]?.barbell ?: -1, name) || model.loadTypeOf(name).let { it == LoadType.CARDIO || it == LoadType.TIMED }) return@let null
                parseNumber(set.weight.ifEmpty { pad.meta.hint })?.let { plateLine(it, model.unitOf(name), model.plateKit(model.unitOf(name))) }
            }
            Keypad(pad.meta, if (rpeOn) rpeNow else null, model.effortRir, padActions::key, { value -> padActions.set { it.copy(rpe = value) } }, padActions::next, onHide = pad::close, canLog = canLog, onLog = padActions::log, plates = plates, flatTop = restBarPx > 0)
        }
    }
    RowDialogHost(rowDialogs)
    }
    }

    if (picking) ExercisePicker(
        model, workouts, onPick = { model.addExercise(it); picking = false }, onDismiss = { picking = false },
        onPickMany = { names -> names.forEach { model.addExercise(it) }; picking = false },
        title = "Add exercise", onPickNext = { model.addExercise(it, afterCurrent = true); picking = false },
    )
    when (val c = confirm) {
        null -> {}
        "cancel" -> if (draft.blocks.any { b -> b.items.any { it is DraftSet && it.done } }) CleanDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Cancel workout?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("The sets you ticked and everything entered in this workout are thrown away.")
                    SlideToConfirm("Slide to discard", "Discard workout", { confirm = null; model.cancelWorkout() }, Modifier.fillMaxWidth())
                    TextButton(onClick = { confirm = null }, modifier = Modifier.fillMaxWidth()) { Text("Keep it") }
                }
            },
            confirmButton = {},
        ) else Confirm("Cancel workout?", "Everything entered in this workout is thrown away.", "Discard", { model.cancelWorkout() }, danger = true) { confirm = null }
        "discard" -> Confirm(
            if (c == "cancel") "Cancel workout?" else "Nothing to save",
            if (c == "cancel") "Everything entered in this workout is thrown away." else "No set is ticked, so there is nothing to save. Discard this workout?",
            "Discard",
            { model.cancelWorkout() },
            danger = true,
        ) { confirm = null }
        else -> CleanDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Finish workout?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    // B2 WO-19: how many, which, and what else is left out.
                    val open = model.unfinishedSets(draft)
                    val empty = model.notDoneSets(draft) - open.size
                    val named = open.take(3).joinToString(", ") { (exercise, number) -> "$exercise set $number" } + if (open.size > 3) " and ${open.size - 3} more" else ""
                    Text("${open.size} ${if (open.size == 1) "set has" else "sets have"} numbers but no tick: $named")
                    if (empty > 0) Text("$empty planned ${if (empty == 1) "set" else "sets"} with no numbers will be left out", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MainButton("Complete unfinished sets", { confirm = null; model.completeUnfinished(); finish() }, Modifier.fillMaxWidth())
                    QuietButton("Discard unfinished sets", { confirm = null; finish() }, Modifier.fillMaxWidth())
                    TextButton(onClick = { confirm = null }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                }
            },
            confirmButton = {},
        )
    }
}

/*
 * The workout's clocks each read the time in a small piece of their own, so the tick of a second redraws only the words it changes and not the
 * whole top bar or title (2026-12-03: each tick recomposed both, about 4 ms of the main thread a second on the emulator).
 */

/** The middle of the workout's top bar: the rest in progress, which a tap opens the ways to change ([onRest]), else the time since the last set ticked. */
@Composable
private fun RowScope.BarClock(restEnd: Long?, lastDone: Long?, start: Long, pastDate: String?, onRest: () -> Unit) {
    val now = nowMillis()
    val rest = restEnd?.let { (it - now) / 1000 }?.takeIf { it > 0 }
    // B2 WO-3: while the rest bar shows the rest, the top says the time the workout has run instead of the same clock twice.
    if (rest != null) Text(
        if (pastDate != null) "" else clock((now - start) / 1000), Modifier.weight(1f).clickable(onClickLabel = "Rest options") { onRest() }.minTouch().wrapContentHeight(Alignment.CenterVertically),
        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    else Text(
        lastDone?.let { "Since last set  ${clock((now - it) / 1000)}" } ?: "",
        Modifier.weight(1f), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The rest draining away, as a line under the top bar ([rememberRestLeft]: drawn again only when it moves a pixel, and read when drawing). */
@Composable
private fun RestLine(end: Long, totalMillis: Long, motion: Boolean) {
    var lineWidth by remember { mutableStateOf(0) }
    val left = rememberRestLeft(end, totalMillis, nowMillis(), lineWidth, motion)
    val bar = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().height(3.dp).onSizeChanged { lineWidth = it.width }.background(MaterialTheme.colorScheme.surfaceVariant).drawBehind { drawRect(bar, size = androidx.compose.ui.geometry.Size(size.width * left.value, size.height)) })
}

/** The time the workout has run, under its name (or the day a past workout is logged for); it travels with the banner's clock ([MorphText]). */
@Composable
private fun WorkoutClock(pastDate: String?, startMillis: Long) {
    val clockText = pastDate?.let { "Logging for " + prettyDate(it) } ?: clock((nowMillis() - startMillis) / 1000)
    MorphText(androidx.compose.ui.text.AnnotatedString(clockText), "clock", onPage = true, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The workout's name, to rename, over the time it has run (or the day it is logged for). */
@Composable
private fun WorkoutTitle(model: AppModel, draft: Draft) {
    // A workout opened from the banner has the banner's name travelling into it and, on Back, out of it again ([MorphText]). The words must
    // already be there when Back is pressed, so they stay a text, and become the name's field on a tap, until it is the one being edited.
    val card = LocalPageCard.current
    var editing by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = Space.l, vertical = Space.s)) {
        val nameStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        if (card != null && !editing) MorphText(
            androidx.compose.ui.text.AnnotatedString(shownName(draft.name)), "name", Modifier.clickable(onClickLabel = "Rename workout") { editing = true }, onPage = true, style = nameStyle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            // 2026-12-09 (audit R-7): a blank name reads "Workout" in grey, so there is always something to tap to rename.
            color = if (draft.name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else androidx.compose.ui.graphics.Color.Unspecified,
        ) else if (card != null) {
            val focus = remember { androidx.compose.ui.focus.FocusRequester() }
            var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(draft.name, androidx.compose.ui.text.TextRange(draft.name.length))) }
            BasicTextField(
                value = field,
                onValueChange = { field = it; if (it.text != draft.name) model.putDraft(draft.copy(name = it.text)) },
                modifier = Modifier.focusRequester(focus),
                singleLine = true,
                textStyle = nameStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        } else BasicTextField(
            value = draft.name,
            onValueChange = { model.putDraft(draft.copy(name = it)) },
            singleLine = true,
            textStyle = nameStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        )
        // Round 47: beside the clock, about how long is left, from the sets not ticked and this workout's own pace ([clean.core.secondsPerSet]).
        val workouts by model.workouts.collectAsState()
        val perSet = remember(workouts, draft.name) { clean.core.secondsPerSet(workouts, draft.name) }
        val setsLeft = draft.blocks.sumOf { b -> b.items.count { it is DraftSet && !it.done } }
        val left = if (draft.pastDate == null && draft.editOf == null) clean.core.timeLeftWords(setsLeft, perSet) else null
        Row(verticalAlignment = Alignment.CenterVertically) {
            WorkoutClock(draft.pastDate, draft.startMillis)
            if (left != null) Text(" · $left", Modifier.testTag("time left"), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // The program's note for this template (stage 3b): a quiet line, nothing to press.
        val allTemplates by model.templates.collectAsState()
        val currentProgram by model.currentProgram.collectAsState()
        val authorNote = programNoteOf(draft.templateId, allTemplates, currentProgram)
        if (authorNote.isNotEmpty()) Text(authorNote, Modifier.padding(top = Space.xs).testTag("program note"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // The workout has no menu of its own: the tag and the gym (Round 55), both optional, are set down quietly beside the note, on one line,
        // so the page is no taller for them.
        NoteLine(draft.note, { model.putDraft(draft.copy(note = it)) }) {
            TagLine(model, draft.tag) { model.putDraft(draft.copy(tag = it)) }
            GymLine(model, draft.gym, live = true, Modifier.padding(start = Space.l)) { model.putDraft(model.draft?.copy(gym = it)) }
        }
    }
}

/**
 * Focus mode: the workout one exercise to a page, swiped between, with a last page for adding an exercise or cancelling.
 * A page is the exercise's next set in large type with a Done button, over the exercise's ordinary card.
 * Reordering by dragging is the list's; here the card's menu still moves an exercise.
 */
@Composable
private fun FocusPages(
    model: AppModel, workouts: List<Workout>, draft: Draft, keys: List<String>, pad: Pad, next: Int?, pager: PagerState,
    onUndo: (String, () -> Unit) -> Unit, onChange: (Int, DraftBlock, DraftBlock?) -> Unit,
    onAdd: () -> Unit, onCancel: (() -> Unit)?, onFinish: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        WorkoutTitle(model, draft)
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { keys.getOrNull(it) ?: "end" }) { page ->
            val block = draft.blocks.getOrNull(page)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (block != null) {
                    val slot = remember { FocusSlot() }
                    FocusHeader(model, block, slot.info, page + 1, draft.blocks.size)
                    val last = draft.blocks.lastIndex
                    val isNext = next == page
                    val reorder = remember(page, last, isNext) {
                        Reorder(
                            collapsed = false, lifted = false, canUp = page > 0, canDown = page < last, move = { model.moveExercise(page, it) },
                            start = {}, drag = {}, end = {}, held = false, offset = { 0f }, next = isNext, superset = { model.toggleSuperset(page) },
                        )
                    }
                    BlockCard(model, workouts, block, reorder, keys[page], pad, Modifier, onSwitch = { model.switchVariation(page, it) }, onUndo = onUndo, slot = slot) { changed -> onChange(page, block, changed) }
                }
                Column(Modifier.fillMaxWidth().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    // B2 WO-2: the last page ends on Finish too.
                    if (block == null) MainButton("Finish workout", onFinish, Modifier.fillMaxWidth())
                    QuietButton("Add exercise", onAdd, Modifier.fillMaxWidth())
                    if (block == null && onCancel != null) DangerButton("Cancel workout", onCancel)
                    Spacer(Modifier.height(120.dp))
                }
            }
        }
    }
}

/** The top of a focus page: the exercise, which set is next, its weight × reps in large type, last time, and Done. */
@Composable
private fun FocusHeader(model: AppModel, block: DraftBlock, info: FocusInfo?, position: Int, count: Int) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Caption("Exercise $position of $count")
        Text(
            block.exercise,
            Modifier.clickable { model.open(Screen.ExerciseDetail(block.exercise, tab = WORKOUT_EXERCISE_TAB)) }.minTouch().wrapContentHeight(Alignment.CenterVertically).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
        )
        if (info == null) {
            Text(if (block.items.any { it is DraftSet }) "All sets done" else "No sets yet", Modifier.padding(vertical = Space.m), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        Text("Set ${info.number} of ${info.total}${info.side?.let { " · $it" }.orEmpty()}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        @Composable
        fun RowScope.Value(text: String, typed: Boolean, unit: String, reps: Boolean, spoken: String) {
            // 2026-12-09 (audit R-2): each value takes its own share of the line, on one line, stepping down in size rather than breaking inside its digits.
            val fit = rememberFitScale(text)
            Row(Modifier.weight(1f, fill = false).clickable(onClickLabel = "Edit") { info.onEdit(reps) }.minTouch().semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.Bottom) {
                Text(
                    text.ifEmpty { NONE }, Modifier.weight(1f, fill = false), style = fit.fitted(MaterialTheme.typography.displaySmall), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, onTextLayout = fit::onLayout,
                    color = if (typed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = hintAlpha()),
                )
                if (unit.isNotEmpty()) Text(" $unit", Modifier.padding(bottom = Space.s), maxLines = 1, softWrap = false, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Value(if (info.weight.isEmpty()) "" else info.weightSign + info.weight, info.weightTyped, info.weightUnit, false, "Weight, ${if (info.weight.isEmpty()) "empty" else "${info.weightSign}${info.weight}"} ${info.weightUnit}")
            Text("  ×  ", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Value(info.reps, info.repsTyped, info.repsUnit, true, "${if (info.repsUnit.isEmpty()) "Reps" else "Time"}, ${info.reps.ifEmpty { "empty" }} ${info.repsUnit.ifEmpty { "reps" }}")
        }
        info.last?.let { Text("Last time $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        // The same tick as the row's own box; a taller button when one-handed.
        MainButton(
            "Done", info.onDone,
            Modifier.fillMaxWidth().padding(top = Space.s).heightIn(min = 56.dp).semantics { contentDescription = "Done, ${info.spoken}" },
        )
    }
}

/** How deep the zone at the list's top is: a finger inside it scrolls the list up, faster the nearer the edge (round 33: 72 dp before). */
val REORDER_TOP_ZONE = 56.dp
/** How deep the zone at the bottom of what is visible is (round 33: 72 dp before, measured from the list's full height, under the number pad and the rest bar). */
val REORDER_BOTTOM_ZONE = 40.dp

/**
 * The scroll push for a held card whose finger is [fingerY] from the list's top: -1 to 1, negative up. [visibleBottom] is where the list's end is
 * really seen: its height less the number pad and the rest bar that float over it, not its full height.
 */
fun reorderPush(fingerY: Float, visibleBottom: Float, topZone: Float, bottomZone: Float): Float = when {
    fingerY < topZone -> -(topZone - fingerY) / topZone
    fingerY > visibleBottom - bottomZone -> (fingerY - (visibleBottom - bottomZone)) / bottomZone
    else -> 0f
}.coerceIn(-1f, 1f)

/** Holding and dragging the cards of a list whose first item is a title and whose last is a footer; the workout page and the page that corrects a finished one. */
internal class CardDrag(
    val roomTop: () -> Float, val roomBottom: () -> Float,
    /** The card under the finger, and that card or the one still settling. */
    val dragging: () -> Int?, val held: () -> Int?,
    val start: (Int, Float?) -> Unit, val drag: (Float) -> Unit, val end: () -> Unit, val offset: () -> Float,
)

@Composable
internal fun rememberCardDrag(list: LazyListState, count: Int, cover: () -> Float, move: (Int, Int) -> Unit): CardDrag {
    val countNow by rememberUpdatedState(count)
    val coverNow by rememberUpdatedState(cover)
    val moveNow by rememberUpdatedState(move)
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val motion = LocalMotion.current
    val density = LocalDensity.current
    // Holding an exercise's name folds every card down to its name; dragging then moves it among
    // the others, and letting go unfolds them again. The held card is drawn where the finger is
    // (`fingerY` against its slot in the list), so it does not jump when it swaps with a neighbour,
    // and it swaps when its centre passes the neighbour's centre.
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    // The card still settling into its slot after the finger lifted, and how far it is from it.
    var dropIndex by remember { mutableStateOf<Int?>(null) }
    var settleOffset by remember { mutableStateOf(0f) }
    var fingerY by remember { mutableStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    // Where the finger took hold of the card, from the card's top (the middle of the name row until a card says), and how near an edge the list scrolls.
    val grabDefault = with(density) { 34.dp.toPx() }
    var grabPx by remember { mutableStateOf(grabDefault) }
    val topZonePx = with(density) { REORDER_TOP_ZONE.toPx() }
    val bottomZonePx = with(density) { REORDER_BOTTOM_ZONE.toPx() }
    // A folded card's name sits this far lower in its row than the unfolded card's (the row is 52 dp, the unfolded one 48), so the folded card starts that much higher.
    val foldedLift = with(density) { 2.dp.toPx() }
    // Room above and below the list while it is folded, so the folded list can sit around the held name wherever that is on the screen.
    var roomTop by remember { mutableStateOf(0f) }
    var roomBottom by remember { mutableStateOf(0f) }
    val scrollPx = with(density) { 12.dp.toPx() }
    /** The list's entry for the card at [index]; the item before the cards is the title. */
    fun slot(index: Int) = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index + 1 }
    /** Where an entry's top is on the screen (its offset counts from the list's padded start). */
    fun top(item: androidx.compose.foundation.lazy.LazyListItemInfo) = item.offset + list.layoutInfo.beforeContentPadding
    /** How far the held card is drawn from its slot. */
    fun heldOffset(): Float = dragIndex?.let { i -> slot(i)?.let { fingerY - grabPx - top(it) } } ?: settleOffset
    fun dragBy(dy: Float) { if (dragIndex != null) fingerY += dy }
    /** Gives the list [top] and [bottom] of room at its ends, every card staying where it is on the screen. */
    fun reroom(top: Float, bottom: Float) {
        val first = list.layoutInfo.visibleItemsInfo.firstOrNull() ?: return
        val before = list.layoutInfo.beforeContentPadding
        val padding = before - roomTop + top
        roomTop = top
        roomBottom = bottom
        list.requestScrollToItem(first.index, (padding - (first.offset + before)).coerceAtLeast(0f).toInt())
    }
    /** Cuts the room given at the ends down to what is needed: a blank above the title or below the last entry, when they are on the screen. */
    fun trimRoom() {
        val info = list.layoutInfo
        val low = info.beforeContentPadding - roomTop
        val title = info.visibleItemsInfo.firstOrNull { it.index == 0 }
        val footer = info.visibleItemsInfo.firstOrNull { it.index == countNow + 1 }
        reroom(
            if (title != null) (top(title) - low).coerceAtLeast(0f) else 0f,
            if (footer != null) (info.viewportSize.height - (top(footer) + footer.size)).toFloat().coerceAtLeast(0f) else 0f,
        )
    }
    fun drop() {
        val i = dragIndex ?: return
        // The cards unfold with the dropped one where it was let go (as far as the list's ends allow).
        val held = fingerY - grabPx
        val room = list.layoutInfo.viewportSize.height.toFloat()
        val low = list.layoutInfo.beforeContentPadding - roomTop
        roomTop = room
        roomBottom = room
        list.requestScrollToItem(i + 1, (low + room - held).coerceAtLeast(0f).toInt())
        settleOffset = 0f
        dragIndex = null
        dropIndex = i
        settling = scope.launch {
            withFrameNanos { }
            withFrameNanos { }
            trimRoom()
            if (motion) Animatable(settleOffset).animateTo(0f, Motion.short()) { settleOffset = value }
            settleOffset = 0f
            dropIndex = null
            // The room kept above the title (and below the last card) so nothing jumped while folded is given back: the list glides
            // up to its normal top. Kept, it left a blank half screen above the workout's title until the page was left (the user's
            // screenshot, 2026-11-19).
            val fromTop = roomTop
            val fromBottom = roomBottom
            if (fromTop > 0f || fromBottom > 0f) {
                if (motion) Animatable(1f).animateTo(0f, Motion.short()) { roomTop = fromTop * value; roomBottom = fromBottom * value }
                roomTop = 0f
                roomBottom = 0f
            }
        }
    }
    LaunchedEffect(dragIndex != null) {
        var frames = 0
        while (dragIndex != null) {
            withFrameNanos { }
            val i = dragIndex ?: break
            // Once the folded list is laid out, the room it was given is cut down to what it needs, with the held card staying where it is.
            if (++frames == 2) trimRoom()
            // Near the top or bottom the list scrolls, faster the nearer the edge; the card stays under the finger.
            val viewport = list.layoutInfo.viewportSize.height
            val push = reorderPush(fingerY, viewport - coverNow(), topZonePx, bottomZonePx)
            if (push != 0f) list.scrollBy(push.coerceIn(-1f, 1f) * scrollPx)
            // One step per frame, when the card's centre has passed the neighbour's centre.
            val me = slot(i) ?: continue
            val centre = fingerY - grabPx + me.size / 2f
            // Never past the ends: the entries before and after the cards are the title and the footer.
            val below = if (i < countNow - 1) slot(i + 1) else null
            val above = if (i > 0) slot(i - 1) else null
            val by = when {
                below != null && centre > top(below) + below.size / 2f -> 1
                above != null && centre < top(above) + above.size / 2f -> -1
                else -> 0
            }
            if (by != 0) {
                moveNow(i, by)
                haptic(Haptic.Tick)
                dragIndex = i + by
            }
        }
    }
    fun start(index: Int, grab: Float?) {
        haptic(Haptic.Tick)
        settling?.cancel()
        settleOffset = 0f
        dropIndex = null
        // The card is held where it was touched, so it does not jump as it is picked up. Its name stays where it is
        // on the screen: the folded list is laid out around it, above it the cards before it and below it those after.
        grabPx = (grab ?: grabDefault) + foldedLift
        fingerY = (slot(index)?.let { top(it) } ?: 0) + grabPx - foldedLift
        val room = list.layoutInfo.viewportSize.height.toFloat()
        val low = list.layoutInfo.beforeContentPadding - roomTop
        roomTop = room
        roomBottom = room
        list.requestScrollToItem(index + 1, (low + room - (fingerY - grabPx)).coerceAtLeast(0f).toInt())
        dragIndex = index
    }
    return remember {
        CardDrag({ roomTop }, { roomBottom }, { dragIndex }, { dragIndex ?: dropIndex }, ::start, ::dragBy, ::drop, ::heldOffset)
    }
}

/** What a card needs to be moved among the others: from its menu, or by holding its name and dragging. */
private class Reorder(
    val collapsed: Boolean, val lifted: Boolean, val canUp: Boolean, val canDown: Boolean,
    /** [start] is given how far under the card's top the finger took hold, when the card knows. */
    val move: (Int) -> Unit, val start: (Float?) -> Unit, val drag: (Float) -> Unit, val end: () -> Unit,
    /** The card is the one picked up, or still settling after it was let go, and how far it is drawn from its slot. */
    val held: Boolean, val offset: () -> Float,
    /** Whether this card holds the set to do next, and how to link it with the card below as a superset. */
    val next: Boolean, val superset: () -> Unit,
)

/** What a set is read against: its variation's unit, way of logging, sessions and PRs. */
class SetContext(
    val unit: String, val loadType: LoadType, val sessions: List<clean.core.Session>, val sided: SideRecords, val bests: SidedBests,
    /** What its progression scheme (if it has one) aims for in each working set, from the last session; the left half's in a left and right card. */
    val targets: List<Target> = emptyList(),
    /** The right half's targets in a left and right card, from the last session's right sets. */
    val rightTargets: List<Target> = emptyList(),
) {
    /** The comparable figure: for each record the weaker side's (the only figure of an ordinary exercise). */
    val records: ExerciseRecords get() = sided.comparable

    /** One step of weight for this exercise: the smallest jump ever logged, or 5 for pounds. Worked out once, when first asked for. */
    val step: Double by lazy { if (unit == "lb") 5.0 else weightStep(sessions) }
}

/** What one [SetContext] was made from; the context is the current one while all of these are the same. */
private class SetContextEntry(
    var workouts: List<Workout>, val sessions: List<clean.core.Session>, val rule: OneRm, val bodyweights: clean.core.Bodyweights, val scheme: Progression?, val paired: Boolean,
    val loadType: LoadType, val unit: String, val context: SetContext,
)

/**
 * What the sets of [exercise] (a card's own or a variation in it) are read against, kept per exercise in the model: the cards of a workout asked for
 * it on the main thread when the page opened. [AppModel] works the ones of a workout's cards out ahead, off the main thread, as the workout changes.
 */
fun AppModel.setContextFor(
    exercise: String, workouts: List<Workout>, rule: OneRm, bodyweights: clean.core.Bodyweights, scheme: Progression?, paired: Boolean,
): SetContext {
    val type = loadTypeOf(exercise)
    val unit = unitOf(exercise)
    (setContextCache[exercise] as? SetContextEntry)?.let { e ->
        if (e.rule == rule && e.bodyweights === bodyweights && e.scheme == scheme && e.paired == paired && e.loadType == type && e.unit == unit) {
            if (e.workouts === workouts) return e.context
            // Round 48: another workout saved or deleted leaves this exercise's sessions as they were, and the context with them.
            if (sessionsIn(workouts, exercise) == e.sessions) { e.workouts = workouts; return e.context }
        }
    }
    val done = sessionsIn(workouts, exercise)
    val last = done.lastOrNull()
    // Left and right: each side aims from its own last sets, and the weight goes up when both reached the top.
    val (left, right) = scheme?.let { sc ->
        if (paired) nextForSides(last?.forSide(Side.LEFT)?.sets.orEmpty(), last?.forSide(Side.RIGHT)?.sets.orEmpty(), sc, type)
        else nextFor(carriedSets(last, false, Side.LEFT), sc, type) to emptyList()
    } ?: (emptyList<Target>() to emptyList())
    val made = SetContext(unit, type, done, recordsBySide(done, rule, type, bodyweights::at), prBestsBySide(done, type, bodyweights::at, rule), left, right)
    setContextCache[exercise] = SetContextEntry(workouts, done, rule, bodyweights, scheme, paired, type, unit, made)
    return made
}

/** A variation's name without the overall exercise in front: `Pull Up (Wide Grip)` is `Wide Grip`. */
fun shortVariation(name: String, overall: String): String {
    val rest = name.removePrefix(overall).trim().removePrefix("-").trim()
    return when {
        rest.isEmpty() -> "Standard"
        rest.startsWith("(") && rest.endsWith(")") && rest.count { it == '(' } == 1 -> rest.substring(1, rest.length - 1)
        // Round 57: stacked labels, `(Neutral Grip) (Shoulder Width)`, read as `Neutral Grip · Shoulder Width`.
        rest.startsWith("(") && rest.endsWith(")") && ") (" in rest && rest.count { it == '(' } == rest.count { it == ')' } -> rest.substring(1, rest.length - 1).split(") (").joinToString(" · ")
        else -> rest
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockCard(model: AppModel, workouts: List<Workout>, block: DraftBlock, reorder: Reorder, id: String, pad: Pad, modifier: Modifier, onSwitch: (String) -> Unit, onUndo: (String, () -> Unit) -> Unit, slot: FocusSlot? = null, onChange: (DraftBlock?) -> Unit) {
    // The workout this card belongs to: the one in progress, or a finished one on the Correct page.
    val owner = LocalDraftSlot.current ?: model.liveSlot
    val correcting = owner.correcting
    // Keyed on the settings so the card redraws when the exercise's unit, load type or sticky note is saved.
    val settings by model.settings.collectAsState()
    val unit = remember(settings, block.exercise) { model.unitOf(block.exercise) }
    val loadType = remember(settings, block.exercise) { model.loadTypeOf(block.exercise) }
    val sticky = settings[block.exercise]?.note.orEmpty()
    val stickyColor by model.stickyColor.collectAsState()
    val auto by model.auto.collectAsState()
    val sessions = remember(workouts, block.exercise) { model.sessionsIn(workouts, block.exercise) }
    val previous = carriedSets(sessions.lastOrNull(), block.paired, Side.LEFT)
    // Program PRs, stage B (2026-12-10): in a workout from a template of the program, Previous reads the last time in this card's slot during the era (null: not applicable).
    val programNow by model.programPrs.collectAsState()
    val slotOn by model.programSlotOn.collectAsState()
    val slotDraft = owner.draft
    val slotPrevious = remember(slotDraft, programNow, slotOn, correcting, block.id) { if (correcting) null else model.slotPrevious(slotDraft, block.id, programNow) }
    val bodyweights by model.bodyweights.collectAsState()
    val rule by model.oneRm.collectAsState()
    val schemes by model.progressions.collectAsState()
    // Done left and right: the sets are drawn as pairs, one row each, though they are stored as ordinary sets (the card's own marker).
    val paired = block.paired
    val sided = remember(sessions, loadType, bodyweights, rule) {
        model.cachedExerciseStats(block.exercise, workouts, loadType, bodyweights, rule)?.sided ?: recordsBySide(sessions, rule, loadType, bodyweights::at)
    }
    val records = sided.comparable
    // Today's bodyweight, if there is a weigh-in close enough; a bodyweight or assisted lift needs it.
    val bodyweight = remember(bodyweights) { bodyweights.at(strongDate(currentMillis())) }
    var menu by remember { mutableStateOf(false) }
    var editingSticky by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var switching by remember { mutableStateOf(false) }
    var explaining by remember { mutableStateOf(false) }
    var progressing by remember { mutableStateOf(false) }
    val variations = remember(settings, block.exercise) { model.variationsOf(block.exercise) }
    val overall = remember(settings, block.exercise) { model.overallOf(block.exercise) }
    // Every variation in this card, the card's own first, each with what its sets are read against.
    val names = remember(block) { (listOf(block.exercise) + block.items.filterIsInstance<DraftSet>().mapNotNull { it.exercise }).distinct() }
    val contexts = remember(settings, workouts, bodyweights, names, rule, schemes, paired) {
        names.associateWith { n -> model.setContextFor(n, workouts, rule, bodyweights, schemes[n], paired) }
    }
    // The variations done before or in use in this card, worked out once for the chips and every set's menu.
    val quick = remember(variations, names, workouts) { variations.filter { model.hasHistory(it) || it in names } }
    val reorderNow by rememberUpdatedState(reorder)
    val finished = block.items.any { it is DraftSet } && block.items.all { it !is DraftSet || it.done }
    var unfolded by remember(finished) { mutableStateOf(false) }
    val compact = model.flag("workout.compact")
    val focusManager = LocalFocusManager.current
    // The set to do next, when it is in this card.
    val nextItem = if (reorder.next) block.items.indexOfFirst { it is DraftSet && !it.done } else -1
    // The one highlight on the next set, gliding from row to row; and where a set has just come into the card (Undo, Add set).
    val skin = workoutSkin()
    val nextGlide = remember { Glide(nextItem) }
    val glideMotion = LocalMotion.current
    LaunchedEffect(nextItem, glideMotion, block.items.size) { nextGlide.go(nextItem, glideMotion) }
    // When a rest runs out the next set's row glows once in the accent (in over 150 ms, out over 600); the rest panel's edge light is its own.
    val glowColour = LocalLook.current.orange
    val ranOutBefore = remember { model.restRanOut }
    LaunchedEffect(model.restRanOut) { if (model.restRanOut != ranOutBefore && nextItem >= 0 && glideMotion) nextGlide.flash() }
    val arrivals = remember { Arrivals(block.items) }
    remember(block.items) { arrivals.update(block.items) }
    fun rowAt(index: Int) = Modifier.onGloballyPositioned { nextGlide.rows[index] = it }
    var resting by remember { mutableStateOf(false) }
    var warming by remember { mutableStateOf(false) }
    var platesFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    /** The set the stopwatch sheet is open for, and the seconds it took last time. */
    var timing by remember { mutableStateOf<Pair<Int, Int?>?>(null) }

    /**
     * Lays out the preferred working and drop sets in place of the sets not ticked yet, filled with
     * the weight and reps to aim for: one that beats the best estimated 1RM, from the best set of
     * the last session. Warm-ups come first, starting at half the working weight and stepping up
     * evenly; a drop set is a fifth lighter. With no history the sets are left empty.
     */
    fun autoFill() {
        val last = sessions.lastOrNull()
        val ctx = contexts.getValue(block.exercise)
        val step = weightStep(sessions)
        /** What one side's sets are laid out with: the weight and reps to aim for, a drop's weight, the warm-up weights, and the scheme's targets. */
        class Plan(val weight: String, val reps: String, val dropWeight: String, val warm: List<String>, val progressed: List<Target>)
        fun plan(series: List<clean.core.SetItem>, e1rm: Double?, progressed: List<Target>): Plan {
            val best = series
                .filter { it.type != SetType.WARMUP && it.type != SetType.DROP && it.weight != null && (it.reps ?: 0) >= 1 }
                .maxByOrNull { it.weight!! * (1 + it.reps!! / 30.0) }
            if (best == null || loadType == LoadType.TIMED || loadType == LoadType.CARDIO) return Plan("", "", "", List(auto.third) { "" }, progressed)
            val from = Target(best.weight!!, best.reps!!)
            // Only a plain loaded lift goes up in weight by rule; where bodyweight is part of the load it is one more rep.
            val target = progressed.firstOrNull() ?: if (loadType == LoadType.NORMAL) nextTarget(from, e1rm, step, rule) else Target(from.weight, from.reps + 1)
            return Plan(
                model.suggestedEntry(block.exercise, target.weight, unit), target.reps.toString(),
                model.suggestedEntry(block.exercise, if (loadType == LoadType.NORMAL) roundHalfUp(target.weight * 0.8 / step) * step else target.weight, unit),
                // One warm-up is half the working weight; more of them step up evenly from there.
                List(auto.third) { i -> model.suggestedEntry(block.exercise, if (loadType == LoadType.NORMAL) roundHalfUp(target.weight * (0.5 + 0.5 * i / auto.third) / step) * step else target.weight, unit) },
                progressed,
            )
        }
        // With a progression scheme its targets set the working sets, set by set (the last one repeats if the layout has more sets).
        // Left and right: each side is laid out from its own last sets and its own targets.
        val left = if (paired) plan(last?.forSide(Side.LEFT)?.sets.orEmpty(), sided.left.estimated1Rm?.value, ctx.targets)
        else plan(carriedSets(last, false, Side.LEFT), records.estimated1Rm?.value, ctx.targets)
        val right = if (paired) plan(last?.forSide(Side.RIGHT)?.sets.orEmpty(), sided.right.estimated1Rm?.value, ctx.rightTargets) else left
        model.message = if (left.weight.isEmpty() && right.weight.isEmpty()) "Nothing to go on yet, so the sets are empty"
        else if (!paired || (left.weight == right.weight && left.reps == right.reps)) "Aiming for ${left.weight} $unit × ${left.reps}"
        else "Aiming for ${left.weight} $unit × ${left.reps} left, ${right.weight} $unit × ${right.reps} right"
        // Left and right: a pair with either side ticked stays whole, and each layout set is laid out as a pair.
        val holding = if (paired) sidePairs(block.items.map { it is DraftSet }).filter { (l, r) -> listOfNotNull(l, r).any { (block.items[it] as DraftSet).done } }.flatMap { listOfNotNull(it.first, it.second) }.toSet() else emptySet()
        val kept = block.items.filterIndexed { i, it -> it !is DraftSet || it.done || i in holding }
        fun round(l: DraftSet, r: DraftSet) = if (paired) listOf(l, r) else listOf(l)
        fun working(p: Plan, i: Int) = p.progressed.getOrNull(minOf(i, p.progressed.lastIndex))?.let { DraftSet(SetType.NORMAL, model.suggestedEntry(block.exercise, it.weight, unit), it.reps.toString()) } ?: DraftSet(SetType.NORMAL, p.weight, p.reps)
        // Sets already filled in by hand are replaced; they can be put back for a few seconds.
        val before = owner.draft.takeIf { block.items.any { it is DraftSet && !it.done && (it.weight.isNotEmpty() || it.reps.isNotEmpty()) } }
        onChange(block.copy(items = kept +
            List(auto.third) { i -> round(DraftSet(SetType.WARMUP, left.warm[i], left.reps), DraftSet(SetType.WARMUP, right.warm[i], right.reps)) }.flatten() +
            List(auto.first) { i -> round(working(left, i), working(right, i)) }.flatten() +
            List(auto.second) { round(DraftSet(SetType.DROP, left.dropWeight, left.reps), DraftSet(SetType.DROP, right.dropWeight, right.reps)) }.flatten()))
        if (before != null) onUndo("Sets replaced") { owner.put(before) }
    }

    fun replace(index: Int, item: DraftItem?) {
        val items = block.items.toMutableList()
        if (item == null) items.removeAt(index) else items[index] = item
        onChange(block.copy(items = items))
    }

    /**
     * 2026-12-09 (audit E-2): a tap on last time's set copies it into the boxes of an open set, with a light tick and "Last time copied" in the Undo bar, so what was
     * typed there comes back. A ticked set is never touched (its cell is not a button), and a set already showing those numbers changes nothing.
     */
    fun copyLast(index: Int, set: DraftSet, weight: String, reps: String) {
        if (set.done || (set.weight == weight && set.reps == reps)) return
        val before = owner.draft
        replace(index, set.copy(weight = weight, reps = reps))
        model.buzz(Haptic.Tick)
        if (before != null) onUndo("Last time copied") { owner.put(before) }
    }

    val linked = MaterialTheme.colorScheme.tertiary
    // 1 while picked up, 0 otherwise: the card grows a little and throws a shadow.
    val lift by animateFloatAsState(if (reorder.lifted) 1f else 0f, if (LocalMotion.current) Motion.short() else snap(), label = "lift")
    val liftShadow = with(LocalDensity.current) { 8.dp.toPx() }
    val card = cardShape()
    // Where the card and its name are laid out, to know how far under the card's top a finger took hold of the name.
    // Plain holders, not state: nothing is redrawn when the card scrolls.
    val placed = remember { arrayOfNulls<LayoutCoordinates>(2) }
    val nameSource = remember { MutableInteractionSource() }
    Column(
        modifier.fillMaxWidth()
            // The held card is drawn at the finger, over its neighbours.
            .zIndex(if (reorder.held) 1f else 0f)
            .graphicsLayer { translationY = if (reorder.held) reorder.offset() else 0f }
            .onGloballyPositioned { placed[0] = it }
            .padding(top = Space.s, bottom = Space.s)
            // The exercises of a superset are joined by a line down their left edge.
            .drawBehind { if (block.superset != null) drawRect(linked, Offset(4.dp.toPx(), 0f), Size(3.dp.toPx(), size.height)) },
    ) {
        if (block.superset != null) Caption("Superset", Modifier.padding(start = Space.l))
        // A swipe on the name removes the exercise (with Undo) in the direction the set swipes use for removing; not in focus mode,
        // where a sideways swipe turns the page. It stays in place while the cards are folded to reorder: the hold owns the finger
        // then, and taking the swipe's detector away mid-hold would end the hold.
        val feel = LocalFeel.current
        val removeSwipe = SwipeAction("Remove", CleanIcons.Delete, LocalCleanColors.current.danger, true) { if (!reorderNow.collapsed) onChange(null) }
        val swipeLeft = removeSwipe.takeIf { removesExercise(feel.swipeLeft) && slot == null }
        val swipeRight = removeSwipe.takeIf { removesExercise(feel.swipeRight) && slot == null }
        OptionalSwipe(swipeLeft, swipeRight) {
        Row(
            Modifier.then(if (reorder.collapsed) Modifier.height(52.dp).padding(horizontal = Space.s) else Modifier)
                .graphicsLayer { scaleX = 1f + 0.03f * lift; scaleY = scaleX; shadowElevation = liftShadow * lift; shape = card }
                .then(if (reorder.collapsed) Modifier.background(if (reorder.lifted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, card) else Modifier)
                .padding(start = Space.l, end = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                block.exercise,
                Modifier.weight(1f).onGloballyPositioned { placed[1] = it }.pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(onDragStart = { touch ->
                        val card = placed[0]?.takeIf { it.isAttached }
                        val name = placed[1]?.takeIf { it.isAttached }
                        reorderNow.start(if (card != null && name != null) card.localPositionOf(name, touch).y else null)
                    }, onDragEnd = { reorderNow.end() }, onDragCancel = { reorderNow.end() }) { change, amount ->
                        change.consume()
                        reorderNow.drag(amount.y)
                    }
                // No ripple while the cards are folded for reordering: the press that picked the card up would stay drawn behind the name, and its release is not a tap.
                }.clickable(nameSource, if (reorder.collapsed) null else LocalIndication.current) { if (!reorderNow.collapsed) model.open(Screen.ExerciseDetail(block.exercise, tab = WORKOUT_EXERCISE_TAB)) },
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                // R-11: a folded row is 52 dp tall, so its name keeps to one line.
                maxLines = if (reorder.collapsed) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            IconButton(onClick = { menu = true }) { Icon(CleanIcons.More, "Exercise options", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        }
        if (menu) Sheet({ menu = false }, block.exercise) {
            // B2 WO-14 (mockup 13): the four things done most as tiles, then the rest in three groups with a small caption each.
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                MenuTile("Warm-up", CleanIcons.Up) { menu = false; warming = true }
                MenuTile("Auto-fill", CleanIcons.Bolt) { menu = false; autoFill() }
                // A note goes above the sets it is about; a card already opening with one gets no second.
                MenuTile("Note", CleanIcons.Notes) {
                    menu = false
                    if (block.items.firstOrNull() !is DraftNote) onChange(block.copy(items = listOf(DraftNote()) + block.items))
                }
                // Correcting a finished workout has no rest to time.
                if (!correcting) MenuTile("Rest", CleanIcons.TimerLine) { menu = false; resting = true }
            }
            Caption("Order", Modifier.padding(start = Space.xl, top = Space.s))
            SheetRow("Move up", CleanIcons.Up, enabled = reorder.canUp) { menu = false; reorder.move(-1) }
            SheetRow("Move down", CleanIcons.Down, enabled = reorder.canDown) { menu = false; reorder.move(1) }
            SheetRow(if (block.superset == null) "Superset with the next exercise" else "Take out of the superset", CleanIcons.Link, enabled = block.superset != null || reorder.canDown) { menu = false; reorder.superset() }
            // 2026-12-09 (audit E-3): the end-of-list button is far from the middle of a long workout, so the new exercise can be asked for from the card it follows.
            SheetRow("Add exercise after this", CleanIcons.Add) { menu = false; adding = true }
            Caption("Change", Modifier.padding(start = Space.xl, top = Space.s))
            SheetRow("Switch variation", CleanIcons.Swap) { menu = false; switching = true }
            SheetRow("Replace exercise", CleanIcons.Refresh) { menu = false; replacing = true }
            Caption("More", Modifier.padding(start = Space.xl, top = Space.s))
            // Tapping the note itself edits it, so the menu only needs to add one or take it away.
            if (sticky.isEmpty()) SheetRow("Add sticky note", CleanIcons.Pin) { menu = false; editingSticky = true }
            else SheetRow("Remove sticky note", CleanIcons.Pin) {
                menu = false
                val old = sticky
                model.putSetting(block.exercise) { it.copy(note = "") }
                onUndo("Sticky note removed") { model.putSetting(block.exercise) { it.copy(note = old) } }
            }
            SheetRow("Progression", CleanIcons.Up, value = schemes[block.exercise]?.let { "${it.minReps}–${it.maxReps} reps" } ?: "Off") { menu = false; progressing = true }
            // B2 WO-11: the plates line follows this, by default the name's "(Barbell)".
            SheetRow("Uses a barbell", CleanIcons.Add, value = if (model.usesBarbell(block.exercise)) "On" else "Off") {
                menu = false
                val was = model.usesBarbell(block.exercise)
                val own = settings[block.exercise]?.barbell ?: -1
                model.putSetting(block.exercise) { it.copy(barbell = if (was) 0 else 1) }
                onUndo(if (was) "Barbell off" else "Barbell on") { model.putSetting(block.exercise) { it.copy(barbell = own) } }
            }
            SheetRow("Left and right", CleanIcons.LeftRight, value = if (paired) "On" else "Off") {
                menu = false
                val before = owner.draft
                val was = paired
                model.setSides(block.exercise, !was)
                onUndo(if (was) "Left and right off" else "Left and right on") { model.setSides(block.exercise, was); owner.put(before) }
            }
            SheetGap()
            // 2026-12-09 (audit E-7): losing logged sets of a lift asks first (a card with none done goes at once); the Undo bar is the net either way.
            val doneSets = block.items.count { it is DraftSet && it.done }
            SheetRow(if (doneSets == 0) "Remove exercise" else "Remove exercise and its ${if (doneSets == 1) "1 done set" else "$doneSets done sets"}", CleanIcons.Delete, danger = true) {
                menu = false
                if (doneSets == 0) onChange(null) else removing = true
            }
        }
        // While an exercise is being dragged only the names show; the rest folds away and unfolds again.
        val fold = LocalMotion.current
        AnimatedVisibility(
            !reorder.collapsed,
            enter = Motion.appear(fold),
            exit = Motion.vanish(fold),
        ) {
        Column {
            // An exercise with every set ticked takes little room: its sets in a line or two, opening up again when touched.
            val folded = compact && finished && !unfolded
            AnimatedVisibility(folded, enter = Motion.foldIn(fold, Motion.FOLD / 3), exit = Motion.foldOut(fold)) {
                // One short line per set, its number or letter in the set type's colour as in the full rows.
                Column(Modifier.fillMaxWidth().clickable { unfolded = true }.padding(horizontal = Space.l, vertical = Space.xxs)) {
                    var n = 0
                    for (set in block.items.filterIsInstance<DraftSet>()) {
                        if (set.type.numbered) n++
                        val c = contexts[set.exercise ?: block.exercise] ?: contexts.getValue(block.exercise)
                        Row {
                            Text(if (set.type == SetType.NORMAL) n.toString() else set.type.letter, Modifier.width(36.dp), style = MaterialTheme.typography.bodySmall, color = typeColor(set.type), fontWeight = FontWeight.Bold)
                            Text(
                                when (c.loadType) {
                                    LoadType.CARDIO -> "${set.weight} km, ${set.reps} min"
                                    LoadType.TIMED -> "${set.weight.ifEmpty { "0" }} ${c.unit}, ${set.reps} s"
                                    else -> "${set.weight.ifEmpty { "0" }} ${c.unit} × ${set.reps}"
                                },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                }
                }
            }
            if (folded && slot != null) SideEffect { slot.info = null }
            AnimatedVisibility(!folded, enter = Motion.foldIn(fold), exit = Motion.foldOut(fold)) {
            CompositionLocalProvider(LocalSwipeWatch provides nextGlide::watch, LocalNextGlide provides nextGlide) {
            Column(Modifier.onGloballyPositioned { nextGlide.container = it }.drawBehind { nextGlide.draw(this, skin.rowNext, glowColour) }) {
            // A goal not reached yet, quietly under the name; it leads to the goal on the exercise's page.
            val goal = remember(settings, block.exercise) { parseGoal(settings[block.exercise]?.goal) }
            val goalMet = remember(sessions, goal, loadType, bodyweights, rule) { goal?.let { (kg, reps) -> goalReachedOn(sessions, kg, reps, rule, loadType, bodyweights::at) } }
            if (goal != null && goalMet == null) {
                val goalShare = remember(sessions, goal, loadType, bodyweights, rule) { exerciseGoalProgress(sessions, goal.first, goal.second, rule, loadType, bodyweights::at, LocalDate.now())?.fraction }
                val sign = when (loadType) { LoadType.BODYWEIGHT -> "+"; LoadType.ASSISTED -> "−"; else -> "" }
                Text(
                    "Goal $sign${showWeight(goal.first, unit)} × ${goal.second}" + (goalShare?.let { ", ${clean.core.percentText(roundHalfUp(it * 100))}" } ?: ""),
                    Modifier.clickable { model.open(Screen.ExerciseDetail(block.exercise, tab = 0)) }.padding(horizontal = Space.l, vertical = Space.xxs),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // With no progression scheme of its own, one quiet line of what to try: last time's best set and the set that
            // beats the best estimated 1RM (reps first, then weight, as auto-fill aims). It leads to setting a scheme.
            if (!correcting && model.flag("workout.hint") && !paired && schemes[block.exercise] == null && (loadType == LoadType.NORMAL || loadType == LoadType.BODYWEIGHT)) {
                val hint = remember(sessions, records, loadType) {
                    val best = carriedSets(sessions.lastOrNull(), false, Side.LEFT)
                        .filter { it.type != SetType.WARMUP && it.type != SetType.DROP && it.weight != null && (it.reps ?: 0) >= 1 }
                        .maxByOrNull { it.weight!! * (1 + it.reps!! / 30.0) } ?: return@remember null
                    val from = Target(best.weight!!, best.reps!!)
                    from to if (loadType == LoadType.NORMAL) nextTarget(from, records.estimated1Rm?.value, weightStep(sessions), rule) else Target(from.weight, from.reps + 1)
                }
                if (hint != null) {
                    fun text(t: Target, suggested: Boolean = false) = "${if (loadType == LoadType.BODYWEIGHT) "+" else ""}${if (suggested && loadType == LoadType.NORMAL) model.suggestedEntry(block.exercise, t.weight, unit) else entryWeight(t.weight, unit)} $unit × ${t.reps}"
                    Text(
                        "Last time ${text(hint.first)}. Try ${text(hint.second, true)}",
                        Modifier.clickable { progressing = true }.padding(horizontal = Space.l, vertical = Space.xxs),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // The variations done before, a tap away: the sets not ticked yet carry on as the one tapped.
            val current = block.items.filterIsInstance<DraftSet>().let { sets -> (sets.firstOrNull { !it.done } ?: sets.lastOrNull())?.exercise } ?: block.exercise
            // With only one variation done there is nothing to switch between, so no row: "Switch variation" in the exercise's menu is the way to another or a new one.
            if (quick.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                for (v in quick) CleanChip(selected = v == current, onClick = { if (v != current) onSwitch(v) }, label = { Text(shortVariation(v, overall)) })
                // The way to another variation, or to a new one, without going through the menu.
                CleanChip(selected = false, onClick = { switching = true }, label = { Text("+") })
            }
            if (sticky.isNotEmpty()) {
                // A name from the list, or a colour of the user's own; the text turns dark on a light band.
                val band = stickyBand(stickyColor, LocalLook.current.dark)
                Text(
                    sticky, fontWeight = FontWeight.Bold, color = band.readableOn(), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs).fillMaxWidth().clip(cardShape()).background(band).clickable { editingSticky = true }.padding(horizontal = Space.l, vertical = Space.s),
                )
            }
            val cardio = loadType == LoadType.CARDIO
            val timed = loadType == LoadType.TIMED
            if ((loadType == LoadType.BODYWEIGHT || loadType == LoadType.ASSISTED) && bodyweight == null) {
                Column(Modifier.padding(horizontal = Space.l)) {
                    Text(
                        "No weigh-in in the last $BODYWEIGHT_WINDOW_DAYS days. Without one these sets get no volume, estimated 1RM or PRs beyond the weight itself.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary,
                    )
                    QuietButton("Log weight now", { model.logWeight() })
                }
            }
            // Audit AI-7 (B11): the two-line set row names its own units, so the header over the boxes is left out of it (a left and right pair keeps its header).
            if (paired || !stackedSetRow()) Row(Modifier.padding(start = Space.s, end = Space.m, top = Space.s, bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                // Audit AI-8: the 44 dp caption is reached by a 48 dp area that overlaps its neighbours' air and moves nothing.
                Box(Modifier.width(44.dp).reach().clickable(role = androidx.compose.ui.semantics.Role.Button) { explaining = true }, contentAlignment = Alignment.Center) { Caption("Set", Modifier, TextAlign.Center) }
                if (paired) {
                    // Two halves with the boxes' units under their names; the previous values sit under each half's boxes.
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(SIDES_GAP)) {
                        for (side in listOf("Left", "Right")) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Caption(side)
                            Text(
                                if (cardio) "km × min" else if (timed) "$unit × sec" else "$unit × reps", maxLines = 1,
                                modifier = if (cardio) Modifier else Modifier.unitHold(model, block.exercise, unit),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Caption("Previous", Modifier.weight(1f), TextAlign.Center)
                    // Round 55: holding the unit switches this exercise between kg and lb (the user's ask; AppModel.flipUnit).
                    Caption(if (cardio) "km" else unit, Modifier.width(84.dp).then(if (cardio) Modifier else Modifier.unitHold(model, block.exercise, unit)), TextAlign.Center)
                    Caption(if (cardio) "min" else if (timed) "sec" else "reps", Modifier.width(84.dp), TextAlign.Center)
                    Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) { Icon(CleanIcons.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            // How many sets of each variation have come so far, to line each up with its own last session.
            val seen = HashMap<String, Int>()
            // And of working sets, to line each up with its own target.
            val worked = HashMap<String, Int>()
            // Each set's view as it was drawn, so a tick can read the hints of an earlier set (the half it completes).
            val views = HashMap<Int, SetView>()
            var shownName = block.exercise
            var position = 0
            var lastSet: DraftSet? = null
            // Left and right: each left set with its right, and the rights, which are drawn with the left before them.
            val rightOf = if (paired) sidePairs(block.items.map { it is DraftSet }).mapNotNull { (l, r) -> r?.let { l to it } }.toMap() else emptyMap()
            val rights = rightOf.values.toSet()
            val leftOf = rightOf.entries.associate { (l, r) -> r to l }
            val seasoned = remember(workouts) { clean.core.isSeasonedOn(workouts.size, workouts.firstOrNull()?.date, LocalDate.now()) }
            val earned = liveRecords(block, contexts, bodyweight, rule, seasoned)
            // Settings, In a workout, "Show PRs during a workout" (kv `workout.prs`, on unless "off"; Round 47, the user's word): off, a set shows
            // no badge, gold wash or edge and nothing chimes; Finish and the workout's page still show every record.
            val showPrs = model.flag("workout.prs")
            val live = if (showPrs) earned else emptyMap()
            // Program PRs (2026-12-10): the ticked sets of a card of a workout that follows its template of the program, judged against that slot's bests; quiet, no chime.
            // Off with the switch (programDraft is null), on the Correct page, and with "Show PRs during a workout" off, like the overall badges.
            val programPrs by model.programPrs.collectAsState()
            val liveDraft = owner.draft
            val programLive = remember(liveDraft, programPrs, earned, showPrs, correcting) {
                val pd = if (!showPrs || correcting) null else model.programDraft(liveDraft)
                val slot = pd?.slots?.getOrNull(liveDraft?.blocks?.indexOfFirst { it.id == block.id } ?: -1)
                if (pd == null || slot == null) emptyMap()
                else liveRecords(block, contexts, bodyweight, rule, judge = { name, c, sets, sides ->
                    if (name != block.exercise || c.loadType == LoadType.CARDIO) sets.map { emptySet() }
                    else clean.core.liveProgramKinds(programPrs, pd.template, slot, sets, sides, c.loadType, bodyweight, rule)
                })
            }
            // A set ticked now that earns a new estimated 1RM gets a chime and a heavy buzz, once (once per round when either half does);
            // those that had already earned one when the card appeared are not celebrated again (read from what was earned, so switching the
            // setting on mid-workout does not celebrate old ones).
            val celebrated = remember { earned.filterValues { PrKind.ONE_RM in it }.keys.map { leftOf[it] ?: it }.toMutableSet() }
            val motion = LocalMotion.current
            LaunchedEffect(earned) {
                val fresh = earned.filterValues { PrKind.ONE_RM in it }.keys.map { leftOf[it] ?: it }.toSet().filter { celebrated.add(it) }
                if (fresh.isNotEmpty() && motion && showPrs) {
                    model.buzz(Haptic.Heavy)
                    model.platform.chime()
                }
            }
            var setNumber = 0
            // How many warm-ups and drop sets have come so far, for what a screen reader calls each ("Warm-up 2", [spokenSetName]).
            val ofKind = HashMap<SetType, Int>()
            // Focus mode: the first set not ticked (a half of a pair, or a set), for the page above the card.
            var focusInfo: FocusInfo? = null
            val rowsTotal = block.items.count { it is DraftSet } - rights.size
            fun focusOf(v: SetView, side: String?, set: DraftSet, last: String?, onEdit: (Boolean) -> Unit, onDone: () -> Unit) = FocusInfo(
                setNumber, rowsTotal, side, set.weight.ifEmpty { v.hintWeight }, set.reps.ifEmpty { v.hintReps }, set.weight.isNotEmpty(), set.reps.isNotEmpty(),
                if (v.c.loadType == LoadType.CARDIO) "km" else v.c.unit, when (v.c.loadType) { LoadType.CARDIO -> "min"; LoadType.TIMED -> "s"; else -> "" },
                last, v.spoken + (side?.let { " " + it.lowercase() } ?: ""), onEdit, onDone,
                when (v.c.loadType) { LoadType.BODYWEIGHT -> "+"; LoadType.ASSISTED -> "−"; else -> "" },
            )
            /**
             * What the set at [index] is read against and shows, counting it in the numbering unless it is the [partner]
             * a pair's left set was counted with, whose target it shares.
             */
            fun viewOf(index: Int, item: DraftSet, partner: SetView? = null, other: DraftSet? = null): SetView {
                if (partner == null) {
                    setNumber++
                    // A round is numbered unless every half it has is a warm-up; a round whose halves differ shows its number, each half its own letter.
                    if (roundCounts(item.type, other?.type)) position++
                    val kind = roundKind(item.type, other?.type) ?: SetType.NORMAL
                    ofKind[kind] = (ofKind[kind] ?: 0) + 1
                }
                // Each set is read against its own variation: its unit, how it is logged, its last session and its PRs.
                val name = item.exercise ?: block.exercise
                val c = contexts[name] ?: contexts.getValue(block.exercise)
                // Left and right: round k reads against last time's own side of round k (a session of ordinary sets gives both halves its set k);
                // an ordinary card reads a left and right session as one set per round, the heavier side's (carriedSets).
                // Stage B: with a slot's last time to read (a workout of the program, its card still in order) Previous is that session; where the slot has none yet it is the
                // overall last time, marked quietly ([SetView.fellBack]).
                val slotSession = slotPrevious?.date?.let { d -> c.sessions.lastOrNull { it.date == d } }
                val lastSession = slotSession ?: c.sessions.lastOrNull()
                val fellBack = slotPrevious != null && slotSession == null && lastSession != null
                val series = carriedSets(lastSession, paired, if (partner == null) Side.LEFT else Side.RIGHT)
                val before = series.getOrNull(if (partner == null) (seen[name] ?: 0) else (seen[name] ?: 1) - 1)
                if (partner == null) seen[name] = (seen[name] ?: 0) + 1
                val shown = name != shownName
                shownName = name
                // What an empty box will take when the set is ticked: last time's value, else the set above.
                // For cardio the boxes are kilometres and minutes; for a timed hold, weight and seconds.
                val cardio = c.loadType == LoadType.CARDIO
                val timed = c.loadType == LoadType.TIMED
                val lastWeight = if (cardio) before?.distance?.let { shortNumber(it / 1000) } else before?.weight?.let { entryWeight(it, c.unit) }
                val lastReps = if (cardio) before?.seconds?.let { shortNumber(it / 60) } else if (timed) before?.seconds?.let { shortNumber(it) } else before?.reps?.toString()
                // With a progression scheme, a working set's boxes show what to aim for, set by set, in place of last time.
                // Left and right: each half aims for its own side's target of last time.
                val aim = if (item.type != SetType.NORMAL && item.type != SetType.FAILURE) null
                else if (partner != null) c.rightTargets.getOrNull((worked[name] ?: 1) - 1)
                else c.targets.getOrNull((worked[name] ?: 0)).also { worked[name] = (worked[name] ?: 0) + 1 }
                // Without a scheme, a workout started from a template shows the template's value for this set in place of last time's. Left and right: one value per pair, on both halves.
                val planned = if (c.loadType != LoadType.CARDIO && schemes[name] == null) block.targets.getOrNull(block.items.take(index).count { it is DraftSet } / if (paired) 2 else 1) else null
                val hintWeight = aim?.let { entryWeight(it.weight, c.unit) } ?: planned?.weightKg?.let { entryWeight(it, c.unit) } ?: lastWeight ?: lastSet?.weight.orEmpty()
                val hintReps = aim?.reps?.toString() ?: planned?.reps?.toString() ?: lastReps ?: lastSet?.reps.orEmpty()
                // The box of this set the number pad is on, if any; the pad is told its step and what the empty box stands for.
                val target = pad.target?.takeIf { it.card == id && it.item == index }
                // The same box of the set above, for the pad's "Same" key.
                // In a left and right card, a side with no value in that box (or no such side) hands over to the other side of the round above.
                val aboveSets = target?.let { setsAbove(block.items.map { x -> x is DraftSet }, index, paired) }.orEmpty().mapNotNull { block.items[it] as? DraftSet }
                val meta = target?.let {
                    if (it.reps) PadMeta(1.0, hintReps, cardio || timed, aboveSets.map { s -> s.reps }.firstOrNull { v -> v.isNotEmpty() }.orEmpty())
                    else PadMeta(if (cardio) 0.5 else c.step, hintWeight, true, aboveSets.map { s -> s.weight }.firstOrNull { v -> v.isNotEmpty() }.orEmpty(), model.gymWeights(c.unit), clean.core.gearOf(name, settings[name]?.barbell ?: -1).takeIf { !cardio })
                }
                lastSet = item
                return SetView(
                    index, item, name, c, (roundKind(item.type, other?.type) ?: SetType.NORMAL).let { if (it == SetType.NORMAL) position.toString() else it.letter },
                    // Spoken as shown (Round 47, the user's pick): working set 1 after two warm-ups is "Set 1", not "Set 3".
                    (roundKind(item.type, other?.type) ?: SetType.NORMAL).let { spokenSetName(it, position, ofKind[it] ?: 1) },
                    before, aim, lastWeight, lastReps, hintWeight, hintReps, if (target == null) 0 else if (target.reps) 2 else 1, meta, shown, fellBack,
                ).also { views[index] = it }
            }
            block.items.forEachIndexed { index, item ->
                when (item) {
                    is DraftNote -> {
                        position = 0
                        ofKind.clear()
                        TextField(
                            value = item.text,
                            onValueChange = { replace(index, DraftNote(it)) },
                            placeholder = { Text("Write a note") },
                            shape = SmallShape,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.m, vertical = Space.xs),
                            trailingIcon = { IconButton(onClick = { replace(index, null) }) { Icon(CleanIcons.Close, "Remove note") } },
                        )
                    }
                    is DraftSet -> {
                        // The right half of a pair is drawn with the left before it.
                        if (index in rights) return@forEachIndexed
                        val v = viewOf(index, item, other = rightOf[index]?.let { block.items[it] as DraftSet })
                        val name = v.name
                        val c = v.c
                        val unit = c.unit
                        val loadType = c.loadType
                        val records = c.records
                        val cardio = loadType == LoadType.CARDIO
                        val timed = loadType == LoadType.TIMED
                        val before = v.before
                        val aim = v.aim
                        val lastWeight = v.lastWeight
                        val lastReps = v.lastReps
                        val hintWeight = v.hintWeight
                        val hintReps = v.hintReps
                        if (v.newVariation) {
                            Text(shortVariation(name, overall), Modifier.padding(start = Space.xl, top = Space.s), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        v.padMeta?.let { meta -> SideEffect { if (pad.meta != meta) pad.meta = meta } }
                        val tag = before?.type?.takeIf { it != SetType.NORMAL && it != item.type }
                        val tagColor = tag?.let { typeColor(it) } ?: Color.Unspecified
                        val rightAt = rightOf[index]
                        if (paired) {
                            val right = rightAt?.let { viewOf(it, block.items[it] as DraftSet, partner = v) }
                            right?.padMeta?.let { meta -> SideEffect { if (pad.meta != meta) pad.meta = meta } }
                            fun onBoth(change: (DraftSet) -> DraftSet) {
                                onChange(block.copy(items = block.items.mapIndexed { i, other -> if (i == index || i == rightAt) change(other as DraftSet) else other }))
                            }
                            // One half: its boxes and tick, and last time's matching set as a quiet line under them.
                            fun half(side: String, w: SetView, mixed: Boolean) = Half(
                                set = w.item, side = side, spoken = "${w.spoken} ${side.lowercase()}", mixed = mixed,
                                previous = w.before?.let { setValues(it, unit, model.effortRir) }, hintWeight = w.hintWeight, hintReps = w.hintReps,
                                highlight = w.index == nextItem, focus = w.focus, bounds = rowAt(w.index),
                                onFocus = { reps -> focusManager.clearFocus(); pad.focus(id, w.index, reps) },
                                onPrevious = if (w.before == null || w.item.done) null else ({ copyLast(w.index, w.item, w.lastWeight.orEmpty(), w.lastReps.orEmpty()) }),
                                onTick = {
                                    val s = w.item
                                    if (s.done) replace(w.index, s.copy(done = false, rest = 0, ticked = 0))
                                    else {
                                        val taken = acceptHints(s.weight, s.reps, w.hintWeight, w.hintReps, loadType)
                                        if (taken == null) model.message = tickProblem(s.weight, s.reps, w.hintWeight, w.hintReps, loadType)
                                        else {
                                            val now = currentMillis()
                                            val items = block.items.toMutableList()
                                            items[w.index] = s.copy(weight = taken.weight, reps = taken.reps, done = true, ticked = now)
                                            // Moving on: a round before this one with only one half ticked gets the other half ticked, as ticking it would.
                                            val rounds = sidePairs(block.items.map { it is DraftSet })
                                            val halves = rounds.getOrNull(rounds.indexOfFirst { it.first == w.index || it.second == w.index } - 1)?.let { listOfNotNull(it.first, it.second) }.orEmpty()
                                            val missing = halves.singleOrNull { !(block.items[it] as DraftSet).done }
                                            val gap = missing?.let { views[it] }
                                            val old = missing?.let { block.items[it] as DraftSet }
                                            val missed = if (old != null && gap != null) acceptHints(old.weight, old.reps, gap.hintWeight, gap.hintReps, gap.c.loadType) else null
                                            var auto: DraftSet? = null
                                            if (missing != null && halves.size == 2 && gap != null && old != null && missed != null) {
                                                val doneOne = block.items[halves.first { it != missing }] as DraftSet
                                                auto = old.copy(weight = missed.weight, reps = missed.reps, done = true, ticked = maxOf(now, doneOne.ticked + 1))
                                                items[missing] = auto
                                            }
                                            onChange(block.copy(items = items))
                                            if (auto != null && old != null) onUndo("Other side ticked too") {
                                                val d = owner.draft ?: return@onUndo
                                                val at = d.blocks.indexOfFirst { it.items.getOrNull(missing!!) == auto }
                                                if (at >= 0) owner.put(d.copy(blocks = d.blocks.mapIndexed { i, b -> if (i == at) b.copy(items = b.items.toMutableList().also { it[missing!!] = old }) else b }))
                                            }
                                        }
                                    }
                                },
                            )
                            val mixed = right != null && right.item.type != item.type
                            val leftHalf = half("Left", v, mixed)
                            val rightHalf = right?.let { half("Right", it, mixed) }
                            // The pad's log key ticks the half it is on (E-4).
                            SideEffect {
                                pad.ticks[id to index] = leftHalf.onTick; if (rightAt != null && rightHalf != null) pad.ticks[id to rightAt] = rightHalf.onTick
                                pad.hint(id, index, if (item.done) null else loggedAs(item, v.hintWeight, v.hintReps))
                                if (rightAt != null && right != null) pad.hint(id, rightAt, if (right.item.done) null else loggedAs(right.item, right.hintWeight, right.hintReps))
                            }
                            DisposableEffect(pad, id, index, rightAt) { onDispose { pad.ticks.remove(id to index); if (rightAt != null) pad.ticks.remove(id to rightAt) } }
                            val nextHalf = if (!leftHalf.set.done) leftHalf else rightHalf?.takeIf { !it.set.done }
                            if (slot != null && focusInfo == null && nextHalf != null) focusInfo = focusOf(if (nextHalf === leftHalf) v else right!!, nextHalf.side, nextHalf.set, nextHalf.previous, nextHalf.onFocus, nextHalf.onTick)
                            PairRow(
                                label = v.label, spoken = v.spoken, type = if (mixed) null else item.type, rpe = item.rpe, rir = model.effortRir, unit = unit, loadType = loadType,
                                left = leftHalf, right = rightHalf,
                                // One badge row for the round: each kind once, with the side or sides that earned it.
                                records = sidesOf(live[index].orEmpty(), rightAt?.let { live[it] }.orEmpty()),
                                program = programLive[index].orEmpty() + rightAt?.let { programLive[it] }.orEmpty(),
                                onRecord = {
                                    model.message = listOfNotNull(
                                        records.weight?.let { "Best weight before: ${showWeight(it.value, unit)} $unit × ${it.reps}" },
                                        records.estimated1Rm?.let { "best 1RM before: ${showWeight(roundHalfUp(it.value * 10) / 10.0, unit)} $unit" },
                                    ).joinToString(", ")
                                },
                                variations = quick.filter { it != name }.map { it to shortVariation(it, overall) },
                                onVariation = { variation -> onBoth { it.copy(exercise = variation.takeIf { it != block.exercise }) } },
                                onPlates = if (model.usesBarbell(name) && !cardio && !timed) ({ platesFor = item.weight.ifEmpty { hintWeight } to unit }) else null,
                                onType = { type -> onBoth { it.copy(type = type) } },
                                onHalfType = { second, type -> replace(if (second) rightAt!! else index, (block.items[if (second) rightAt!! else index] as DraftSet).copy(type = type)) },
                                // Both sets go: the swipe and the menu's twin of it.
                                onRemove = { onChange(block.copy(items = block.items.filterIndexed { i, _ -> i != index && i != rightAt })) },
                                arrival = arrivals.token(index), items = block.items,
                            )
                            return@forEachIndexed
                        }
                        val tickIt: () -> Unit = {
                            if (item.done) replace(index, item.copy(done = false, rest = 0))
                            else {
                                // Each empty box takes the grey hint it shows, then the set is ticked as if typed.
                                val taken = acceptHints(item.weight, item.reps, hintWeight, hintReps, loadType)
                                if (taken == null) model.message = tickProblem(item.weight, item.reps, hintWeight, hintReps, loadType)
                                else replace(index, item.copy(weight = taken.weight, reps = taken.reps, done = true))
                            }
                        }
                        SideEffect { pad.ticks[id to index] = tickIt }
                        DisposableEffect(pad, id, index) { onDispose { pad.ticks.remove(id to index) } }
                        val shownHint = if (item.done) null else loggedAs(item, hintWeight, hintReps)
                        SideEffect { pad.hint(id, index, shownHint) }
                        DisposableEffect(pad, id, index) { onDispose { pad.hint(id, index, null) } }
                        val editIt = { reps: Boolean -> focusManager.clearFocus(); pad.focus(id, index, reps) }
                        if (slot != null && focusInfo == null && !item.done) focusInfo = focusOf(v, null, item, before?.let { setValues(it, unit, model.effortRir) }, editIt, tickIt)
                        SetRow(
                            set = item,
                            label = v.label,
                            spoken = v.spoken,
                            unit = unit,
                            loadType = loadType,
                            rir = model.effortRir,
                            // Last time's set at this position, with its type in brackets when it is not this set's own.
                            previous = buildAnnotatedString {
                                if (before == null) append(NONE) else {
                                    append(setValues(before, unit, model.effortRir))
                                    if (tag != null) withStyle(SpanStyle(color = tagColor)) { append(" [${tag.letter}]") }
                                }
                                if (aim != null) withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = lightAlpha(0.7f, 0.9f)))) { append("  → $hintWeight × $hintReps") }
                            },
                            unitHold = if (cardio) Modifier else Modifier.unitHold(model, block.exercise, unit),
                            aimed = aim != null,
                            fellBack = v.fellBack && before != null,
                            hintWeight = hintWeight,
                            hintReps = hintReps,
                            record = live[index].orEmpty(),
                            program = programLive[index].orEmpty(),
                            beatsLast = item.type != SetType.WARMUP && (loadType == LoadType.NORMAL || loadType == LoadType.BODYWEIGHT) &&
                                beatsLastReps(parseNumber(item.weight)?.let { toKg(it, unit) }, item.reps.toIntOrNull(), before),
                            beatsBest = !item.done && (loadType == LoadType.NORMAL || loadType == LoadType.BODYWEIGHT) &&
                                records.weight?.value?.let { best -> parseNumber(item.weight)?.let { toKg(it, unit) > best + 1e-9 } } == true,
                            bounds = rowAt(index), current = index == nextItem,
                            arrival = arrivals.token(index), items = block.items,
                            focus = v.focus,
                            onFocus = editIt,
                            variations = quick.filter { it != name }.map { it to shortVariation(it, overall) },
                            onVariation = { v -> replace(index, item.copy(exercise = v.takeIf { it != block.exercise })) },
                            onPlates = if (model.usesBarbell(name) && !cardio && !timed) ({ platesFor = item.weight.ifEmpty { hintWeight } to unit }) else null,
                            onLike = { onChange(block.copy(items = block.items.toMutableList().also { it.add(index + 1, DraftSet(item.type, item.weight, item.reps, exercise = item.exercise, rpe = item.rpe)) })) },
                            // Tapping last time's set copies it into the boxes.
                            // The next set of a timed exercise can be timed with a stopwatch, which fills its seconds.
                            onTimer = if (timed && index == nextItem) ({ timing = index to parseNumber(hintReps)?.toInt()?.takeIf { it > 0 } }) else null,
                            timerRunning = model.stopwatchStart != null,
                            onPrevious = if (before == null || item.done) null else ({ copyLast(index, item, lastWeight.orEmpty(), lastReps.orEmpty()) }),
                            onRecord = {
                                model.message = listOfNotNull(
                                    records.weight?.let { "Best weight before: ${showWeight(it.value, unit)} $unit × ${it.reps}" },
                                    records.estimated1Rm?.let { "best 1RM before: ${showWeight(roundHalfUp(it.value * 10) / 10.0, unit)} $unit" },
                                ).joinToString(", ")
                            },
                            onChange = { replace(index, it) },
                            onTick = tickIt,
                        )
                    }
                }
            }
            if (slot != null) SideEffect { slot.info = focusInfo }
            // A new set carries on as the variation of the one before it. Left and right: a pair is added, or the missing half.
            QuietButton(
                "Add set", {
                    val last = block.items.filterIsInstance<DraftSet>().lastOrNull()
                    val count = if (paired) setsToAddPair(block.items.count { it is DraftSet }) else 1
                    onChange(block.copy(items = block.items + List(count) { DraftSet(type = if (count == 1 && paired) last?.type ?: SetType.NORMAL else SetType.NORMAL, exercise = last?.exercise) }))
                },
                Modifier.fillMaxWidth().padding(horizontal = Space.m, vertical = Space.s),
            )
        }
        }
        }
        }
        }
    }

    if (removing) Confirm("Remove exercise?", "${block.exercise} and its ticked sets come out of this workout. The Undo bar can bring them back for a few seconds.", "Remove", { onChange(null) }, danger = true) { removing = false }
    if (adding) ExercisePicker(model, workouts, title = "Add exercise", onPick = { model.addExercise(it, owner, after = block.id); adding = false }, onDismiss = { adding = false })
    if (replacing) ExercisePicker(model, workouts, replacing = block.exercise, onPick = {
        // A card logged left and right stays so; an exercise switched on starts paired.
        val replaced = block.copy(exercise = it, targets = emptyList(), paired = block.paired || model.sidesOf(it))
        onChange(if (replaced.paired) replaced.withPairsCompleted() else replaced)
        replacing = false
    }, onDismiss = { replacing = false })
    if (switching) {
        var label by remember { mutableStateOf("") }
        var choosing by remember { mutableStateOf(false) }
        var showAll by remember { mutableStateOf(false) }
        val created = "$overall (${label.trim()})"
        CleanDialog(
            onDismissRequest = { switching = false },
            title = { Text("Switch variation") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "The sets not ticked yet carry on under the variation you pick, which keeps its own previous values and PRs.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // The ones already done, then the few built in for this exercise; the rest of a big group waits behind a line. Round 55 (the
                    // user's ask): within each, the ones most like this one come first (on Shoulder Press (Cable), the other cable ones before band or
                    // machine), then the ones done most lately, then A to Z.
                    val order = remember(block.exercise, workouts) { variationOrder(block.exercise) { v -> model.sessionsIn(workouts, v).lastOrNull()?.date } }
                    val done = variations.filter { it != block.exercise && model.hasHistory(it) }.sortedWith(order)
                    val own = remember(settings, block.exercise) { model.suggestedVariations(block.exercise) }.filter { it !in done }.sortedWith(order)
                    val rest = variations.filter { it != block.exercise && it !in done && it !in own }.sortedWith(order)
                    for (v in done) TextButton(onClick = { onSwitch(v); switching = false }) { Text(v) }
                    for (v in if (showAll) own + rest else own) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onSwitch(v); switching = false }, modifier = Modifier.weight(1f)) {
                                Text(v, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // A built-in variation that is of no use can be taken off the list.
                            IconButton(onClick = { model.leaveGroup(v) }) { Icon(CleanIcons.Close, "Remove this variation", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline) }
                        }
                    }
                    if (rest.isNotEmpty()) TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show fewer" else "${rest.size} more of $overall") }
                    CleanTextField(label, { label = it }, label = { Text("New variation") }, placeholder = { Text("Wide Grip") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = Space.s))
                    if (label.isNotBlank()) Text(created, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { choosing = true }) { Text("Choose an existing exercise") }
                }
            },
            confirmButton = {
                TextButton(enabled = label.isNotBlank(), onClick = { model.addVariation(block.exercise, created); onSwitch(created); switching = false }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { switching = false }) { Text("Cancel") } },
        )
        if (choosing) ExercisePicker(model, workouts, onPick = { model.addVariation(block.exercise, it); onSwitch(it); choosing = false; switching = false }, onDismiss = { choosing = false }, title = "Add a variation")
    }
    if (warming) {
        // The working weight is the next working set's, else the heaviest of last time; it can be typed over.
        val guess = remember {
            block.items.filterIsInstance<DraftSet>().firstOrNull { !it.done && it.type != SetType.WARMUP }?.weight?.ifEmpty { null }
                ?: sessions.lastOrNull()?.sets?.filter { it.type != SetType.WARMUP }?.mapNotNull { it.weight }?.maxOrNull()?.let { entryWeight(it, unit) }.orEmpty()
        }
        var text by remember { mutableStateOf(guess) }
        // The lifter's own ladder (settings), when saved, leads; it is offered as "Mine" beside the three built in.
        val schemes = remember { clean.core.warmupChoices(model.options.value["warmup.ladder"]) }
        var scheme by model.remembered("warmupScheme", if (clean.core.CUSTOM_LADDER in schemes) clean.core.CUSTOM_LADDER else "3 sets")
        val step = if (unit == "lb") 5.0 else weightStep(sessions)
        val gymW = model.gymWeights(unit)
        val gearW = clean.core.gearOf(block.exercise, settings[block.exercise]?.barbell ?: -1)
        val snap = gearW?.takeIf { !gymW.isNone && gymW.step(1.0, true, it) != null }
        val ladder = parseNumber(text)?.let { warmupSets(it, step, schemes[scheme] ?: schemes.getValue("3 sets"), snap?.let { g -> { w: Double -> gymW.round(w, g) } }) }.orEmpty()
        val barbell = model.usesBarbell(block.exercise)
        val replaces = block.items.any { it is DraftSet && it.type == SetType.WARMUP && !it.done }
        CleanDialog(
            onDismissRequest = { warming = false },
            title = { Text("Warm-up sets") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    CleanTextField(text, { text = it }, label = { Text("Working weight ($unit)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Choice(schemes.keys.toList(), scheme, { it }) { scheme = it }
                    if (ladder.isEmpty()) Text("Enter a working weight heavy enough to have something under it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for (set in ladder) Column {
                        Text("${shortNumber(set.weight)} $unit × ${set.reps}")
                        if (barbell) Text(plateText(set.weight, unit, model.plateKit(unit)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (snap != null) "Weights are rounded to the ones your gym has." else "Weights are rounded to this exercise's step of ${shortNumber(step)} $unit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(enabled = ladder.isNotEmpty(), onClick = {
                    // They take the place of the warm-ups not ticked yet (a ticked one is work done, and stays); the old ones can be put back for a few seconds.
                    val before = owner.draft
                    // Left and right: a pair with one side ticked stays whole.
                    val holding = if (paired) sidePairs(block.items.map { it is DraftSet }).filter { (l, r) -> listOfNotNull(l, r).any { (block.items[it] as DraftSet).done } }.flatMap { listOfNotNull(it.first, it.second) }.toSet() else emptySet()
                    // Left and right: a pair is a warm-up only when both its halves are, so a pair with one working half stays whole.
                    fun warmOf(list: List<DraftItem>): List<Boolean> {
                        val pairs = if (paired) sidePairs(list.map { it is DraftSet }) else emptyList()
                        return list.mapIndexed { i, it ->
                            if (it !is DraftSet) false
                            else if (!paired) it.type == SetType.WARMUP
                            else pairs.first { p -> p.first == i || p.second == i }.let { p -> listOfNotNull(p.first, p.second).all { j -> (list[j] as DraftSet).type == SetType.WARMUP } }
                        }
                    }
                    val warm = warmOf(block.items)
                    val stays = block.items.mapIndexed { i, it -> it !is DraftSet || !warm[i] || it.done || i in holding }
                    val items = block.items.filterIndexed { i, _ -> stays[i] }
                    // Above the first set that is not a warm-up, under any note that opens the card and any warm-up already done.
                    val warmLeft = warmOf(items)
                    val at = items.indices.firstOrNull { items[it] is DraftSet && !warmLeft[it] } ?: items.size
                    // Left and right: each warm-up is a pair.
                    onChange(block.copy(items = items.take(at) + ladder.flatMap { w -> List(if (paired) 2 else 1) { DraftSet(SetType.WARMUP, shortNumber(w.weight), w.reps.toString()) } } + items.drop(at)))
                    if (before != null && items.size < block.items.size) onUndo("Warm-up sets replaced") { owner.put(before) }
                    warming = false
                }) { Text(if (replaces) "Replace" else "Add") }
            },
            dismissButton = { TextButton(onClick = { warming = false }) { Text("Cancel") } },
        )
    }
    if (progressing) ProgressionDialog(model, block.exercise, unit, sessions) { progressing = false }
    if (resting) {
        CleanDialog(
            onDismissRequest = { resting = false },
            title = { Text("Rest after a set") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("For ${block.exercise}. “Default” follows the length set in Settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val own = settings[block.exercise]?.rest ?: -1
                    RestChoice(
                        "Rest after a set", own, listOf(-1, 0, 30, 60, 90, 120, 180, 300),
                        { seconds -> model.putSetting(block.exercise) { it.copy(rest = seconds) } },
                        value = if (own < 0) "Default, ${restLabel(model.restDefault.value)}" else restLabel(own), unset = "Default",
                    )
                }
            },
            confirmButton = { TextButton(onClick = { resting = false }) { Text("Done") } },
        )
    }
    timing?.let { (at, last) ->
        // The clock lives in the model, so it keeps running when the sheet is put away and opened again.
        var down by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { model.startStopwatch() }
        Sheet({ timing = null }, "Timer") {
            // Read in here, so only the sheet is redrawn each second.
            val begun = model.stopwatchStart ?: currentMillis()
            val elapsed = ((nowMillis() - begun) / 1000).coerceAtLeast(0)
            Text(
                if (down && last != null) (if (elapsed < last) clock(last - elapsed) else "+" + clock(elapsed - last)) else clock(elapsed),
                Modifier.fillMaxWidth().padding(vertical = Space.l), textAlign = TextAlign.Center, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold,
            )
            if (last != null) Column(Modifier.padding(horizontal = Space.l)) {
                Choice(listOf(false, true), down, { if (it) "Count down from last time" else "Count up" }) { down = it; model.startStopwatch(if (it) last else null) }
            }
            MainButton("Stop and fill", {
                val seconds = model.stopStopwatch()
                (block.items.getOrNull(at) as? DraftSet)?.let { replace(at, it.copy(reps = seconds.toString())) }
                timing = null
            }, Modifier.fillMaxWidth().padding(Space.l))
        }
    }
    var editingPlates by remember { mutableStateOf<String?>(null) }
    platesFor?.let { (text, plateUnit) ->
        val total = parseNumber(text)
        val stored by model.options.collectAsState()
        val kit = remember(stored, plateUnit) { model.plateKit(plateUnit) }
        CleanDialog(
            onDismissRequest = { platesFor = null },
            title = { Text(if (total == null) "Plates" else "${shortNumber(total)} $plateUnit") },
            text = { Text(if (total == null) "Enter a weight first." else plateText(total, plateUnit, kit)) },
            confirmButton = { TextButton(onClick = { platesFor = null }) { Text("Close") } },
            dismissButton = { TextButton(onClick = { editingPlates = plateUnit }) { Text("Bar and plates") } },
        )
    }
    editingPlates?.let { PlateKitDialog(model, it) { editingPlates = null } }
    if (explaining) {
        CleanDialog(
            onDismissRequest = { explaining = false },
            title = { Text("Set types") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("Tap a set's number to change its type. Swipe a set to the left to remove it.")
                    for (type in SetType.entries) {
                        Text(
                            when (type) {
                                SetType.NORMAL -> "1, 2, 3  A normal working set."
                                SetType.WARMUP -> "W  Warm-up: left out of set counts, volume and PRs."
                                SetType.FAILURE -> "F  Taken to failure: counts like a normal set."
                                SetType.DROP -> "D  Drop set: counts in sets, volume and PRs."
                            },
                            color = typeColor(type),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { explaining = false }) { Text("Close") } },
        )
    }
    if (editingSticky) {
        var text by remember { mutableStateOf(sticky) }
        CleanDialog(
            onDismissRequest = { editingSticky = false },
            title = { Text("Sticky note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("Stays on ${block.exercise} in every workout until you change it: a seat setting, a cue. Clear it to remove it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CleanTextField(text, { text = it }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { model.putSetting(block.exercise) { it.copy(note = text.trim()) }; editingSticky = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editingSticky = false }) { Text("Cancel") } },
        )
    }
}

/** The rep range and weight step of an exercise's double progression; "Off" takes it away. Used from a workout's card and from the exercise's page. */
@Composable
fun ProgressionDialog(model: AppModel, exercise: String, unit: String, sessions: List<clean.core.Session>, onDismiss: () -> Unit) {
    val current = model.progressions.collectAsState().value[exercise]
    var low by remember { mutableStateOf((current?.minReps ?: 8).toString()) }
    var high by remember { mutableStateOf((current?.maxReps ?: 12).toString()) }
    var stepText by remember { mutableStateOf(current?.let { showWeight(it.step, unit) } ?: if (unit == "lb") "5" else shortNumber(weightStep(sessions))) }
    val scheme = low.trim().toIntOrNull()?.let { min -> high.trim().toIntOrNull()?.let { max -> parseNumber(stepText)?.let { Progression(min, max, toKg(it, unit)) } } }
        ?.takeIf { it.minReps in 1..it.maxReps && it.step > 0 }
    CleanDialog(
        onDismissRequest = onDismiss,
        title = { Text("Progression") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(
                    "For $exercise. Add reps up to the top of the range; when every set gets there at one weight, the next workout goes up by the step and starts at the bottom again. A set to failure or at RPE 9.5 or more repeats.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    CleanTextField(low, { low = it }, label = { Text("From reps") }, singleLine = true, modifier = Modifier.weight(1f))
                    CleanTextField(high, { high = it }, label = { Text("To reps") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                CleanTextField(stepText, { stepText = it }, label = { Text("Step ($unit)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(enabled = scheme != null, onClick = { model.setProgression(exercise, scheme); onDismiss() }) { Text("Save") } },
        dismissButton = {
            Row {
                if (current != null) TextButton(onClick = { model.setProgression(exercise, null); onDismiss() }) { Text("Off") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/**
 * What the ticked sets of a card earn against the history of the variation each was done as, by the
 * same rule as a finished workout (`SidedBests.judge`), so a badge shown now is the badge saved with the
 * workout. By position in [block]. Cardio earns none. In a left and right card each half is judged
 * against its own side's history.
 */
private fun liveRecords(
    block: DraftBlock, contexts: Map<String, SetContext>, bodyweight: Double?, rule: OneRm, seasoned: Boolean = false,
    /** Program PRs (2026-12-10): judges the sets of a variation by something other than its own history (its slot's); given the variation's name. */
    judge: ((String, SetContext, List<PrSet>, List<Side?>) -> List<Set<PrKind>>)? = null,
): Map<Int, Set<PrKind>> {
    val kinds = HashMap<Int, Set<PrKind>>()
    val sides = HashMap<Int, Side>()
    if (block.paired) for ((left, right) in sidePairs(block.items.map { it is DraftSet })) {
        sides[left] = Side.LEFT
        right?.let { sides[it] = Side.RIGHT }
    }
    val ticked = block.items.withIndex().filter { (it.value as? DraftSet)?.done == true }
    for ((name, mine) in ticked.groupBy { (it.value as DraftSet).exercise ?: block.exercise }) {
        val c = contexts[name] ?: contexts.getValue(block.exercise)
        if (c.loadType == LoadType.CARDIO) continue
        // The boxes are read as they are saved: a timed set's second box is seconds, any other's is reps.
        val sets = mine.map { (_, item) ->
            val set = item as DraftSet
            val kg = parseNumber(set.weight)?.let { toKg(it, c.unit) }
            if (c.loadType == LoadType.TIMED) PrSet(set.type, kg, null, parseNumber(set.reps)) else PrSet(set.type, kg, set.reps.trim().toIntOrNull(), null, set.rpe.toDoubleOrNull())
        }
        // Round 55: a seasoned lifter's first session of an exercise (or variation) is grey, as it will be saved (prsOf).
        val firstSession = seasoned && c.sessions.isEmpty()
        val sideList = mine.map { sides[it.index] }
        val judged = judge?.invoke(name, c, sets, sideList) ?: c.bests.judge(sets, sideList, c.loadType, bodyweight, rule, commit = false)
        judged.forEachIndexed { i, set -> kinds[mine[i].index] = if (firstSession && judge == null) set.asFirstSession() else set }
    }
    return kinds
}

/** The text size, with Clean's own size setting, above which a set row is two lines (Rohan's Q22 answer, 2026-12). */
const val SET_ROW_STACK_SCALE = 1.6f

/** Whether the text is big enough that a set row takes two lines: the phone's font scale times Clean's own text size is above [SET_ROW_STACK_SCALE]. */
@Composable
fun stackedSetRow(): Boolean = LocalDensity.current.fontScale * clean.app.ui.theme.LocalTextScale.current > SET_ROW_STACK_SCALE

@Composable
private fun SetRow(
    set: DraftSet,
    label: String,
    /** How a screen reader names the set: "Set 2". */
    spoken: String,
    unit: String,
    loadType: LoadType,
    /** Whether the effort reads as RIR (Settings) rather than RPE. */
    rir: Boolean,
    previous: AnnotatedString,
    /** Program PRs, stage B: [previous] is the overall last time, the card's slot having none yet (a quiet grey dot, and the words for a screen reader). */
    fellBack: Boolean = false,
    /** Whether [previous] ends with a target, which may need a second line. */
    aimed: Boolean,
    hintWeight: String,
    hintReps: String,
    /** What the set has earned, once ticked. */
    record: Set<PrKind>,
    /** Program PRs (2026-12-10): the kinds it has earned against its slot of the template, once ticked; a quiet outlined badge, or the combined one with a record. */
    program: Set<PrKind> = emptySet(),
    /** E3: the weight typed is above the exercise's best, so the number tints in the accent while it is typed. */
    beatsBest: Boolean,
    /** Round 17 (17): the set as it is ticked has more reps than last time's same set at the same weight or more: a ▲ floats up from it when it is ticked. */
    beatsLast: Boolean = false,
    /** Where the card's next-set highlight finds this row. */
    bounds: Modifier,
    /** Round 28: this is the set to do now: its number is the accent. */
    current: Boolean = false,
    /** Non-zero when the set has just come into the card: its gap opens and it slides in. */
    arrival: Int,
    /** The card's items as they are now, to know when a removed row has gone from the card. */
    items: Any,
    /** Which of this row's boxes the number pad is on: 0 for neither, 1 for the weight, 2 for the reps. */
    focus: Int,
    onFocus: (Boolean) -> Unit,
    variations: List<Pair<String, String>>,
    onVariation: (String) -> Unit,
    onPlates: (() -> Unit)?,
    /** B2 WO-N2: puts a copy of this set (its kind, weight and reps, not ticked) right under it, for drop sets and back-off sets; null for a left and right pair. */
    onLike: (() -> Unit)? = null,
    onPrevious: (() -> Unit)?,
    /** A stopwatch for this set, shown beside last time's set; the accent while the clock runs. */
    onTimer: (() -> Unit)?,
    timerRunning: Boolean,
    onRecord: () -> Unit,
    onChange: (DraftSet?) -> Unit,
    onTick: () -> Unit,
    /** The tour's marks on the two boxes together and on the tick (`Modifier.tourTarget`); nothing for a real workout. */
    fieldsMark: Modifier = Modifier,
    tickMark: Modifier = Modifier,
    /** Holding the unit label switches this exercise between kg and lb; only the two-line row shows the label inside the row (the header above is the label otherwise). */
    unitHold: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val colors = LocalCleanColors.current
    val motion = LocalMotion.current
    // A badge earned while this row is on the screen lands with the bounce and a shimmer; those it opened with just are there.
    val landing = rememberLanding(record)
    // A set just ticked: its box bounces and the phone gives a short buzz.
    val pop = remember { Animatable(1f) }
    var was by remember { mutableStateOf(set.done) }
    // Round 17 (17): the ▲ of a set that beat last time's reps, once, as it is ticked: it floats up from the reps box and fades.
    val rise = remember { Animatable(1f) }
    val beatsNow by rememberUpdatedState(beatsLast)
    val haptic = rememberHaptic()
    val feel = LocalFeel.current
    LaunchedEffect(set.done) {
        if (set.done && !was) {
            if (feel.tick != "off") haptic(Haptic.Set)
            if (motion && beatsNow) launch {
                rise.snapTo(0f)
                rise.animateTo(1f, Motion.beatRise())
            }
            if (motion) {
                pop.snapTo(0.75f)
                pop.animateTo(1f, Motion.reward())
            }
        }
        was = set.done
    }
    // The set to do next is lit by the card's one gliding highlight; one that is done has the green of its tick spread over it from the tick.
    val skin = workoutSkin()
    val box = animateColorAsState(if (set.done) skin.tickDone else skin.tickIdle, Motion.quick(), label = "tick")
    val gap = rememberRowGap(arrival, items)
    val removeRow = rememberRemoval(gap, items, current) { onChange(null) }
    val host = LocalRowDialogs.current
    // Where the row and its number are, for the dialog that grows from the number.
    val places = remember { arrayOfNulls<LayoutCoordinates>(2) }
    // What a tap on the number offers; the same in the phone's menu (the Correct page) and in the dialog of the workout.
    val typeItems: @Composable (() -> Unit) -> Unit = { close ->
        for (type in SetType.entries) {
            DropdownMenuItem({ Text(typeName(type), color = typeColor(type)) }, { close(); onChange(set.copy(type = type)) })
        }
        if (variations.isNotEmpty()) {
            // This set alone as another variation.
            HorizontalDivider()
            for ((name, short) in variations) DropdownMenuItem({ Text("As $short") }, { close(); onVariation(name) })
        }
        if (onPlates != null) {
            HorizontalDivider()
            DropdownMenuItem({ Text("Plates for this weight") }, { close(); onPlates() })
        }
        if (onLike != null) {
            HorizontalDivider()
            DropdownMenuItem({ Text("+ set like this") }, { close(); onLike() })
        }
        // The swipe's twin, for whoever cannot swipe.
        HorizontalDivider()
        DropdownMenuItem({ Text("Remove set", color = colors.danger) }, { close(); removeRow(false) })
    }
    Box(Modifier.gapped(gap)) {
    // Swiping the row to the left removes the set.
    SetSwipe(set.done, onTick, { removeRow(true) }) {
    Column {
    // Audit AI-7 (B11, Q22): above 1.6 times the text size the row is two lines, number, last time and tick over the weight and reps boxes; below it, one.
    val stacked = stackedSetRow()
    val typeBox: @Composable () -> Unit = {
        // The set's number or letter; tapping it changes the type or removes the set.
        val typeWords = typeName(set.type).lowercase()
        Box(
            Modifier.width(44.dp).requiredSizeIn(minWidth = 48.dp, minHeight = 48.dp).onGloballyPositioned { places[1] = it }
                .clickable(onClickLabel = "Change type") { if (host != null) host.show(places[1], places[0], "Change type", typeItems) else menu = true }
                .semantics { contentDescription = "$spoken${if (set.type.numbered) ", $typeWords" else ""}${if (set.rpe.isEmpty()) "" else if (rir) ", ${effortText(set.rpe, true)}" else ", RPE ${set.rpe}"}. Change type" },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, color = if (current && !set.done && set.type == SetType.NORMAL) MaterialTheme.colorScheme.primary else typeColor(set.type), fontWeight = FontWeight.Bold)
                if (set.rpe.isNotEmpty()) Text(effortText(set.rpe, rir), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CleanMenu(menu, { menu = false }) { typeItems { menu = false } }
        }
    }
    val previousColumn: @Composable (Modifier) -> Unit = { m ->
        Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 2026-12-09 (audit R-3): last time's set is never cut to "84.5 kg × …". When it does not fit it loses its unit (the KG / LB
                // header names it), and if even that does not fit it may take a second line; a screen reader still hears the unit.
                var squeeze by remember(previous) { mutableStateOf(0) }
                val unitAt = previous.text.indexOf(" $unit ×")
                val shownPrevious = if (squeeze == 1 && unitAt >= 0) previous.subSequence(0, unitAt) + previous.subSequence(unitAt + 1 + unit.length, previous.length) else previous
                Text(
                    shownPrevious, Modifier.clickable(enabled = onPrevious != null, onClickLabel = "Copy last time") { onPrevious?.invoke() }.then(if (squeeze == 1 || fellBack) Modifier.semantics { contentDescription = previous.text + if (fellBack) ", last time in any workout, none yet in this slot" else "" } else Modifier),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = if (aimed || squeeze == 2) 2 else 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold,
                    onTextLayout = { if (squeeze < 2 && it.isLineEllipsized(it.lineCount - 1)) squeeze = if (squeeze == 0 && unitAt >= 0) 1 else 2 },
                )
                if (fellBack) Box(Modifier.padding(start = Space.xs).size(4.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)))
                if (onTimer != null) Box(Modifier.minTouch().clickable(onClick = onTimer), contentAlignment = Alignment.Center) {
                    Icon(CleanIcons.TimerLine, "Time this set", tint = if (timerRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            AnimatedVisibility(record.isNotEmpty() || program.isNotEmpty(), enter = Motion.appear(motion), exit = Motion.vanish(motion)) {
                PrBadges(record, Modifier.clickable(onClick = onRecord), landing = landing, program = program)
            }
        }
    }
    val fieldsRow: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        // What each box holds, in words: its set, which box, the value and its unit.
        val (weightWord, repsWord) = when (loadType) {
            LoadType.CARDIO -> "distance" to "time"
            LoadType.TIMED -> "weight" to "time"
            else -> "weight" to "reps"
        }
        val weightUnit = if (loadType == LoadType.CARDIO) "kilometres" else if (unit == "lb") "pounds" else "kilograms"
        val repsUnit = if (loadType == LoadType.CARDIO) "minutes" else if (loadType == LoadType.TIMED) "seconds" else "reps"
        Row(if (stacked) Modifier.weight(1f).then(fieldsMark) else fieldsMark, verticalAlignment = Alignment.CenterVertically) {
        PadField(set.weight, hintWeight, focus == 1, (if (stacked) Modifier.weight(1f) else Modifier.width(84.dp)).padding(horizontal = Space.xs), "$spoken $weightWord, ${if (set.weight.isEmpty()) "empty" else "${set.weight} $weightUnit"}", tint = if (beatsBest) MaterialTheme.colorScheme.primary else null) { onFocus(false) }
        // Audit AI-7 (B11): the two-line row has no header over the boxes, so each box carries its unit (holding the weight's still switches kg and lb).
        if (stacked) Text(if (loadType == LoadType.CARDIO) "km" else unit, unitHold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Box((if (stacked) Modifier.weight(1f) else Modifier.width(84.dp)).padding(horizontal = Space.xs)) {
            PadField(set.reps, hintReps, focus == 2, Modifier.fillMaxWidth(), "$spoken $repsWord, ${if (set.reps.isEmpty()) "empty" else "${set.reps} $repsUnit"}") { onFocus(true) }
            // Round 17 (17): the ▲ rises about a row's height from the box and fades; not in the layout, so nothing moves.
            if (rise.value < 1f) Text(
                "▲", Modifier.align(Alignment.TopCenter).testTag("beat rise").graphicsLayer { translationY = -28.dp.toPx() * rise.value; alpha = 1f - rise.value },
                color = colors.done, style = MaterialTheme.typography.labelMedium,
            )
        }
        if (stacked) Text(if (loadType == LoadType.CARDIO) "min" else if (loadType == LoadType.TIMED) "sec" else "reps", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
    val tickBox: @Composable () -> Unit = {
        // The whole cell is the checkbox; the press ripple stays on the box drawn in it. Correcting a finished workout has no ticks:
        // the place stays, empty, so the boxes line up as in a workout.
        val tickSource = remember { MutableInteractionSource() }
        val noTicks = LocalDraftSlot.current?.correcting == true
        Box(
            Modifier.width(44.dp).requiredSizeIn(minWidth = 48.dp, minHeight = 48.dp).then(tickMark).padGround()
                .then(if (noTicks) Modifier else Modifier.toggleable(set.done, tickSource, null, role = Role.Checkbox) { onTick() }
                    .semantics { contentDescription = spoken; stateDescription = if (set.done) "done" else "not done" }),
            contentAlignment = Alignment.Center,
        ) {
            if (!noTicks) Surface(
                color = Color.Transparent,
                shape = SmallShape,
                border = if (skin.tickIdleBorder == Color.Transparent) null else BorderStroke(skin.lineWidth, skin.tickIdleBorder),
                modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.size(width = 40.dp, height = 36.dp).clip(SmallShape).drawBehind { drawRect(box.value) }.indication(tickSource, LocalIndication.current),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(CleanIcons.Check, null, tint = if (set.done) skin.checkDone else skin.checkIdle)
                }
            }
        }
    }
    val frame = Modifier.padding(horizontal = Space.xs).then(bounds).onGloballyPositioned { places[0] = it }.prEdge(landing.isNotEmpty()).prWash(record.any { !it.matched }).doneTint(set.done, skin.rowDone).padding(start = Space.xs, end = Space.s, top = Space.xs, bottom = Space.xs)
    if (!stacked) Row(frame, verticalAlignment = Alignment.CenterVertically) {
        typeBox(); previousColumn(Modifier.weight(1f)); fieldsRow(); tickBox()
    } else Column(frame) {
        Row(verticalAlignment = Alignment.CenterVertically) { typeBox(); previousColumn(Modifier.weight(1f)); tickBox() }
        Row(Modifier.fillMaxWidth().padding(start = 44.dp + Space.xs, end = 44.dp), verticalAlignment = Alignment.CenterVertically) { fieldsRow() }
    }
    }
    }
    }
}

/**
 * The next-set highlight of a card, drawn behind its rows as one rectangle: when the set to do next changes it glides from the row it
 * was on to the new one (`Motion.glide`), fades in where there was none and out when there is no next set. Rows say where they are
 * ([rows], by the index of the set); the card's own coordinates are [container].
 */
private class Glide(initial: Int) {
    var container: LayoutCoordinates? = null
    val rows = HashMap<Int, LayoutCoordinates>()
    private val progress = Animatable(1f)
    private val alpha = Animatable(if (initial >= 0) 1f else 0f)
    /** The one glow when a rest runs out: 0 at rest, up to 1 and back. */
    private val glow = Animatable(0f)
    suspend fun flash() { glow.animateTo(1f, androidx.compose.animation.core.tween(Motion.GLOW_IN, easing = androidx.compose.animation.core.LinearEasing)); glow.animateTo(0f, androidx.compose.animation.core.tween(Motion.GLOW_OUT, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    private var shown = initial
    private var from: Rect? = null
    private var last: Rect? = null

    /** Round 30: how far the swiping row has gone (read in the draw, so the highlight is drawn again as the row moves; the row's own place is read live). */
    private var swipe by androidx.compose.runtime.mutableFloatStateOf(0f)
    fun watch(dx: Float) { swipe = dx }
    /**
     * The row the highlight is on is being removed: the highlight goes with it (at once when a swipe has already taken the row off the screen, else fading
     * as the row does), and the set that becomes current is lit by [go] fading in where it stands, so it never jumps back to the old place.
     */
    suspend fun drop(instant: Boolean) { if (instant) alpha.snapTo(0f) else alpha.animateTo(0f, Motion.quick()) }

    private fun rect(index: Int): Rect? {
        val c = container?.takeIf { it.isAttached } ?: return null
        val r = rows[index]?.takeIf { it.isAttached } ?: return null
        return c.localBoundingBoxOf(r, false)
    }

    suspend fun go(target: Int, motion: Boolean) {
        if (target < 0) {
            if (motion) alpha.animateTo(0f, Motion.quick()) else alpha.snapTo(0f)
            return
        }
        if (target == shown && alpha.value > 0f) {
            alpha.animateTo(1f, Motion.quick())
        } else if (alpha.value > 0f && shown >= 0) {
            from = last
            shown = target
            alpha.snapTo(1f)
            progress.snapTo(0f)
            if (motion) progress.animateTo(1f, Motion.glide()) else progress.snapTo(1f)
        } else {
            from = null
            shown = target
            progress.snapTo(1f)
            if (motion) alpha.animateTo(1f, Motion.quick()) else alpha.snapTo(1f)
        }
    }

    fun draw(scope: androidx.compose.ui.graphics.drawscope.DrawScope, color: Color, accent: Color) = with(scope) {
        swipe // read, so a swipe draws it again
        val a = alpha.value
        if (a <= 0f || shown < 0) return@with
        val to = rect(shown) ?: last ?: return@with
        val f = from
        val p = progress.value
        val r = if (f == null || p >= 1f) to else Rect(
            f.left + (to.left - f.left) * p, f.top + (to.top - f.top) * p, f.right + (to.right - f.right) * p, f.bottom + (to.bottom - f.bottom) * p,
        )
        last = r
        translate(r.left, r.top) {
            drawRoundRect(color, size = r.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), alpha = a)
            // Round 28: a leading accent bar marks the set to do now (the number in its row is the accent too).
            drawRoundRect(accent, topLeft = androidx.compose.ui.geometry.Offset(0f, 6.dp.toPx()), size = androidx.compose.ui.geometry.Size(3.dp.toPx(), (r.height - 12.dp.toPx()).coerceAtLeast(0f)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx()), alpha = a)
            val g = glow.value
            if (g > 0f) {
                drawRoundRect(accent.copy(alpha = 0.22f * g), size = r.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                drawRoundRect(accent.copy(alpha = 0.8f * g), size = r.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            }
        }
    }
}

/**
 * A done set's tint, spread across the row from the tick's end (the right) over `Motion.SWEEP`; un-ticking fades it as it always did.
 * With animations off it is there or not.
 */
@Composable
private fun Modifier.doneTint(done: Boolean, color: Color): Modifier {
    val motion = LocalMotion.current
    val reveal = remember { Animatable(if (done) 1f else 0f) }
    val fade = remember { Animatable(if (done) 1f else 0f) }
    LaunchedEffect(done) {
        if (done) {
            fade.snapTo(1f)
            if (motion) reveal.animateTo(1f, Motion.sweep()) else reveal.snapTo(1f)
        } else {
            if (motion) fade.animateTo(0f, Motion.quick()) else fade.snapTo(0f)
            reveal.snapTo(0f)
        }
    }
    return drawBehind {
        if (fade.value > 0f) clipRect(left = size.width * (1f - reveal.value)) {
            drawRoundRect(color, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), alpha = fade.value)
        }
    }
}

private val LocalNextGlide = staticCompositionLocalOf<Glide?> { null }

/** A set row's own height: closed to nothing when it is removed (the rows below glide up) and opened again when it comes back. */
private class RowGap {
    var open by androidx.compose.runtime.mutableFloatStateOf(1f)
    var hidden by mutableStateOf(false)
    var entered = 0
    /** The items of the card when the row was taken out: the row stays shut until the card shows other ones, which takes a frame or two, so it never reopens over the old rows. */
    var awaiting: Any? = null
    var removing = false
}

/** [arrival] is non-zero for a row that has just come into the card: its gap opens and it slides in. */
@Composable
private fun rememberRowGap(arrival: Int, items: Any): RowGap {
    val motion = LocalMotion.current
    val gap = remember { RowGap() }
    if (gap.awaiting != null && gap.awaiting !== items) { gap.awaiting = null; gap.open = 1f; gap.hidden = false; gap.removing = false }
    if (arrival != 0 && arrival != gap.entered) {
        gap.entered = arrival
        if (motion) gap.open = 0f
    }
    LaunchedEffect(arrival) {
        if (arrival != 0 && motion && gap.open < 1f) {
            try { androidx.compose.animation.core.animate(gap.open, 1f, animationSpec = Motion.gap()) { v, _ -> gap.open = v } } finally { gap.open = 1f }
        }
    }
    return gap
}

/**
 * Removing the row: it fades (at once when [hide], a swipe having taken it off the screen already) while its height closes, then [remove]
 * is called and the row below stands where it was.
 */
@Composable
private fun rememberRemoval(gap: RowGap, items: Any, highlighted: Boolean = false, remove: () -> Unit): (Boolean) -> Unit {
    val itemsNow by rememberUpdatedState(items)
    val glide = LocalNextGlide.current
    val highlightedNow by rememberUpdatedState(highlighted)
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(remove)
    val motion = LocalMotion.current
    return { hide ->
        if (!gap.removing) {
            gap.removing = true
            gap.hidden = hide
            scope.launch {
                // Round 30: the highlight of the current set goes with its row; the next current set is lit as it comes into the place.
                if (highlightedNow) launch { glide?.drop(hide) }
                if (motion) androidx.compose.animation.core.animate(gap.open, 0f, animationSpec = Motion.gap()) { v, _ -> gap.open = v }
                gap.awaiting = itemsNow
                latest()
            }
        }
    }
}

private fun Modifier.gapped(gap: RowGap): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, (placeable.height * gap.open).toInt()) { placeable.placeRelative(0, 0) }
}.graphicsLayer {
    clip = gap.open < 1f
    alpha = if (gap.hidden) 0f else gap.open
    translationX = -(1f - gap.open) * size.width * 0.2f
}

/** Where a set (or a round) has just come into a card, found by comparing its items with the last ones: the rows there open their gap. */
private class Arrivals(private var items: List<DraftItem>) {
    private var from = -1
    private var to = -1
    private var serial = 0

    fun update(now: List<DraftItem>): Arrivals {
        val before = items
        items = now
        val n = now.size - before.size
        if (n in 1..2) {
            val k = (now.size - n downTo 0).firstOrNull { k -> now.subList(0, k) == before.subList(0, k) && now.subList(k + n, now.size) == before.subList(k, before.size) }
            if (k != null) { from = k; to = k + n; serial++ }
        }
        return this
    }

    fun token(index: Int) = if (index in from until to) serial else 0
}

/** What the workout screen shows as a dialog over itself, grown from the thing that was tapped (`RowDialogHost`). */
private class RowDialog(val anchor: Rect, val row: Rect, val title: String, val content: @Composable (() -> Unit) -> Unit)

private class RowDialogs {
    var current by mutableStateOf<RowDialog?>(null)
    var open by mutableStateOf(false)

    /** Opens a dialog from [anchor] (the number that was tapped) for the set row [row], which stays lit and in view. */
    fun show(anchor: LayoutCoordinates?, row: LayoutCoordinates?, title: String, content: @Composable (() -> Unit) -> Unit) {
        val a = anchor?.takeIf { it.isAttached }?.boundsInWindow()
        val r = row?.takeIf { it.isAttached }?.boundsInWindow() ?: a ?: return
        current = RowDialog(a ?: r, r, title, content)
        open = true
    }

    fun close() { open = false }
}

private val LocalRowDialogs = staticCompositionLocalOf<RowDialogs?> { null }

/**
 * The dialogs of a set row (a set's "Change type") drawn inside the workout rather than in a window: a scrim with the row cut out of it
 * and outlined, so the set the dialog belongs to stays visible and lit, and a card that grows from the tapped number to the middle of the
 * screen (or just under or over the row when the middle would cover it), clipped to its growing bounds, and shrinks back on close. Back
 * and a tap outside close it. Without animations it is there or not.
 */
@Composable
private fun RowDialogHost(host: RowDialogs) {
    val dialog = host.current ?: return
    val motion = LocalMotion.current
    val p = remember(dialog) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(dialog, host.open) {
        if (host.open) { if (motion) p.animateTo(1f, Motion.dialog()) else p.snapTo(1f) }
        else {
            if (motion) p.animateTo(0f, Motion.dialog()) else p.snapTo(0f)
            if (host.current === dialog) host.current = null
        }
    }
    BackHandler(host.open) { host.close() }
    val scheme = MaterialTheme.colorScheme
    var origin by remember { mutableStateOf(Offset.Zero) }
    val cardRect = remember { arrayOf(Rect.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        val row = dialog.row.translate(-origin)
        val anchor = dialog.anchor.translate(-origin)
        // The scrim, with the row's place cut out and ringed.
        Box(
            Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = 0.32f * p.value))
                    val m = 3.dp.toPx()
                    val tl = Offset(row.left - m, row.top - m)
                    val sz = Size(row.width + 2 * m, row.height + 2 * m)
                    val radius = androidx.compose.ui.geometry.CornerRadius(11.dp.toPx())
                    drawRoundRect(Color.Black, tl, sz, radius, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                    drawRoundRect(scheme.primary.copy(alpha = p.value), tl, sz, radius, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                }
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close") { host.close() },
        )
        Box(
            Modifier.fillMaxSize()
                .drawWithContent {
                    val q = p.value
                    val c = cardRect[0]
                    fun mix(a: Float, b: Float) = a + (b - a) * q
                    val box = Rect(mix(anchor.left, c.left), mix(anchor.top, c.top), mix(anchor.right, c.right), mix(anchor.bottom, c.bottom))
                    val path = androidx.compose.ui.graphics.Path().apply {
                        addRoundRect(androidx.compose.ui.geometry.RoundRect(box, androidx.compose.ui.geometry.CornerRadius(mix(8.dp.toPx(), 24.dp.toPx()))))
                    }
                    clipPath(path) { this@drawWithContent.drawContent() }
                }
                .layout { measurable, constraints ->
                    val margin = 24.dp.roundToPx()
                    val maxW = (constraints.maxWidth - 2 * margin).coerceIn(0, 360.dp.roundToPx())
                    val gap = 12.dp.roundToPx()
                    val wanted = measurable.maxIntrinsicHeight(maxW).coerceAtMost(constraints.maxHeight - 2 * margin)
                    val below = row.bottom.toInt() + gap
                    val roomBelow = constraints.maxHeight - margin - below
                    val roomAbove = row.top.toInt() - gap - margin
                    // Centred, unless that would cover the set: then just under it, or over it; with no room for the whole card either side it takes the larger room and scrolls.
                    var height = wanted
                    var y = (constraints.maxHeight - wanted) / 2
                    if (y < row.bottom + gap && y + wanted > row.top - gap) {
                        if (wanted <= roomBelow) y = below
                        else if (wanted <= roomAbove) y = row.top.toInt() - gap - wanted
                        else if (roomBelow >= roomAbove) { height = roomBelow.coerceAtLeast(0); y = below }
                        else { height = roomAbove.coerceAtLeast(0); y = margin }
                    }
                    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints(maxWidth = maxW, maxHeight = height))
                    val x = (constraints.maxWidth - placeable.width) / 2
                    cardRect[0] = Rect(x.toFloat(), y.toFloat(), (x + placeable.width).toFloat(), (y + placeable.height).toFloat())
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
                },
        ) {
            Surface(
                Modifier.glass(clean.app.ui.theme.SheetShape, haze = null, lift = 16.dp).consumeTaps()
                    .semantics { paneTitle = dialog.title },
                shape = clean.app.ui.theme.SheetShape, color = Color.Transparent,
            ) {
                Column(Modifier.graphicsLayer { alpha = ((p.value - 0.2f) / 0.5f).coerceIn(0f, 1f) }.verticalScroll(rememberScrollState()).padding(vertical = Space.l)) {
                    Text(dialog.title, Modifier.padding(horizontal = Space.xl, vertical = Space.s).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    dialog.content { host.close() }
                }
            }
        }
    }
}

/** The gap between a pair's two halves; the column heads over them use the same one. */
private val SIDES_GAP = 4.dp

/** What one set of a card was read against and shows, worked out once for its row. */
private class SetView(
    val index: Int, val item: DraftSet, val name: String, val c: SetContext, val label: String, val spoken: String,
    val before: clean.core.SetItem?, val aim: Target?, val lastWeight: String?, val lastReps: String?,
    val hintWeight: String, val hintReps: String,
    /** Which of its boxes the number pad is on: 0 for neither, 1 for the weight, 2 for the reps. */
    val focus: Int, val padMeta: PadMeta?,
    /** Whether it is the first set done as a variation other than the one before it. */
    val newVariation: Boolean,
    /** Program PRs, stage B: Previous is the overall last time because the card's slot has no history in the era yet. */
    val fellBack: Boolean = false,
)

/** One side of a left and right pair: a set with its own boxes and tick. */
private class Half(
    val set: DraftSet, val side: String,
    /** Whether this round's halves differ in kind: each half then shows its own kind. */
    val mixed: Boolean,
    /** How a screen reader names it: "Set 2 left". */
    val spoken: String,
    /** Last time's matching set, as text; null when there was none. */
    val previous: String?,
    val hintWeight: String, val hintReps: String, val highlight: Boolean, val focus: Int,
    /** Where the card's next-set highlight finds this half. */
    val bounds: Modifier,
    val onFocus: (Boolean) -> Unit, val onPrevious: (() -> Unit)?, val onTick: () -> Unit,
)

/**
 * A left and right pair as one row: the round's number or letter (its kind, when both halves share one; a round whose halves differ shows its number and each half its own letter), then the two
 * halves side by side, and under them one row of badges: what the round earned, each kind once with the side or sides
 *  * that earned it. A pair is removed, re-typed and given a variation as a whole, or a half is re-typed on its own (a hold on the half, its side mark, or the round menu). [right] is null for a last set
 * left without its partner.
 */
@Composable
private fun PairRow(
    label: String, spoken: String, type: SetType?, rpe: String, rir: Boolean, unit: String, loadType: LoadType,
    left: Half, right: Half?, records: List<Pair<PrKind, Set<Side>>>, onRecord: () -> Unit,
    /** Program PRs of the round's halves (2026-12-10), as [records] but without sides. */
    program: Set<PrKind> = emptySet(),
    variations: List<Pair<String, String>>, onVariation: (String) -> Unit, onPlates: (() -> Unit)?, onType: (SetType) -> Unit, onHalfType: (Boolean, SetType) -> Unit, onRemove: () -> Unit,
    /** Non-zero when the round has just come into the card: its gap opens and it slides in. */
    arrival: Int = 0,
    items: Any = Unit,
) {
    var menu by remember { mutableStateOf(false) }
    // The side whose own kind is being changed, if any.
    var sideType by remember { mutableStateOf<Side?>(null) }
    val colors = LocalCleanColors.current
    val motion = LocalMotion.current
    val gap = rememberRowGap(arrival, items)
    val landing = rememberLanding(records.mapTo(HashSet()) { it.first })
    val removeRow = rememberRemoval(gap, items, left.highlight || right?.highlight == true, onRemove)
    val host = LocalRowDialogs.current
    // Where the round and its number are, for the dialogs that grow from the number.
    val places = remember { arrayOfNulls<LayoutCoordinates>(2) }
    // The side whose kind is changed on its own: a dialog of the workout, or the window one where there is none (the Correct page).
    fun askSide(side: Side) {
        val half = if (side == Side.LEFT) left else right ?: left
        if (host != null) host.show(places[1], places[0], "${if (side == Side.LEFT) "Left" else "Right"} side: change type") { close ->
            SideTypeChoices(half) { close(); onHalfType(side == Side.RIGHT, it) }
        } else sideType = side
    }
    val typeItems: @Composable (() -> Unit) -> Unit = { close ->
        for (t in SetType.entries) DropdownMenuItem({ Text(typeName(t), color = typeColor(t)) }, { close(); onType(t) })
        // One side on its own (a hold on a half does the same).
        if (right != null) {
            HorizontalDivider()
            DropdownMenuItem({ Text("Left side type…") }, { close(); askSide(Side.LEFT) })
            DropdownMenuItem({ Text("Right side type…") }, { close(); askSide(Side.RIGHT) })
        }
        if (variations.isNotEmpty()) {
            HorizontalDivider()
            for ((name, short) in variations) DropdownMenuItem({ Text("As $short") }, { close(); onVariation(name) })
        }
        if (onPlates != null) {
            HorizontalDivider()
            DropdownMenuItem({ Text("Plates for this weight") }, { close(); onPlates() })
        }
        HorizontalDivider()
        DropdownMenuItem({ Text("Remove set", color = colors.danger) }, { close(); removeRow(false) })
    }
    // A swipe acts on the round as one half at a time: the first half not done, else (all done) the last one is un-ticked.
    val swipeHalf = if (!left.set.done) left else if (right != null && !right.set.done) right else right ?: left
    Box(Modifier.gapped(gap)) {
    SetSwipe(swipeHalf.set.done, swipeHalf.onTick, { removeRow(true) }) {
      Column {
        Row(Modifier.padding(horizontal = Space.xs).onGloballyPositioned { places[0] = it }.prEdge(landing.isNotEmpty()).padding(start = Space.xs, end = Space.s, top = Space.xs, bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            val typeWords = type?.let { typeName(it).lowercase() } ?: "left ${typeName(left.set.type).lowercase()}, right ${right?.set?.type?.let(::typeName)?.lowercase()}"
            Box(
                Modifier.width(44.dp).requiredSizeIn(minWidth = 48.dp, minHeight = 48.dp).onGloballyPositioned { places[1] = it }
                    .clickable(onClickLabel = "Change type") { if (host != null) host.show(places[1], places[0], "Change type", typeItems) else menu = true }
                    .semantics { contentDescription = "$spoken, $typeWords${if (rpe.isEmpty()) "" else if (rir) ", ${effortText(rpe, true)}" else ", RPE $rpe"}. Change type" },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, color = type?.let { typeColor(it) } ?: Color.Unspecified, fontWeight = FontWeight.Bold)
                    if (rpe.isNotEmpty()) Text(effortText(rpe, rir), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                CleanMenu(menu, { menu = false }) { typeItems { menu = false } }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(SIDES_GAP)) {
                SideHalf(left, unit, loadType, Modifier.weight(1f)) { askSide(Side.LEFT) }
                if (right != null) SideHalf(right, unit, loadType, Modifier.weight(1f)) { askSide(Side.RIGHT) } else Spacer(Modifier.weight(1f))
            }
        }
        AnimatedVisibility(records.isNotEmpty() || program.isNotEmpty(), enter = Motion.appear(motion), exit = Motion.vanish(motion)) {
            PrBadges(
                records.mapTo(HashSet()) { it.first }, Modifier.padding(start = 56.dp, end = Space.m, bottom = Space.xs).clickable(onClick = onRecord),
                sides = records.toMap(),
                landing = landing, program = program,
            )
        }
      }
    }
    }
    sideType?.let { side ->
        val half = if (side == Side.LEFT) left else right ?: left
        val name = if (side == Side.LEFT) "Left" else "Right"
        CleanDialog(
            onDismissRequest = { sideType = null },
            title = { Text("$name side: change type") },
            text = { Column { SideTypeChoices(half) { sideType = null; onHalfType(side == Side.RIGHT, it) } } },
            confirmButton = { TextButton(onClick = { sideType = null }) { Text("Cancel") } },
        )
    }
}

/** The kinds one half of a round can be, the one it is now marked. */
@Composable
private fun SideTypeChoices(half: Half, onPick: (SetType) -> Unit) {
    for (t in SetType.entries) TextButton(onClick = { onPick(t) }, Modifier.fillMaxWidth().minTouch()) {
        Text(typeName(t) + if (t == half.set.type) " (now)" else "", Modifier.fillMaxWidth(), color = typeColor(t))
    }
}

/**
 * One half of a pair: its weight and reps boxes and its tick over a quiet line holding the side's letter and last
 * time's matching set. Done it is tinted green, next to do it takes the accent, else a faint container; the tick pops.
 */
@Composable
private fun SideHalf(h: Half, unit: String, loadType: LoadType, modifier: Modifier, onChangeType: () -> Unit) {
    val motion = LocalMotion.current
    val pop = remember { Animatable(1f) }
    var was by remember { mutableStateOf(h.set.done) }
    val haptic = rememberHaptic()
    val feel = LocalFeel.current
    LaunchedEffect(h.set.done) {
        if (h.set.done && !was) {
            if (feel.tick != "off") haptic(Haptic.Set)
            if (motion) {
                pop.snapTo(0.75f)
                pop.animateTo(1f, Motion.reward())
            }
        }
        was = h.set.done
    }
    val skin = workoutSkin()
    // The faint tile of a half that is neither next (the card's gliding highlight lights that one) nor done (its tint spreads over the tile, which goes after).
    val tint = animateColorAsState(
        if (h.highlight || h.set.done) Color.Transparent else skin.rowIdleHalf,
        animationSpec = if (h.set.done) Motion.afterSweep() else Motion.quick(), label = "half",
    )
    val box = animateColorAsState(if (h.set.done) skin.tickDone else skin.tickIdle, Motion.quick(), label = "tick")
    val (weightWord, repsWord) = when (loadType) {
        LoadType.CARDIO -> "distance" to "time"
        LoadType.TIMED -> "weight" to "time"
        else -> "weight" to "reps"
    }
    val weightUnit = if (loadType == LoadType.CARDIO) "kilometres" else if (unit == "lb") "pounds" else "kilograms"
    val repsUnit = if (loadType == LoadType.CARDIO) "minutes" else if (loadType == LoadType.TIMED) "seconds" else "reps"
    // A hold on the half (its padding and its quiet line) changes its kind on its own; the boxes and the tick keep their taps.
    Column(
        modifier.drawBehind { if (tint.value.alpha > 0f) drawOutline(SmallShape.createOutline(size, layoutDirection, this), tint.value) }.then(h.bounds).doneTint(h.set.done, skin.rowDone)
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onLongClickLabel = "Change type", onLongClick = onChangeType, onClick = {})
            .padding(horizontal = Space.xs, vertical = Space.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PadField(h.set.weight, h.hintWeight, h.focus == 1, Modifier.weight(1.2f).padding(end = Space.xxs), "${h.spoken} $weightWord, ${if (h.set.weight.isEmpty()) "empty" else "${h.set.weight} $weightUnit"}") { h.onFocus(false) }
            PadField(h.set.reps, h.hintReps, h.focus == 2, Modifier.weight(1f).padding(end = Space.xxs), "${h.spoken} $repsWord, ${if (h.set.reps.isEmpty()) "empty" else "${h.set.reps} $repsUnit"}") { h.onFocus(true) }
            // The whole cell is the checkbox; the press ripple stays on the box drawn in it. None on the Correct page.
            val tickSource = remember { MutableInteractionSource() }
            val noTicks = LocalDraftSlot.current?.correcting == true
            Box(
                Modifier.width(40.dp).requiredSizeIn(minWidth = 48.dp, minHeight = 48.dp).padGround()
                    .then(if (noTicks) Modifier else Modifier.toggleable(h.set.done, tickSource, null, role = Role.Checkbox) { h.onTick() }
                        .semantics { contentDescription = h.spoken; stateDescription = if (h.set.done) "done" else "not done" }),
                contentAlignment = Alignment.Center,
            ) {
                if (!noTicks) Surface(
                    color = Color.Transparent,
                    shape = SmallShape,
                    border = if (skin.tickIdleBorder == Color.Transparent) null else BorderStroke(skin.lineWidth, skin.tickIdleBorder),
                    modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.size(width = 36.dp, height = 36.dp).clip(SmallShape).drawBehind { drawRect(box.value) }.indication(tickSource, LocalIndication.current),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(CleanIcons.Check, null, tint = if (h.set.done) skin.checkDone else skin.checkIdle)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            // The side letter is also this half's own kind control: it adds the kind's letter when the round's halves differ, and a tap changes it.
            // A small slot in the line; the 48 dp hit area is centred on it and overlaps the air around, so the row keeps its height.
            Box(Modifier.size(width = 24.dp, height = 16.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.reach().clickable(onClickLabel = "Change type", onClick = onChangeType)
                        .semantics { contentDescription = "${h.side}, ${h.spoken.removeSuffix(" " + h.side.lowercase()).lowercase()}, ${typeName(h.set.type).lowercase()}, change type" },
                    contentAlignment = Alignment.Center,
                ) {
                    Row {
                        Text(h.side.take(1), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (h.mixed) Text(h.set.type.letter.ifEmpty { "N" }, Modifier.padding(start = Space.xxs), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (h.set.type == SetType.NORMAL) MaterialTheme.colorScheme.onSurfaceVariant else typeColor(h.set.type))
                    }
                }
            }
            Text(
                h.previous ?: NONE, Modifier.padding(start = Space.s).clickable(enabled = h.onPrevious != null, onClickLabel = "Copy last time") { h.onPrevious?.invoke() },
                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Which box the number pad is typing into: a card (by its key), a set in it, and its weight or its reps box. */
private data class PadTarget(val card: String, val item: Int, val reps: Boolean)

/** What the pad needs to know about that box: how big a step is, what an empty box stands for, and whether a decimal point is allowed. */
private data class PadMeta(val step: Double, val hint: String, val decimal: Boolean, val above: String = "", val gym: clean.core.GymWeights = clean.core.GymWeights.NONE, val gear: clean.core.Gear? = null)

/** One of the four tiles at the top of an exercise's menu: an icon over a word. */
@Composable
private fun RowScope.MenuTile(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).clip(SmallShape).background(MaterialTheme.colorScheme.surfaceContainer).clickable(onClick = onClick).heightIn(min = 64.dp).padding(vertical = Space.s),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * B2 WO-1 (mockup 04): the name of the card at the top of the list and how far it is ("set 3 of 5"), pinned under the top bar once the card's own
 * name row has scrolled away; a tap opens the exercise as the card's name does.
 */
@Composable
private fun PinnedExercise(model: AppModel, block: DraftBlock, modifier: Modifier = Modifier) {
    val total = block.items.count { it is DraftSet }
    val done = block.items.count { it is DraftSet && it.done }
    Row(
        modifier.fillMaxWidth().height(40.dp).background(pageGround()).clickable(onClickLabel = "Open the exercise") { model.open(Screen.ExerciseDetail(block.exercise, tab = WORKOUT_EXERCISE_TAB)) }
            .padding(horizontal = Space.l).testTag("pinned exercise"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Text(block.exercise, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (total > 0) Text(if (done >= total) "all done" else "set ${done + 1} of $total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** What ticking [set] logs, as the rest bar names it ("40 × 5"): each empty box takes its grey hint; null when either box would stay empty. */
private fun loggedAs(set: DraftSet, hintWeight: String, hintReps: String): String? {
    val w = set.weight.ifEmpty { hintWeight }
    val r = set.reps.ifEmpty { hintReps }
    return if (w.isNotEmpty() && r.isNotEmpty()) "$w × $r" else null
}

/** The number pad's state: open on a box, or closed. */
private class Pad {
    var target by mutableStateOf<PadTarget?>(null)
    var meta by mutableStateOf(PadMeta(1.0, "", false))
    /** Until a key is pressed in a box just entered, the first digit replaces what is there. */
    var fresh = true

    /** Where the pad itself is drawn and where each weight or reps box is, in the window; a tap anywhere else closes the pad. */
    var bounds: Rect? = null
    /** The pad's height in px while it is up (zero otherwise): the list leaves this much room at its end, so it scrolls under the pad. */
    var height by mutableStateOf(0)
    /** 2026-12-09 (audit E-6): the rest bar's height in px while it floats above the pad (zero otherwise), so a box brought into view clears it too. */
    var restBar = 0
    val fields = HashMap<Any, androidx.compose.ui.layout.LayoutCoordinates>()
    /** 2026-12-09 (audit E-4): each set's own tick (card id and item), registered by its card, so the pad's log key does exactly what the row's tick does. */
    val ticks = HashMap<Pair<String, Int>, () -> Unit>()
    /** B2 WO-3: what each open set will log when ticked ("40 × 5": the box, else the grey hint), by card id and item, for the rest bar's Next line. */
    val hints = mutableStateMapOf<Pair<String, Int>, String>()

    fun hint(card: String, item: Int, text: String?) {
        val key = card to item
        if (text == null) { if (hints.containsKey(key)) hints.remove(key) } else if (hints[key] != text) hints[key] = text
    }

    /** The one way the pad goes away: no box is left in edit mode. What was typed stays in the box. */
    fun close() {
        target = null
        fresh = true
    }

    fun focus(card: String, item: Int, reps: Boolean) {
        target = PadTarget(card, item, reps)
        fresh = true
    }
}

/** The pad of the workout screen on show, for its boxes to say where they are. */
private val LocalPad = staticCompositionLocalOf<Pad?> { null }

/**
 * With the number pad up, a tap anywhere outside the pad and the pad's own ground (the number boxes and the set's tick, see
 * [padGround]) closes it, when the finger lifts. Nothing is consumed, so the thing under the finger still gets its tap: a button
 * closes the pad and does its work. A touch that moves past the slop (a scroll, a swipe), holds, or has a second finger is not a
 * tap and leaves the pad up. Seen at the Initial pass, so it sees the touch before anything under it can take it.
 */
private fun Modifier.closePadOnTap(pad: Pad): Modifier = composed {
    var origin by remember { mutableStateOf(Offset.Zero) }
    this.onGloballyPositioned { origin = it.positionInWindow() }.pointerInput(pad) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (pad.target == null) return@awaitEachGesture
            val at = down.position + origin
            if (pad.bounds?.contains(at) == true || pad.fields.values.any { it.isAttached && it.boundsInWindow().contains(at) }) return@awaitEachGesture
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                val far = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                val long = change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis
                if (event.changes.size > 1 || far || long) return@awaitEachGesture
                if (!change.pressed) {
                    pad.close()
                    return@awaitEachGesture
                }
            }
        }
    }
}

/** Marks a spot as the number pad's own ground: a tap on it does not close the pad (the number boxes; the set's tick box). */
private fun Modifier.padGround(): Modifier = composed {
    val pad = LocalPad.current
    val me = remember { Any() }
    if (pad != null) DisposableEffect(pad) { onDispose { pad.fields.remove(me) } }
    // G-11: the live coordinates are kept (when placed) and the window bounds are worked out only when a finger lands, not for every box on every frame of a scroll.
    this.onPlaced { if (pad != null) pad.fields[me] = it }
}

/** A weight or reps box. Tapping it opens the app's own number pad, not the phone's keyboard. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PadField(value: String, placeholder: String, focused: Boolean, modifier: Modifier, description: String, tint: Color? = null, onClick: () -> Unit) {
    // Once the pad is up (it takes its place at once), the box being typed into is brought back above it.
    val requester = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val padFor = LocalPad.current
    LaunchedEffect(focused) {
        if (focused) {
            // Once the pad has its height (the frame after it appears), the box is brought clear of the whole pad, which floats over the list.
            androidx.compose.runtime.withFrameNanos { }
            // 2026-12-09 (audit E-6): the rest bar floats above the pad, and bring-into-view ignores the list's own bottom room, so it is added here.
            requester.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + (padFor?.let { it.height + it.restBar } ?: 0).toFloat()))
        }
    }
    val skin = workoutSkin()
    Box(
        modifier.onSizeChanged { size = it }.padGround().bringIntoViewRequester(requester).clip(SmallShape).background(skin.boxFill)
            .border(if (focused) skin.focusWidth else skin.lineWidth, if (focused) skin.focusBorder else skin.boxBorder, SmallShape)
            .clickable(onClickLabel = "Edit", onClick = onClick).semantics { contentDescription = description }.padding(vertical = Space.s, horizontal = Space.xs),
        contentAlignment = Alignment.Center,
    ) {
        // A box holds up to 8 characters ("12345.75") in a space of about 68 dp, so at the largest text it may step down to half before it would cut a digit.
        val fit = rememberFitScale(value, least = 0.5f)
        Text(
            value.ifEmpty { placeholder }, maxLines = 1, softWrap = false, style = fit.fitted(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold, onTextLayout = fit::onLayout,
            color = if (value.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = hintAlpha()) else tint ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * The number pad for weights and reps: digits on the left; on the right, putting it away, a step
 * up and a step down (a weight step, or one rep), and on to the next box.
 */
@Composable
private fun Keypad(meta: PadMeta, rpe: String?, rir: Boolean, onKey: (String) -> Unit, onRpe: (String) -> Unit, onNext: () -> Unit, onHide: () -> Unit, canLog: Boolean = false, onLog: (() -> Unit)? = null, plates: String? = null, flatTop: Boolean = false) {
    val haptic = rememberHaptic()
    // [rpe] is the set's value ("" for none), always as RPE; null when the user has switched the effort key off. With [rir] the key and the scale are written as reps in reserve (RIR n is RPE 10 − n).
    var picking by remember { mutableStateOf(false) }
    val skin = workoutSkin()
    @Composable
    fun RowScope.Key(label: String, side: Boolean = false, main: Boolean = false, enabled: Boolean = true, icon: ImageVector? = null, spoken: String = label, width: Float = 1f, caption: String? = null, onClick: () -> Unit) {
        val back = when {
            main -> MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.3f)
            side -> skin.keyFill
            else -> Color.Transparent
        }
        val front = if (main) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        val line = if (main || skin.keyBorder == Color.Transparent) Color.Transparent else skin.keyBorder.copy(alpha = if (enabled) 1f else 0.25f)
        Box(
            // 54 dp less the 3 dp air on each side: every key is at least 48 dp to the finger.
            Modifier.weight(width).height(54.dp).padding(Space.xs).clip(cardShape()).background(back).border(skin.lineWidth, line, cardShape())
                .pressable(enabled, dip = 0.92f) { haptic(Haptic.Tick); onClick() }
                .semantics { role = Role.Button; if (spoken != label) contentDescription = spoken },
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null && caption != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Icon(icon, null, tint = front)
                Column {
                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = if (enabled) front else front.copy(alpha = lightAlpha(0.25f, 0.5f)))
                    Text(caption, style = MaterialTheme.typography.labelSmall, color = front.copy(alpha = if (enabled) 0.8f else 0.4f))
                }
            }
            else if (icon != null) Icon(icon, label, tint = front)
            else Text(label, style = if (side || main) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = if (enabled) front else front.copy(alpha = lightAlpha(0.25f, 0.5f)))
        }
    }
    // Glass over the list that scrolls under it (solid where there is no blur source).
    // With the rest strip on top of it (B2 WO-5) the pad's top is square, so the two read as one panel.
    val padShape = if (flatTop) androidx.compose.ui.graphics.RectangleShape else SheetTopShape
    Surface(color = Color.Transparent, shape = padShape, modifier = Modifier.glass(padShape, LocalHaze.current, lift = 10.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Space.s, vertical = Space.s)) {
            val step = shortNumber(meta.step)
            if (plates != null) Text(plates, Modifier.padding(horizontal = Space.xs, vertical = Space.xxs).testTag("plates line"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            // How hard the set felt: the scale opens above the keys in two rows, and the value chosen is tapped again to clear it.
            if (picking && rpe != null) for (line in (if (rir) RPE_VALUES.reversed() else RPE_VALUES).chunked(5)) Row(Modifier.padding(bottom = Space.xs)) {
                for (value in line) {
                    val on = value == rpe
                    Text(
                        if (rir) shortNumber(10.0 - value.toDouble()) else value, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(Space.xxs).clip(SmallShape).background(if (on) MaterialTheme.colorScheme.primary else skin.keyFill)
                            .border(skin.lineWidth, if (on || skin.keyBorder == Color.Transparent) Color.Transparent else skin.keyBorder, SmallShape)
                            .selectable(on, role = Role.RadioButton) { onRpe(if (on) "" else value) }.semantics { contentDescription = if (rir) "RIR ${shortNumber(10.0 - value.toDouble())}" else "RPE $value" }
                            .heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically),
                    )
                }
                // The shorter second row keeps the first row's widths.
                repeat(5 - line.size) { Spacer(Modifier.weight(1f).padding(Space.xxs)) }
            }
            // Five columns: the digits (the close key under 7), then a column of steps and effort, then Next, Same and Delete, each a key of its own.
            Row {
                for (d in "123") Key(d.toString()) { onKey(d.toString()) }
                Key("−$step", side = true, spoken = "Down $step") { onKey("-") }
                Key("Next", main = true, onClick = onNext)
            }
            Row {
                for (d in "456") Key(d.toString()) { onKey(d.toString()) }
                Key("+$step", side = true, spoken = "Up $step") { onKey("+") }
                Key("Same", side = true, enabled = meta.above.isNotEmpty(), spoken = "Same as the set above") { onKey("same") }
            }
            Row {
                for (d in "789") Key(d.toString()) { onKey(d.toString()) }
                // RPE when switched on; its place stays empty when it is off.
                if (rpe != null) {
                    val word = if (rir) "RIR" else "RPE"
                    val now = if (rir) effortText(rpe, true).removeSuffix(" RIR") else rpe
                    Key(if (rpe.isEmpty()) word else now, side = true, spoken = if (rpe.isEmpty()) "Effort, $word" else "Effort, $word $now") { picking = !picking }
                }
                else Spacer(Modifier.weight(1f))
                Key("⌫", side = true, spoken = "Delete") { onKey("back") }
            }
            // The close key under 7, 0 under 8, the point under 9; the two columns to the right are the log key (2026-12-09, audit E-4, the user's pick: a set is
            // typed and logged without the thumb leaving the pad; the tick does not move the pad, round 27), or empty where nothing is ticked (the Correct page).
            Row {
                Key("Hide", side = true, icon = CleanIcons.ChevronDown, spoken = "Close keyboard", onClick = onHide)
                Key("0") { onKey("0") }
                Key(".", enabled = meta.decimal, spoken = "Decimal point") { onKey(".") }
                if (onLog != null) Key("Log", main = true, enabled = canLog, icon = CleanIcons.Check, spoken = "Log this set", width = 2f, caption = "then next set", onClick = onLog)
                else Spacer(Modifier.weight(2f))
            }
        }
    }
}

/** The scale for how hard a set felt, as Strong has it: 6 to 10 in half steps. */
private val RPE_VALUES = listOf("6", "6.5", "7", "7.5", "8", "8.5", "9", "9.5", "10")

/**
 * The chooser over the user's exercises and the library (round 28, replacing the card in the middle of the screen): a [PickerSheet] with the search pill
 * always out at the top (the Library's pill, [SearchOpener.pinned]), the filter chips, then the Library's list: Favourites, Recent with the last day and
 * best set of each, and A to Z. A name that matches nothing can be created.
 *
 * One tap on a row picks that exercise ([onPick]: in a workout it is added to the end, the queue). With [onPickNext] each row also has a small "Do next"
 * button that picks it to go right after the exercise being done now. With [onPickMany] every row has a ring, and ticking one starts a multi-select: a
 * tap on a row then ticks it, the rings show the order they will be added in, and the bar at the foot ([confirm], "Add 2") hands over the names in that
 * order; [multiOnly] makes a tap tick from the start (the Workout sheet's "Pick exercises", where there is no Do next).
 */
@Composable
fun ExercisePicker(
    model: AppModel, workouts: List<Workout>, onPick: (String) -> Unit, onDismiss: () -> Unit, onPickMany: ((List<String>) -> Unit)? = null, replacing: String? = null,
    title: String = if (replacing != null) "Replace exercise" else "Choose an exercise", onPickNext: ((String) -> Unit)? = null,
    multiOnly: Boolean = false, confirm: String = "Add",
) {
    val settings by model.settings.collectAsState()
    val all = remember(workouts, settings) { allExercises(workouts, settings.keys) }
    // The muscles the list shows are the user's own where set, as everywhere else.
    val musclesOf = remember(settings) { { name: String -> model.musclesOf(name) } }
    // Replacing [replacing]: the exercises worth swapping it for, from the library and the user's own (clean.core.swapSuggestions).
    val suggested = remember(replacing, all, settings) {
        if (replacing == null) emptyList() else clean.core.swapSuggestions(replacing, all.map { it.name }, musclesOf, all.filter { it.sessions > 0 }.associate { it.name to it.sessions })
    }
    // With [onPickMany] several can be ticked, in the order they are to be added.
    val ticked = remember { mutableStateListOf<String>() }
    val search = rememberSearchOpener().also { it.pinned = true; it.open = true }
    val nextButton: (@Composable (String) -> Unit)? = if (onPickNext != null) { name -> DoNext(name) { onPickNext(name) } } else null
    PickerSheet(
        title, onDismiss,
        bottom = if (onPickMany != null && ticked.isNotEmpty()) ({
            MainButton("$confirm ${ticked.size}", { onPickMany(ticked.toList()) }, Modifier.padding(Space.l).fillMaxWidth())
        }) else null,
    ) {
        ExerciseList(
            all, musclesOf, onClick = onPick, onCreate = onPick, modifier = Modifier.weight(1f),
            favourites = settings.filterValues { it.favourite }.keys, hideLibrary = true, unitOf = model::unitOf,
            ticked = if (onPickMany != null) ticked else null, onTick = { if (!ticked.remove(it)) ticked.add(it) }, tapTicks = multiOnly,
            suggested = suggested, search = search,
            trailing = nextButton,
        )
    }
}

/** The small "Do next" at the end of a picker row: the exercise goes right after the one being done now instead of to the end. */
@Composable
private fun DoNext(exercise: String, onClick: () -> Unit) {
    // 2026-12-09 (audit E-8): drawn 36 dp high, but its hit area is 48 dp, so a near miss does not add the exercise to the end of the workout.
    Box(
        Modifier.reach().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).semantics { contentDescription = "Do $exercise next" },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.heightIn(min = 36.dp).tile(PillShape).clip(PillShape).padding(horizontal = Space.m),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Icon(CleanIcons.Forward, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Do next", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
/**
 * Correcting a finished workout (`AppModel.correction`, opened from its page's Edit): its own page, apart from any workout in
 * progress. The name, the note, the start and the end can be changed, and the cards are the workout's own with no ticks: every
 * set that holds its values counts. There is no clock, rest, banner or notification. Save puts the corrected workout in place of
 * the old one; leaving with changes asks first.
 */
@Composable
fun CorrectScreen(model: AppModel) {
    val draft = model.correction
    if (draft == null) {
        // Only while this page is the one on top: as it goes it must not take the page under it along.
        LaunchedEffect(Unit) { if (model.stack.lastOrNull() == Screen.Correct) model.back() }
        return
    }
    val slot = model.correctionSlot
    val workouts by model.workouts.collectAsState()
    var picking by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val offerUndo = { what: String, restore: () -> Unit -> model.say(what) { restore() } }
    val stored by model.options.collectAsState()
    val keys = remember(draft.blocks) { cardKeys(draft.blocks) }
    val keysNow by rememberUpdatedState(keys)
    val pad = remember { Pad() }
    val actions = remember(pad) { PadActions(pad, slot) { keysNow } }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(ime, density) {
        snapshotFlow { ime.getBottom(density) > 0 }.distinctUntilChanged().collect { if (it) pad.close() }
    }
    fun leave() {
        if (model.correctionChanged) leaving = true
        else {
            model.discardCorrection()
            model.back()
        }
    }
    FrontBackHandler(enabled = pad.target != null) { pad.close() }
    FrontBackHandler(enabled = pad.target == null) { leave() }
    val start = draft.pastDate?.let { clean.core.parseStrongDate(it) }
    val seconds = draft.pastSeconds ?: 0L
    val timesOk = start != null && seconds > 0

    fun save() {
        pad.close()
        if (model.saveCorrection()) {
            model.back()
            model.message = "Workout corrected"
        } else model.message = if (model.correctionClashes()) "A workout already starts at that time" else if (!timesOk) "The end must be after the start" else "No set holds its values, so there is nothing to save"
    }

    /** A card changed (or was removed, when [changed] is null); a set or an exercise taken away can be put back for a few seconds. */
    fun blockChanged(index: Int, block: DraftBlock, changed: DraftBlock?) {
        val current = slot.draft ?: return
        val blocks = current.blocks.toMutableList()
        if (changed == null) blocks.removeAt(index) else blocks[index] = changed
        if (changed == null) offerUndo("Exercise removed") { slot.put(current) }
        else if (changed.items.count { it is DraftSet } < block.items.count { it is DraftSet }) offerUndo("Set removed") { slot.put(current) }
        slot.put(current.copy(blocks = blocks))
    }

    val list = rememberLazyListState()
    // Round 63 (WO-23): a tap on one set of the workout's page opens here at that set, the pad on its weight, so one wrong number is a tap and a key away.
    LaunchedEffect(Unit) {
        val at = model.correctionFocus ?: return@LaunchedEffect
        model.correctionFocus = null
        val card = keysNow.getOrNull(at.first) ?: return@LaunchedEffect
        list.scrollToItem(at.first + 1)
        pad.focus(card, at.second, false)
    }
    val motion = LocalMotion.current
    val cards = rememberCardDrag(list, draft.blocks.size, { pad.height.toFloat() }) { i, by -> model.moveExercise(i, by, slot) }
    val listRoom = remember(density) {
        object : PaddingValues {
            override fun calculateLeftPadding(layoutDirection: androidx.compose.ui.unit.LayoutDirection) = 0.dp
            override fun calculateRightPadding(layoutDirection: androidx.compose.ui.unit.LayoutDirection) = 0.dp
            override fun calculateTopPadding() = with(density) { cards.roomTop().toDp() }
            override fun calculateBottomPadding() = with(density) { cards.roomBottom().toDp() }
        }
    }
    // A swipe that would tick a set does nothing here; one that removes still removes.
    val feel = Feel(if (LocalMotion.current) "light" else "off")
    CompositionLocalProvider(LocalFeel provides feel, LocalDraftSlot provides slot, LocalPad provides pad) {
        Scaffold(
            modifier = Modifier.closePadOnTap(pad).imePadding(), containerColor = pageGround(),
            topBar = {
                // The page's own bar, as every page has; Back asks first when something was changed.
                androidx.compose.runtime.CompositionLocalProvider(LocalPageBackdrop provides null) { BackBar("Correct workout", ::leave) }
            },
            bottomBar = {
                AnimatedVisibility(pad.target != null, enter = Motion.appear(LocalMotion.current), exit = Motion.vanish(LocalMotion.current)) {
                    val rpeOn = model.flag("workout.rpe")
                    val rpeNow = pad.target?.let { t -> (draft.blocks.getOrNull(keys.indexOf(t.card))?.items?.getOrNull(t.item) as? DraftSet)?.rpe }.orEmpty()
                    Box(Modifier.onGloballyPositioned { pad.bounds = it.boundsInWindow() }) {
                        Keypad(pad.meta, if (rpeOn) rpeNow else null, model.effortRir, actions::key, { value -> actions.set { it.copy(rpe = value) } }, actions::next, onHide = pad::close)
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = listRoom) {
                    item { CorrectHeader(model, draft) }
                    itemsIndexed(draft.blocks, key = { i, _ -> keys[i] }) { index, block ->
                        val last = draft.blocks.lastIndex
                        val collapsed = cards.dragging() != null
                        val lifted = cards.dragging() == index
                        val held = cards.held() == index
                        val reorder = remember(index, last, collapsed, lifted, held) {
                            Reorder(
                                collapsed = collapsed, lifted = lifted, held = held, canUp = index > 0, canDown = index < last, move = { model.moveExercise(index, it, slot) },
                                start = { grab -> cards.start(index, grab) }, drag = cards.drag, end = cards.end, offset = cards.offset,
                                next = false, superset = { model.toggleSuperset(index, slot) },
                            )
                        }
                        val glide = if (motion && !held) Modifier.animateItem(placementSpec = Motion.part()) else Modifier
                        BlockCard(model, workouts, block, reorder, keys[index], pad, glide, onSwitch = { model.switchVariation(index, it, slot) }, onUndo = offerUndo) { changed -> blockChanged(index, block, changed) }
                    }
                    item { Spacer(Modifier.height(120.dp)) }
                }
                // The page's options float over the list, so they are at hand however long the workout is. The number pad takes their place.
                if (pad.target == null && cards.dragging() == null) Row(
                    Modifier.align(Alignment.BottomCenter).padding(Space.l).glass(cardShape()).padding(Space.s).testTag("correct options"),
                    horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuietButton("Add exercise", { picking = true })
                    MainButton("Save", ::save, enabled = timesOk)
                }
            }
        }
    }
    if (picking) ExercisePicker(
        model, workouts, onPick = { model.addExercise(it, slot); picking = false }, onDismiss = { picking = false },
        onPickMany = { names -> names.forEach { model.addExercise(it, slot) }; picking = false },
        title = "Add exercise",
    )
    if (leaving) Confirm("Discard changes?", "The workout stays as it was saved.", "Discard", {
        model.discardCorrection()
        model.back()
    }, danger = true) { leaving = false }
}

/** The Correct page's top: the name and note, the start and end (the phone's pickers) and the time between them. */
@Composable
private fun CorrectHeader(model: AppModel, draft: Draft) {
    val platform = LocalPlatform.current
    val start = draft.pastDate?.let { clean.core.parseStrongDate(it) }
    val seconds = draft.pastSeconds ?: 0L
    val end = start?.plusSeconds(seconds)
    fun put(newStart: LocalDateTime, newEnd: LocalDateTime) = model.putCorrection(
        draft.copy(pastDate = clean.core.STRONG_DATE_FORMAT.format(newStart), pastSeconds = Duration.between(newStart, newEnd).seconds),
    )
    Column(Modifier.padding(horizontal = Space.l, vertical = Space.s)) {
        BasicTextField(
            value = draft.name,
            onValueChange = { model.putCorrection(draft.copy(name = it)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        )
        NoteLine(draft.note, { model.putCorrection(draft.copy(note = it)) }) {
            TagLine(model, draft.tag) { model.putCorrection(draft.copy(tag = it)) }
            GymLine(model, draft.gym, live = false, Modifier.padding(start = Space.l)) { model.putCorrection(model.correction?.copy(gym = it)) }
        }
        if (start != null && end != null) {
            // Moving the start keeps the end where it is, so the length follows; moving the end changes only the length.
            LabelValue("Start", prettyDate(clean.core.STRONG_DATE_FORMAT.format(start))) { platform.pickDateTime(start) { put(it, end) } }
            LabelValue("End", prettyDate(clean.core.STRONG_DATE_FORMAT.format(end))) { platform.pickDateTime(end) { put(start, it) } }
            if (seconds > 0) LabelValue("Duration", duration(seconds))
            else Text("The end must be after the start.", Modifier.padding(vertical = Space.xs), style = MaterialTheme.typography.bodySmall, color = LocalCleanColors.current.danger)
        }
    }
}

/** What a hardware key types into the number pad: a digit, the point (comma too) or Backspace as the pad's own key names; null for any other key. */
fun padKeyOf(key: Key): String? = when (key) {
    Key.Zero, Key.NumPad0 -> "0"
    Key.One, Key.NumPad1 -> "1"
    Key.Two, Key.NumPad2 -> "2"
    Key.Three, Key.NumPad3 -> "3"
    Key.Four, Key.NumPad4 -> "4"
    Key.Five, Key.NumPad5 -> "5"
    Key.Six, Key.NumPad6 -> "6"
    Key.Seven, Key.NumPad7 -> "7"
    Key.Eight, Key.NumPad8 -> "8"
    Key.Nine, Key.NumPad9 -> "9"
    Key.Period, Key.NumPadDot, Key.Comma, Key.NumPadComma -> "."
    Key.Backspace -> "back"
    else -> null
}

/**
 * The tour's practice workout (rules in docs/design.md, "Round 45"): the workout page as it looks with one exercise under way, drawn from the page's own
 * pieces (its top bar, [SetRow], [RestBar]) over made-up values held here and nowhere else. It is not a workout: no draft, nothing written, no rest
 * alarm, notice or widget; the tour's layer over it takes every touch. From [TOUR_REST_STEP] on, its first set is ticked and a short rest runs.
 * The parts the tour lights register themselves with `Modifier.tourTarget`.
 */
@Composable
fun TourWorkout(model: AppModel, step: Int, modifier: Modifier = Modifier, contentAlpha: () -> Float = { 1f }) {
    val profile by model.profile.collectAsState()
    val unit = profile?.unit ?: "kg"
    val lb = unit == "lb"
    val weight = if (lb) "135" else "60"
    val before = if (lb) "130" else "57.5"
    val ticked = step >= clean.core.TOUR_REST_STEP
    // Made up for the tour: one exercise, three sets, the first one typed in.
    val sets = listOf(DraftSet(weight = weight, reps = "8", done = ticked), DraftSet(), DraftSet())
    val started = remember { currentMillis() - 12 * 60_000L }
    // A short rest from the tick, counted here: the app's own rest (and its alarm and notice) is never started.
    val restSeconds = 90
    val restEnd = remember(ticked) { if (ticked) currentMillis() + restSeconds * 1000L else null }
    val kept = remember(restEnd) { longArrayOf(restEnd ?: 0L, restSeconds.toLong()) }
    val now = nowMillis()
    val motion = LocalMotion.current
    CompositionLocalProvider(LocalFeel provides Feel(tick = "off"), LocalSolidGlass provides true) {
    Box(modifier.fillMaxSize().background(pageGround())) {
        Column(Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha() }.statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {}) { Icon(CleanIcons.ChevronDown, "Minimise workout") }
                val rest = restEnd?.let { (it - now) / 1000 }?.takeIf { it > 0 }
                if (rest != null) Text(
                    "Rest ${clock(rest)}", Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                ) else Spacer(Modifier.weight(1f))
                QuietButton("Focus", {}, Modifier.padding(end = Space.s), contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s))
                MainButton("Finish", {}, Modifier.padding(end = Space.s).tourTarget(model, clean.core.TourTarget.FINISH), contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s))
            }
            if (restEnd != null) {
                var lineWidth by remember { mutableStateOf(0) }
                val left = rememberRestLeft(restEnd, restSeconds * 1000L, now, lineWidth, motion)
                val bar = MaterialTheme.colorScheme.primary
                Box(Modifier.fillMaxWidth().height(3.dp).onSizeChanged { lineWidth = it.width }.background(MaterialTheme.colorScheme.surfaceVariant).drawBehind { drawRect(bar, size = androidx.compose.ui.geometry.Size(size.width * left.value, size.height)) })
            }
            Column(Modifier.padding(horizontal = Space.l, vertical = Space.s)) {
                Text("Practice workout", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(clock((now - started) / 1000), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.fillMaxWidth().padding(vertical = Space.s)) {
                Text("Bench Press (Barbell)", Modifier.padding(start = Space.l, end = Space.xs).heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.padding(start = Space.s, end = Space.m, top = Space.s, bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                    Caption("Set", Modifier.width(44.dp), TextAlign.Center)
                    Caption("Previous", Modifier.weight(1f), TextAlign.Center)
                    Caption(unit, Modifier.width(84.dp), TextAlign.Center)
                    Caption("reps", Modifier.width(84.dp), TextAlign.Center)
                    Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) { Icon(CleanIcons.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                val current = sets.indexOfFirst { !it.done }
                sets.forEachIndexed { i, set ->
                    SetRow(
                        set = set, label = "${i + 1}", spoken = "Set ${i + 1}", unit = unit, loadType = LoadType.NORMAL, rir = model.effortRir,
                        previous = AnnotatedString("$before $unit × 8"), aimed = false, hintWeight = weight, hintReps = "8",
                        // The first set beats last time's weight, so once ticked it shows the plaque, as a real one would.
                        record = if (i == 0 && set.done) setOf(PrKind.WEIGHT) else emptySet(),
                        beatsBest = false, bounds = Modifier, current = i == current, arrival = 0, items = sets, focus = 0,
                        onFocus = {}, variations = emptyList(), onVariation = {}, onPlates = null, onPrevious = null, onTimer = null, timerRunning = false,
                        onRecord = {}, onChange = {}, onTick = {},
                        fieldsMark = if (i == 0) Modifier.tourTarget(model, clean.core.TourTarget.SET_FIELDS) else Modifier,
                        tickMark = if (i == 0) Modifier.tourTarget(model, clean.core.TourTarget.SET_TICK) else Modifier,
                    )
                }
                QuietButton("Add set", {}, Modifier.padding(horizontal = Space.l, vertical = Space.xs).fillMaxWidth())
            }
        }
        // The rest bar, as the workout floats it over the page's foot.
        AnimatedVisibility(restEnd != null, Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = contentAlpha() }.navigationBarsPadding(), enter = Motion.appear(motion), exit = Motion.vanish(motion)) {
            RestBar(kept, NextSet("Bench Press (Barbell)", 2, null), motion, {}, {}, {}, {}, mark = Modifier.tourTarget(model, clean.core.TourTarget.REST))
        }
    }
    }
}
