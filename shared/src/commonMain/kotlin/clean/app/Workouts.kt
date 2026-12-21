package clean.app

import clean.core.time.*
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.lazy.rememberLazyListState
import clean.app.platform.LocalPlatform
import clean.core.setLabels
import clean.core.numbered
import clean.core.exportText
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import clean.core.Block
import clean.core.sideOneRms
import clean.core.progressOf
import clean.app.ui.theme.cardCorner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.LocalTextStyle
import clean.core.Round
import clean.core.imbalanceOf
import clean.core.caption
import clean.core.recordCount
import clean.core.halfLetter
import clean.core.roundKind
import clean.core.roundLabels
import clean.core.shortNumber
import clean.core.sidesOf
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import clean.core.Muscle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import clean.core.LoadType
import clean.core.NoteItem
import clean.core.Side
import clean.core.isSidesMarker
import clean.core.PrKind
import clean.core.OneRm
import clean.core.estimate1Rm
import clean.core.realLoad
import clean.core.RestItem
import clean.core.SetItem
import clean.core.SetType
import clean.core.Workout
import clean.core.volumeOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private val MONTH = LocalePattern("MMMM yyyy")
private val SHORT = LocalePattern("EEE d MMM, HH:mm")
private val LONG = LocalePattern("EEEE, d MMMM yyyy 'at' HH:mm")

/** Audit UX-60: the stored note that History's "Hold a workout for a peek" line has been shown. */
const val HOLD_HINT_KEY = "hint.hold-peek"

@Composable
fun HistoryScreen(model: AppModel) {
    val workouts by model.allWorkouts.collectAsState()
    val prs by model.prs.collectAsState()
    // Read here so the cards redraw when a setting or the bodyweight changes.
    val settings by model.settings.collectAsState()
    val bodyweight by model.bodyweights.collectAsState()
    // Each card's volume and estimated 1RMs, worked out off the main thread (a card whose figures are not there yet works them out itself).
    val figures by model.workoutFigures.collectAsState()
    val search = rememberSearchOpener()
    val searchScope = rememberCoroutineScope()
    val query = search.query
    // The tag chips (only there when some workout has a tag) narrow the list to one tag; a tag nobody has any more filters nothing.
    val tags by model.tagsInUse.collectAsState()
    val tagOf by model.workoutTags.collectAsState()
    var tagPicked by rememberSaveable { mutableStateOf<String?>(null) }
    val tagFilter = tagPicked?.takeIf { it in tags }
    // Round 55: and the gym chips (only there with more than one gym) to one gym (Round 57: a workout with no gym named is at none).
    val gymsOn = model.flag(GYMS_KEY)
    val gymsInUse by model.gymsInUse.collectAsState()
    val gyms = if (gymsOn) gymsInUse else emptyList()
    val gymOf by model.workoutGyms.collectAsState()
    val mainGym by model.mainGym.collectAsState()
    var gymPicked by rememberSaveable { mutableStateOf<String?>(null) }
    val gymFilter = gymPicked?.takeIf { it in gyms }
    val listed = remember(workouts, tagOf, tagFilter, gymOf, gymFilter, mainGym) {
        workouts.filter { w -> (tagFilter == null || tagOf[w.date] == tagFilter) && (gymFilter == null || gymOf[w.date] == gymFilter) }
    }
    // A workout matches by its name, by any exercise in it, or by a note (on an exercise or on the workout). The searchable text is
    // built once per change of the history, off the main thread; the stored text is not changed, only lower-cased on a copy.
    // SP-9: only once the search box is open or has text, not each time the page opens or the list changes.
    val searching = search.open || query.isNotBlank()
    val searchable by produceState(emptyList<Searchable>(), listed, searching) { value = if (searching) withContext(Dispatchers.Default) { listed.map(::Searchable) } else emptyList() }
    // Matched off the main thread, the query read once per keystroke; a newer keystroke cancels the older search.
    val found by produceState<List<Pair<Workout, String?>>?>(null, searchable, query) {
        val q = query.trim()
        value = if (q.isEmpty()) null else withContext(Dispatchers.Default) {
            val search = clean.core.SearchQuery(q)
            searchable.mapNotNull { ensureActive(); it.match(q, search) }
        }
    }
    val shown = found?.map { it.first } ?: listed
    // Where a workout matched only through a note, a line of the note with the match.
    val snippets = remember(found) { found?.mapNotNull { (w, snippet) -> snippet?.let { w.date to it } }?.toMap().orEmpty() }
    val byMonth = remember(shown) { shown.reversed().groupBy { it.day.take(7) } }
    // Audit UX-60: the hold hint shows on the first visit only (the visit is remembered as soon as the page is up, the hint stays until it is left).
    val showHoldHint = remember { model.options.value[HOLD_HINT_KEY] == null } && found == null
    LaunchedEffect(Unit) { if (model.options.value[HOLD_HINT_KEY] == null && workouts.isNotEmpty()) model.setOption(HOLD_HINT_KEY, "yes") }
    // The first cards of the list rise into place when the page opens (Roll.kt).
    val rank = remember(shown) { shown.reversed().withIndex().associate { it.value.date to it.index } }
    val actions: @Composable () -> Unit = {
        IconButton(onClick = { searchScope.launch { search.openAndFocus() } }) { Icon(CleanIcons.Search, "Search history") }
        IconButton(onClick = { model.open(Screen.Calendar()) }) { Icon(CleanIcons.Calendar, "Calendar") }
    }
    val listState = rememberLazyListState()
    DisposableEffect(listState) {
        model.historyList = listState
        onDispose { if (model.historyList === listState) model.historyList = null }
    }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("History", model::back, actions) }) { padding ->
    val pull = rememberPullToSearch(listState, search, enabled = !search.open)
    Column(Modifier.padding(padding).fillMaxSize()) {
    SearchBox(search, "Workout, exercise or note", Modifier.padding(horizontal = Space.l, vertical = Space.xs))
    Box(Modifier.weight(1f).fillMaxWidth()) {
    PullHint(pull, Modifier.align(Alignment.TopCenter))
    LazyColumn(Modifier.fillMaxSize().pulled(pull), listState) {
        if (tags.isNotEmpty()) item(key = "tags") { TagFilter(tags, tagFilter) { tagPicked = it } }
        if (gyms.size > 1) item(key = "gyms") { GymFilter(gyms, gymFilter) { gymPicked = it } }
        if (search.open && query.isNotBlank() && shown.isEmpty()) item {
            // E-9: a tag or gym chip narrows the search, so the line says so and offers the way out.
            val narrowed = tagFilter ?: gymFilter
            if (narrowed == null) EmptyState("Nothing matches", "No workout, exercise or note has that.")
            else EmptyState("Nothing matches in “$narrowed” workouts", "The search looks only at the workouts that chip shows.", "Search all workouts", { tagPicked = null; gymPicked = null })
        }
        if (workouts.isEmpty()) item { EmptyPreview("Finished workouts appear here, newest first.", "Start a workout", { model.stack.clear(); model.openWorkoutSheet() }, Modifier.padding(Space.l)) { PreviewSamples.Rows(96.dp) } }
        for ((month, list) in byMonth) {
            item(key = month, contentType = "month") {
                Row(Modifier.fillMaxWidth().onPressStart { model.warm(Screen.Month(month)) }.clickable { model.open(Screen.Month(month)) }.padding(start = Space.l, end = Space.l, top = Space.l, bottom = Space.xxs), horizontalArrangement = Arrangement.SpaceBetween) {
                    Caption(LocalDate.parse("$month-01").format(MONTH))
                    Text(plural(list.size, "workout"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(list, key = { it.date }, contentType = { "workout" }) { workout ->
                // settings and bodyweight are keys only so the volume is worked out again when they change.
                val made = figures[workout.date]
                val volume = made?.volume ?: remember(workout, settings, bodyweight) { volumeOf(workout, model::loadOf) }
                // The card opens its workout's page as a container that grows out of it (a page card, see [LocalCardKey]).
                androidx.compose.runtime.CompositionLocalProvider(LocalCardKey provides "page:history:${workout.date}") {
                    Box(Modifier.settleIn(rank[workout.date] ?: Motion.SETTLE_ROWS)) { WorkoutCard(workout, model, volume, recordCount(workout, prs[workout.date].orEmpty()), snippets[workout.date], made) }
                }
            }
            // Audit UX-60: said once, under the newest card, because nothing on the page shows that a held card opens a peek.
            if (showHoldHint && month == byMonth.keys.first()) item(key = "hold-hint") {
                Text("Hold a workout for a peek", Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.xs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        // The end of the list: where it all began.
        if (found == null && workouts.isNotEmpty()) item {
            val first = remember(workouts, model.today) { prettyDay(workouts.first().day.let(LocalDate::parse)) }
            Text("Your first workout, $first", Modifier.fillMaxWidth().padding(top = Space.l), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        item { Spacer(Modifier.height(Space.xxl)) }
    }
    if (LocalPageCard.current == "progress:history") RowsBelow(listState, workouts)
    }
    }
    }
}

/**
 * The page's half of the History card's rows that travel below the bottom of the screen while the card opens (the rows whose cards are
 * further down the list than is laid out): each row of the card has a place here, one card's height and gap further on than the one
 * before it, starting under the last card that is laid out, and the row moves there as the container grows (and back up on Back).
 * Empty boxes: they only say where. The rows whose cards are on the screen are matched through their own texts and badges.
 */
@Composable
private fun RowsBelow(state: androidx.compose.foundation.lazy.LazyListState, workouts: List<Workout>) {
    val texts = LocalMorphTexts.current ?: return
    val prefix = "progress:history/row:name/"
    val dates = texts.keys.filter { it.startsWith(prefix) && it.endsWith("/card") }.map { it.removePrefix(prefix).removeSuffix("/card") }
    val order = remember(workouts) { workouts.asReversed().withIndex().associate { it.value.date to it.index } }
    for (date in dates) Box(
        Modifier.layout { measurable, constraints ->
            fun at(key: Any) = (key as? String)?.let { order[it] }
            val seen = state.layoutInfo.visibleItemsInfo.filter { at(it.key) != null }
            val last = seen.maxByOrNull { at(it.key)!! }
            val step = last?.size ?: 96.dp.roundToPx()
            val further = ((order[date] ?: 0) - (last?.let { at(it.key)!! } ?: -1)).coerceAtLeast(1)
            val margin = Space.m.roundToPx()
            val body = measurable.measure(androidx.compose.ui.unit.Constraints.fixed((constraints.maxWidth - 2 * margin).coerceAtLeast(0), 24.dp.roundToPx()))
            layout(body.width, body.height) { body.place(margin, (last?.let { it.offset + it.size } ?: 0) + (further - 1) * step) }
        }.morphs("row:out", date, late = true),
    )
}

/** How many [Searchable]s History has made in all: read by the tests (SP-9: none until the search is opened). */
var searchablesBuilt = 0
    private set

/**
 * What History's search looks in for one workout, lower-cased once: the names, and each note with its original text kept
 * for the snippet. [match] gives the workout and, when only a note matched, a line of that note around the match.
 */
private class Searchable(val workout: Workout) {
    init { searchablesBuilt++ }
    // The workout's and exercises' names, found as the exercise search finds them (any word order, shorthand, small slips).
    private val names = (listOf(workout.name) + workout.blocks.map { it.exercise }).distinct().map { clean.core.SearchTarget(it) }
    private val notes = (workout.blocks.flatMap { b -> b.notes.map { it.text } } + workout.notes)
        .filter { it.isNotBlank() }.map { it to it.lowercase() }

    fun match(query: String, search: clean.core.SearchQuery): Pair<Workout, String?>? {
        val q = query.lowercase()
        if (names.any { search.rank(it) != null }) return workout to null
        val (text, _) = notes.firstOrNull { q in it.second } ?: return null
        // A line of the note around the match, on one line.
        val at = text.indexOf(query, ignoreCase = true).coerceAtLeast(0)
        val from = (at - 24).coerceAtLeast(0)
        val to = (at + query.length + 40).coerceAtMost(text.length)
        val line = text.substring(from, to).replace('\n', ' ')
        return workout to (if (from > 0) "…" else "") + line + (if (to < text.length) "…" else "")
    }
}

/**
 * Round 56 (the user's pick): a set's figures as text; holding them shows the set's weight ([kg], as stored) in the other unit above the finger,
 * "100 kg = 220.5 lb", and letting go hides it. Nothing is switched or stored. A tap goes on to whatever is under it, as before.
 */
@Composable
fun SetValuesText(text: String, kg: Double?, unit: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium, marked: Boolean = false) {
    val peek: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = kg?.takeIf { it > 0.0 }?.let { w ->
        val other = if (unit == "lb") "kg" else "lb"
        ({ Text("${showWeight(w, unit)} $unit = ${showWeight(w, other)} $other", fontWeight = FontWeight.Bold) })
    }
    // [marked]: the weight was logged in the other unit than the profile's, so its unit word is muted and slanted.
    HoldPeekBox("unit peek", peek, modifier) { Text(markUnit(text, unit, marked), style = style) }
}

/** `1 PR`, `3 PRs + 1 side`: a left and right workout's count can end in a half, which is one side of a round (B3, UX-20), never "3.5". */
fun prsText(count: Double): String {
    val whole = kotlin.math.floor(count)
    val side = count - whole >= 0.5
    val prs = "${shortNumber(whole)} ${if (whole == 1.0) "PR" else "PRs"}"
    return when {
        !side -> prs
        whole == 0.0 -> "1 side"
        else -> "$prs + 1 side"
    }
}

/** The least width of each of the two estimated-1RM columns on a History card. */
private val SIDE_COLUMN = 44.dp

/**
 * 2026-12-09 (audit R-1): the width of the estimated-1RM columns: [SIDE_COLUMN], or wider when a figure or the head does not fit in it at the
 * text size in use, so a figure like "113.3" is never broken or cut (one width for the whole card keeps the columns lined up).
 */
@Composable
private fun sideColumnWidth(figures: List<String>, head: String): Dp {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = LocalTextStyle.current
    val headStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
    val density = androidx.compose.ui.platform.LocalDensity.current
    return remember(figures, head, style, headStyle, density) {
        val widest = maxOf(
            figures.maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 0,
            measurer.measure(head.uppercase(), headStyle, maxLines = 1, softWrap = false).size.width,
        )
        maxOf(SIDE_COLUMN, with(density) { widest.toDp() } + 2.dp)
    }
}

/**
 * A workout's one-line note: a quiet "Add note" that becomes the note, and a tap edits it in a single-line field
 * (so no newline can be typed). [onValueChange] sees every keystroke; [onDone] is called once when the field is left.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteLine(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, onDone: () -> Unit = {}, trailing: @Composable () -> Unit = {}) {
    var editing by remember { mutableStateOf(false) }
    if (!editing) {
        // [trailing] (the tag and the gym) shares the line while the note is not being typed, so the quiet lines are one row.
        // 2026-12-09 (audit R-4): a flow, with the note first: when they do not all fit, the tag and the gym move to a second line, so a long tag
        // or a gym never squeezes the note (and its tap target) to nothing.
        FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            Text(
                value.ifEmpty { "Add note" },
                Modifier.clickable(onClickLabel = if (value.isEmpty()) "Add a workout note" else "Edit the workout note") { editing = true }.minTouch().wrapContentHeight(Alignment.CenterVertically),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = if (value.isEmpty()) FontStyle.Italic else FontStyle.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            trailing()
        }
    } else {
        val focus = remember { FocusRequester() }
        var had by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { focus.requestFocus() }
        CleanTextField(
            value, onValueChange, modifier.fillMaxWidth().focusRequester(focus).onFocusChanged {
                if (it.isFocused) had = true else if (had) { editing = false; onDone() }
            },
            placeholder = { Text("Workout note") }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { editing = false; onDone() }),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutCard(workout: Workout, model: AppModel, volume: Double, records: Double, snippet: String? = null, figures: AppModel.WorkoutFigures? = null) {
    val rule by model.oneRm.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    // A left and right exercise shows its two sides' estimated 1RM in two narrow columns; their heads show only when the card has one.
    val hasPaired = workout.blocks.any { it.paired && it.workingCount > 0.0 }
    // Every other exercise shows its best estimated 1RM by the chosen formula (2026-11-02, the user's words: "the 1RM should show up in
    // the history of workouts"): in a column of its own, or under R 1RM when the card also has a left and right exercise.
    val estimates = figures?.estimates ?: remember(workout, rule, bodyweights) {
        workout.blocks.map { b ->
            if (b.paired) null else progressOf(listOf(clean.core.Session(workout.date, b.sets)), rule.shown(), model.loadTypeOf(b.exercise), bodyweights::at).firstOrNull()?.estimated1Rm
        }
    }
    val hasOneRm = estimates.any { it != null }
    // A left and right exercise's two sides, worked out once for the card so the columns can be sized to their widest figure.
    val sidesOf = remember(workout, rule, bodyweights, figures) {
        workout.blocks.mapIndexed { at, b ->
            if (!b.paired || b.workingCount == 0.0) null
            else figures?.sides?.getOrNull(at) ?: sideOneRms(workout.date, b, rule.shown(), model.loadTypeOf(b.exercise), bodyweights::at)
        }
    }
    val sideTexts = workout.blocks.mapIndexedNotNull { at, b ->
        if (b.workingCount == 0.0) null
        else if (b.paired) sidesOf[at]?.toList()?.map { kg -> if (kg == null) NONE else showWeight(kg, model.shownUnitOf(b.exercise)) }
        else listOf(estimates[at]?.let { showEstimate(it, model.shownUnitOf(b.exercise)) } ?: NONE)
    }.flatten()
    val sideWidth = sideColumnWidth(sideTexts, if (hasPaired) "L 1RM" else "1RM")
    // The cards whose rows travel to these: Progress's History card, or Home's Recent workouts card (name and date only, it has no PR count).
    val fromRow = LocalPageCard.current.let { it == "progress:history" || it == "home:recentworkouts" }
    // On the History page the card is also a page card (its own key): while the change to its workout's page runs, its name is the card's
    // title; at all other times it stays what the History card's rows travel to, ready for Back to that card.
    val pageCard = LocalCardKey.current?.takeIf { isPageKey(it) }
    val rowsMoving = LocalMorphing.current
    // A row's side of the History card's change has no card key of its own, whatever card the page's card is.
    @Composable fun asRow(content: @Composable () -> Unit) {
        if (pageCard != null) androidx.compose.runtime.CompositionLocalProvider(LocalCardKey provides null) { content() } else content()
    }
    // What the card's rows travel to is also what the card travels to its page with: both are composed, laid out and registered all the time (a text that is
    // new at the moment of the tap has no place to start from for a frame or two, and is missing), and one is drawn, the row's while the rows move.
    @Composable fun RowOrCard(modifier: Modifier, row: @Composable () -> Unit, card: @Composable () -> Unit) {
        if (!fromRow) { Box(modifier) { card() }; return }
        if (pageCard == null) { Box(modifier) { row() }; return }
        Box(modifier) {
            Box(Modifier.graphicsLayer { alpha = if (rowsMoving()) 0f else 1f }) { card() }
            Box(Modifier.matchParentSize().clearAndSetSemantics { }.graphicsLayer { alpha = if (rowsMoving()) 1f else 0f }) { asRow { row() } }
        }
    }
    // Round 53: the workout's page starts its work as the finger lands.
    Section("", Modifier.onPressStart { model.warm(Screen.WorkoutDetail(workout.date)) }, onClick = { model.open(Screen.WorkoutDetail(workout.date)) }, spacing = Space.s, inner = Space.m, outer = Space.xs, hold = workoutHold(model, workout)) {
        Column {
            // Nothing inside the card takes a tap of its own: the lines are too small to aim at, so the whole card opens the workout.
            ProgramStripe(model, workout)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                // On the History page opened from Progress's History card, the name, the PR badge and the date are what that card's rows travel to.
                val title = androidx.compose.ui.text.AnnotatedString(shownName(workout.name))
                RowOrCard(
                    Modifier.weight(1f),
                    row = { MorphText(title, "row:name", Modifier.fillMaxWidth(), onPage = true, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, id = workout.date) },
                    card = { MorphText(title, "title", Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                )
                // Going to its workout's page, the PR count travels to the page's PR figure.
                if (records > 0) RowOrCard(Modifier, row = { Badge(prsText(records), Modifier.morphs("row:prs", workout.date)) }, card = { Badge(prsText(records), role = "prs") })
                // Program PRs (2026-12-10): the count above stays overall-only; a workout of the running era with program PRs that are no overall ones says so, quietly, outlined.
                val overallPrs by model.prs.collectAsState()
                val programPrs by model.programPrs.collectAsState()
                val programOnly = remember(workout, overallPrs, programPrs) { programPrs.kinds[workout.date]?.let { clean.core.programOnlyCount(workout, overallPrs[workout.date].orEmpty(), it) } ?: 0.0 }
                if (programOnly > 0) ProgramBadge("${shortNumber(programOnly)} program PR${if (programOnly == 1.0) "" else "s"}", combined = false, Modifier.semantics { contentDescription = "${shortNumber(programOnly)} program ${if (programOnly == 1.0) "PR" else "PRs"}" })
            }
            val day = parseDate(workout.date)?.format(SHORT) ?: workout.date
            // The date, the duration and the volume are each a text that travels (to the page's date line and its bar of totals): the date to its
            // place on the History card when it comes from a row of Progress's History card, on to the workout's page otherwise.
            val small = MaterialTheme.typography.bodySmall
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            val dot = "  ·  "
            // 2026-12-09 (audit R-6): each piece stays whole (no soft wrap) and a piece that does not fit goes to a second line with its dot, so the
            // volume is never broken at its unit or cut when the text is large or the figure long.
            FlowRow {
                val dayText = androidx.compose.ui.text.AnnotatedString(day)
                // Progress's History card's rows do not carry their date here (it fades out and in in place, Round 21); Home's Recent workouts rows still do.
                val dateTravels = LocalPageCard.current != "progress:history"
                RowOrCard(
                    Modifier,
                    row = { if (dateTravels) MorphText(dayText, "row:date", onPage = true, style = small, color = quiet, maxLines = 1, softWrap = false, id = workout.date) else MorphText(dayText, "date", style = small, color = quiet, maxLines = 1, softWrap = false) },
                    card = { MorphText(dayText, "date", style = small, color = quiet, maxLines = 1, softWrap = false) },
                )
                Row {
                    Text(dot, style = small, color = quiet, maxLines = 1, softWrap = false)
                    MorphText(androidx.compose.ui.text.AnnotatedString(duration(workout.durationSeconds)), "duration", style = small, color = quiet, maxLines = 1, softWrap = false)
                }
                Row {
                    Text(dot, style = small, color = quiet, maxLines = 1, softWrap = false)
                    MorphText(androidx.compose.ui.text.AnnotatedString(model.volume(volume)), "volume", style = small, color = quiet, maxLines = 1, softWrap = false)
                }
            }
            if (workout.notes.isNotEmpty()) Text(workout.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Round 55: a workout away from the main gym says where, in its own colour.
            val gymOf by model.workoutGyms.collectAsState()
            val mainGym by model.mainGym.collectAsState()
            if (model.flag(GYMS_KEY)) AwayGym(gymOf[workout.date], mainGym)
            if (snippet != null) Text(snippet, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column {
            Row {
                Caption("Sets", Modifier.weight(2.5f))
                if (hasPaired) {
                    Caption("L 1RM", Modifier.width(sideWidth), TextAlign.End)
                    Caption("R 1RM", Modifier.width(sideWidth), TextAlign.End)
                } else if (hasOneRm) Caption("1RM", Modifier.width(sideWidth), TextAlign.End)
            }
            Spacer(Modifier.height(Space.xs))
            for ((at, block) in workout.blocks.withIndex()) {
                // A round of a left and right exercise is one set.
                val working = block.workingCount
                if (working == 0.0) continue
                if (block.paired) {
                    val unit = model.shownUnitOf(block.exercise)
                    val (left, right) = sidesOf[at] ?: (null to null)
                    fun shown(kg: Double?) = if (kg == null) NONE else showWeight(kg, unit)
                    fun said(side: String, kg: Double?) = if (kg == null) "$side no estimate" else "$side ${showWeight(kg, unit)} ${if (unit == "lb") "pounds" else "kilograms"}"
                    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "${shortNumber(working)} × ${block.exercise}. Estimated 1RM: ${said("left", left)}, ${said("right", right)}" }) {
                        ExerciseLine(working, block.exercise, at, Modifier.weight(2.5f).padding(end = Space.s))
                        for (kg in listOf(left, right)) Text(shown(kg), Modifier.width(sideWidth), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, maxLines = 1, softWrap = false, style = LocalTextStyle.current)
                    }
                } else Row {
                    ExerciseLine(working, block.exercise, at, Modifier.weight(1f).padding(end = Space.s))
                    if (hasPaired) Spacer(Modifier.width(sideWidth))
                    // The best estimate is the figure the workout's page shows on that exercise's best set.
                    if (hasPaired || hasOneRm) MorphText(
                        androidx.compose.ui.text.AnnotatedString(estimates[at]?.let { showEstimate(it, model.shownUnitOf(block.exercise)) } ?: if (hasPaired) "" else NONE), "est", Modifier.width(sideWidth),
                        style = LocalTextStyle.current, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, maxLines = 1, softWrap = false, id = at.toString(), alignment = Alignment.CenterEnd,
                    )
                }
            }
        }
    }
}

/** One exercise of the History card's Sets column: how many sets, then its name, which travels onto the exercise's heading on the workout's page. */
@Composable
private fun ExerciseLine(working: Double, exercise: String, at: Int, modifier: Modifier) {
    Row(modifier) {
        Text("${shortNumber(working)} × ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
        MorphText(androidx.compose.ui.text.AnnotatedString(exercise), "ex", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, id = at.toString())
    }
}

/**
 * 2026-12-09 (audit R-7): the name a workout is drawn with: "Workout" when it was saved blank. Display only; the stored name stays as it is
 * (an imported " " is data and is exported unchanged).
 */
fun shownName(name: String) = name.ifBlank { "Workout" }

/** One set's estimated 1RM in kg on its real load, or null where there is none to give. */
fun estimateOf(set: SetItem, loadType: LoadType, bodyweight: Double?, rule: OneRm): Double? {
    // A warm-up is not an attempt; an estimate beside it is only noise.
    if (set.type == SetType.WARMUP) return null
    val w = set.weight ?: return null
    val r = set.reps ?: return null
    return realLoad(loadType, w, bodyweight)?.let { estimate1Rm(it, r, rule.shown(), set.rpe) }
}

/** The PRs one workout set; each opens its exercise. */
@Composable
fun PrListDialog(model: AppModel, workout: Workout, onDismiss: () -> Unit) {
    val prs by model.prs.collectAsState()
    CleanDialog(
        onDismissRequest = onDismiss,
        title = { Text("PRs") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (row in prRows(listOf(workout), prs)) PrLine(model, row) { onDismiss(); model.open(Screen.ExerciseDetail(row.exercise)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/** A workout's volume taken apart by exercise and by muscle (each exercise's volume times the muscle's share). */
@Composable
fun VolumeDialog(model: AppModel, workout: Workout, onDismiss: () -> Unit) {
    val byExercise = LinkedHashMap<String, Double>()
    for (b in workout.blocks) byExercise[b.exercise] = (byExercise[b.exercise] ?: 0.0) + volumeOf(workout.copy(blocks = listOf(b)), model::loadOf)
    val byMuscle = HashMap<Muscle, Double>()
    for ((exercise, v) in byExercise) for ((muscle, share) in model.musclesOf(exercise).shares) byMuscle[muscle] = (byMuscle[muscle] ?: 0.0) + v * share
    fun kg(v: Double) = model.volume(v)
    CleanDialog(
        onDismissRequest = onDismiss,
        title = { Text("Volume") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("By exercise", fontWeight = FontWeight.Medium)
                for ((exercise, v) in byExercise.entries.sortedByDescending { it.value }) LabelValue(exercise, kg(v)) { onDismiss(); model.open(Screen.ExerciseDetail(exercise)) }
                Text("By muscle", Modifier.padding(top = Space.s), fontWeight = FontWeight.Medium)
                for ((muscle, v) in byMuscle.entries.sortedByDescending { it.value }) LabelValue(muscle.label, kg(v)) { onDismiss(); model.open(Screen.MuscleDetail(muscle)) }
                Text("Weight times reps over every set but warm-ups. A muscle gets the whole of it where it is a main muscle, half where it supports, a quarter where its part is minor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/** The width of each of the two estimated-1RM columns at the right of a paired block's rounds. */
private val ROUND_ONE_RM = 52.dp

/** The L and R over the two columns of a paired block's rounds, and with [oneRm] over the two estimated-1RM columns at the right. */
@Composable
fun RoundHeads(oneRm: Boolean = false) {
    // The rows read themselves out in full, so a screen reader skips the heads.
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
        Spacer(Modifier.width(36.dp))
        Caption("L", Modifier.weight(1f))
        Caption("R", Modifier.weight(1f))
        if (oneRm) {
            Caption("L 1RM", Modifier.width(ROUND_ONE_RM), TextAlign.End)
            Caption("R 1RM", Modifier.width(ROUND_ONE_RM), TextAlign.End)
        }
    }
}

/**
 * One round of a paired [block], drawn as the ordinary set rows are: its [label] (number or kind letter) first, then the
 * left and the right set side by side, a half not done as a dash, and one row of PR badges under it naming the side or
 * sides that earned each kind. [kinds] is the PR kinds of the block's sets in order (what `prsOf` gives for the block).
 * With [estimate] (a set's estimated 1RM in kg) each side's estimate follows at the right in two columns, as an ordinary
 * set's 1RM does. The workout's page and the summary both draw rounds with it.
 */
@Composable
fun RoundRow(model: AppModel, block: Block, round: Round, label: String, kinds: List<Set<PrKind>>, estimate: ((SetItem) -> Double?)? = null, program: List<Set<PrKind>> = emptyList(), named: Boolean = false, onOpen: () -> Unit) {
    val unit = model.shownUnitOf(block.exercise)
    val other = model.loggedInOtherUnit(block.exercise)
    val rir = model.effortRir
    val plus = if (model.loadTypeOf(block.exercise) == LoadType.BODYWEIGHT) "+" else ""
    val weightWord = if (unit == "lb") "pounds" else "kilograms"
    fun kindsOf(set: SetItem?): Set<PrKind> = set?.let { s -> kinds.getOrNull(block.sets.indexOfFirst { it === s }) }.orEmpty()
    fun programOf(set: SetItem?): Set<PrKind> = set?.let { s -> program.getOrNull(block.sets.indexOfFirst { it === s }) }.orEmpty()
    fun shown(set: SetItem): String = (if (set.weight != null && set.reps != null) plus else "") + setValues(set, unit, rir)
    fun said(side: String, set: SetItem?): String {
        val w = set?.weight
        return when {
            set == null -> "$side not done"
            w != null && set.reps != null -> "$side ${showWeight(w, unit)} $weightWord ${set.reps} reps"
            else -> "$side ${setValues(set, unit, rir)}"
        }
    }
    // Halves of one kind are named by the round's label; halves that differ each show their own letter beside the value.
    val type = roundKind(round.left?.type, round.right?.type) ?: SetType.NORMAL
    fun kindWord(set: SetItem?) = when (set?.type) {
        SetType.WARMUP -> "warm-up"
        SetType.FAILURE -> "failure"
        SetType.DROP -> "drop"
        else -> "normal"
    }
    val differ = halfLetter(round, Side.LEFT) != null
    val name = if (differ) "Set $label, left ${kindWord(round.left)}, right ${kindWord(round.right)}" else when (type) {
        SetType.NORMAL -> "Set $label"
        SetType.WARMUP -> "Warm-up set"
        SetType.FAILURE -> "Failure set"
        SetType.DROP -> "Drop set"
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    fun saidRm(side: String, set: SetItem?): String = set?.let { estimate?.invoke(it) }?.let { ", $side estimated 1RM ${showWeight(roundHalfUp(it).toDouble(), unit)} $weightWord" } ?: ""
    // A half's own kind, beside its value, only when the round's halves differ in kind.
    @Composable
    fun RowScope.halfMark(side: Side) {
        val letter = halfLetter(round, side) ?: return
        val set = if (side == Side.LEFT) round.left else round.right
        Text(letter, Modifier.padding(end = Space.xs), style = MaterialTheme.typography.labelSmall, color = if (set == null || set.type == SetType.NORMAL) muted else typeColor(set.type), fontWeight = FontWeight.Bold)
    }
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$name, ${said("left", round.left)}, ${said("right", round.right)}" + (if (round.rightFirst) ", right first" else "") + saidRm("left", round.left) + saidRm("right", round.right) }) {
        Text(label, Modifier.width(36.dp), style = MaterialTheme.typography.bodyMedium, color = typeColor(type), fontWeight = FontWeight.Bold)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            halfMark(Side.LEFT)
            Text(markUnit(round.left?.let(::shown) ?: "–", unit, other), style = MaterialTheme.typography.bodyMedium, color = if (round.left == null) muted else Color.Unspecified)
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            halfMark(Side.RIGHT)
            Text(markUnit(round.right?.let(::shown) ?: "–", unit, other), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium, color = if (round.right == null) muted else Color.Unspecified)
            // Only a round done right first says so, quietly.
            if (round.rightFirst) Text("1st", Modifier.padding(start = Space.s), style = MaterialTheme.typography.labelSmall, color = muted)
        }
        if (estimate != null) for (set in listOf(round.left, round.right)) {
            val kg = set?.let(estimate)
            Text(kg?.let { showWeight(roundHalfUp(it).toDouble(), unit) } ?: "", Modifier.width(ROUND_ONE_RM), style = MaterialTheme.typography.bodyMedium, color = muted, textAlign = TextAlign.End, maxLines = 1, softWrap = false)
        }
    }
    val earned = sidesOf(kindsOf(round.left), kindsOf(round.right))
    val programKinds = programOf(round.left) + programOf(round.right)
    if (earned.isNotEmpty() || programKinds.isNotEmpty()) PrBadges(earned.mapTo(HashSet()) { it.first }, Modifier.padding(start = 36.dp).clickable(onClick = onOpen), sides = earned.toMap(), program = programKinds, named = named)
}

/** All the rounds of a paired [block] under their L and R heads. */
@Composable
fun RoundRows(model: AppModel, block: Block, kinds: List<Set<PrKind>>, estimate: ((SetItem) -> Double?)? = null, program: List<Set<PrKind>> = emptyList(), onOpen: () -> Unit) {
    val labels = roundLabels(block.rounds)
    Column {
        RoundHeads(oneRm = estimate != null && block.sets.any { estimate(it) != null })
        for ((i, round) in block.rounds.withIndex()) RoundRow(model, block, round, labels[i], kinds, estimate, program, onOpen = onOpen)
    }
}

/**
 * A set's PRs, one badge each, and one more naming whatever it only matched, on one line: in full words when they fit, else in short ones
 * ("1RM Wt Vol", [PrKind.short]; Round 47, the user's pick: "separate chips, short when tight"), so a set with several records no longer grows a
 * second line. In short words the badges and the gaps are a little tighter, so four fit on a 400 dp screen; only if even they do not fit (on a 360 dp phone, three or more) do they wrap. A screen reader always hears the full names.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrBadges(kinds: Set<PrKind>, modifier: Modifier = Modifier, sides: Map<PrKind, Set<Side>> = emptyMap(), landing: Set<PrKind> = emptySet(), program: Set<PrKind> = emptySet(), named: Boolean = false) {
    // v59 (Rohan, past workout page): with [named] each badge says what it is: "Weight", "Set volume", "Weight matched", "First: 1RM"; short: "Wt", "Vol", "Wt matched".
    fun word(kind: PrKind, short: Boolean): String {
        val base = if (short) kind.short else if (kind.label == "Set vol.") "Set volume" else kind.label
        return when {
            !named -> if (short) kind.short else kind.label
            kind.first -> "First: $base"
            kind.matched -> "$base matched"
            else -> base // 2026-12-21 (Rohan): the gold plaque already says it is a record, so just the kind: "1RM", "Set volume"
        }
    }
    // 2026-12-10, program PRs: a kind that is also in [program] is one combined badge (the gold plaque with the program mark); a program kind that is no
    // overall PR is a quiet outlined badge of its own. Neither lands or chimes; the overall badges are drawn as before.
    val programKinds = program.filter { !it.matched && !it.first }.toSet()
    val shownKinds = kinds + programKinds
    if (shownKinds.isEmpty()) return
    val gap = Space.xs + Space.xxs
    @Composable
    fun badges(short: Boolean) {
        // A PR is the plaque (`Look.prFill`); a best that was only equalled, or a seasoned lifter's first go at an exercise, is quiet grey; the word is only which kind.
        for (kind in PrKind.entries) if (kind in shownKinds) {
            // Left and right: the side or sides that earned it follow the kind ("1RM L", "Weight L R").
            val earned = sides[kind].orEmpty().sorted()
            val label = word(kind, short) + earned.joinToString("") { if (it == Side.LEFT) " L" else " R" }
            val spoken = kind.label + if (earned.isEmpty()) "" else " " + earned.joinToString(" and ") { if (it == Side.LEFT) "left" else "right" }
            // Colour alone says matched or new, so the spoken name says it too.
            // Round 55: a seasoned lifter's first session of an exercise is grey too, and says so.
            if (kind in programKinds) ProgramBadge(label, kind in kinds, Modifier.then(if (kind in kinds) Modifier.landing(kind in landing) else Modifier).semantics { contentDescription = if (kind in kinds) "$spoken, new PR, also a program PR" else "$spoken, program PR" }, tight = short)
            else if (kind.matched) Badge(label, Modifier.landing(kind in landing).semantics { contentDescription = if (kind.first) "$spoken, first time" else "$spoken, matched" }, MaterialTheme.colorScheme.onSurfaceVariant, compact = true, tight = short, outlined = kind.first)
            else Badge(label, Modifier.landing(kind in landing).semantics { contentDescription = "$spoken, new PR" }, compact = true, tight = short)
        }
    }
    // The full words' width on one line, read from the words themselves (the badge's own type and padding), so only one row is ever composed
    // and a screen reader hears each badge once.
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fullWidth: Int = remember(shownKinds, programKinds, sides, style, density) {
        val shown = PrKind.entries.filter { it in shownKinds }
        var words = 0
        for (k in shown) words += measurer.measure(word(k, false) + sides[k].orEmpty().joinToString("") { " L" }, style).size.width + if (k in programKinds) with(density) { (PROGRAM_MARK + Space.xxs).roundToPx() } else 0
        // Each badge's padding on both sides and a pixel or two of slack, and the gaps between them.
        val perBadge = with(density) { (Space.xs + Space.xxs + Space.xs + Space.xxs + 2.dp).roundToPx() }
        val between = with(density) { gap.roundToPx() }
        words + shown.size * perBadge + (shown.size - 1) * between
    }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val short = constraints.hasBoundedWidth && fullWidth > constraints.maxWidth
        FlowRow(horizontalArrangement = Arrangement.spacedBy(if (short) Space.xs else gap), verticalArrangement = Arrangement.spacedBy(Space.xs)) { badges(short) }
    }
}

/** One figure of a workout in the bar along the bottom of its page: a picture for what it is, and the number. */
@Composable
private fun RowScope.Total(icon: ImageVector, what: String, value: String, onClick: (() -> Unit)?, role: String) {
    Row(
        Modifier.weight(1f).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = Space.m),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, what, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("  ")
        // 2026-12-09 (audit R-18): a big volume ("132,277 lb" at the largest text) steps down to 70 % instead of wrapping its unit under it, as a tile's figure does.
        val fit = rememberFitScale(value)
        // The card's duration, volume and PR count travel to these.
        MorphText(
            androidx.compose.ui.text.AnnotatedString(value), role, onPage = true, style = fit.fitted(MaterialTheme.typography.bodyLarge), fontWeight = FontWeight.SemiBold,
            maxLines = 1, softWrap = false, onTextLayout = fit::onLayout,
        )
    }
}

/** The workout's blocks by card: a block that follows another variation of the same overall exercise belongs to the same card. */
fun workoutCards(model: AppModel, workout: Workout): List<List<Int>> {
    val cards = mutableListOf<MutableList<Int>>()
    for (i in workout.blocks.indices) {
        val before = workout.blocks.getOrNull(i - 1)
        val block = workout.blocks[i]
        if (before != null && before.exercise != block.exercise && model.overallOf(before.exercise) == model.overallOf(block.exercise)) cards.last() += i
        else cards += mutableListOf(i)
    }
    return cards
}

/**
 * One card of a finished workout (see [workoutCards]): each exercise's name, its notes and its sets with their PR badges, rounds for left
 * and right. Shared by the workout's page and the summary; [onOptions], when given, puts the exercise's options button beside its name.
 */
@Composable
fun WorkoutCardSets(model: AppModel, workout: Workout, card: List<Int>, prs: List<Set<PrKind>>, bodyweights: clean.core.Bodyweights, rule: OneRm, modifier: Modifier = Modifier, program: List<Set<PrKind>> = emptyList(), onOptions: ((Int) -> Unit)? = null,
    onSet: ((blockIndex: Int, itemIndex: Int) -> Unit)? = null, onPrs: (() -> Unit)? = null,
) {
    // The position of each block's first set among all the workout's sets, to find its PRs.
    val firstSet = remember(workout) { workout.blocks.runningFold(0) { n, b -> n + b.sets.size } }
    Column(modifier.fillMaxWidth()) {
          for (blockIndex in card) {
            val block = workout.blocks[blockIndex]
            val unit = model.shownUnitOf(block.exercise)
            val other = model.loggedInOtherUnit(block.exercise)
            val rir = model.effortRir
            val loadType = model.loadTypeOf(block.exercise)
            val plus = if (loadType == LoadType.BODYWEIGHT) "+" else ""
            val bodyweight = bodyweights.at(workout.date)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The History card's line for this exercise travels to this heading.
                MorphText(
                    androidx.compose.ui.text.AnnotatedString(block.exercise), "ex", Modifier.weight(1f).clickable { model.open(Screen.ExerciseDetail(block.exercise, tab = 0)) }, onPage = true,
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, id = blockIndex.toString(),
                )
                if (block.paired) {
                    // How far one side lagged, when the sides differ; each side's 1RM is in the two columns under its heads.
                    val lag = remember(block, rule, bodyweights) { imbalanceOf(block, workout.date, rule, loadType, bodyweights::at) }
                    if (lag != null) Text(lag.caption(), Modifier.padding(end = Space.xs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // v59: no folded mark here; each set shows its own records as named badges under it (supersedes Round 63 WO-22/WO-24 for the PRs).
                if (onOptions != null) IconButton(onClick = { onOptions(blockIndex) }, Modifier.size(36.dp)) {
                    Icon(CleanIcons.More, "Options for ${block.exercise}", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(exerciseLine(model, workout, block, unit), Modifier.testTag("exercise line ${block.exercise}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // The one figure that is also on the History card (its estimate of the exercise): the best set's.
            val estimates = block.sets.map { set -> val w = set.weight; val r = set.reps; if (w != null && r != null && set.type != SetType.WARMUP) realLoad(loadType, w, bodyweight)?.let { load -> estimate1Rm(load, r, rule.shown(), set.rpe) } else null }
            val bestEstimate = estimates.withIndex().filter { it.value != null }.maxByOrNull { it.value!! }?.index
            var setIndex = firstSet[blockIndex]
            // Numbered as the logging screen does, whatever the stored Set Order says: warm-ups and drop sets take no number.
            val setNames = setLabels(block.sets.map { it.type })
            // A paired block is drawn as its rounds: a round is written when its last set comes, and a rest that
            // fell between its halves is held back until after it.
            val kinds = prs.drop(firstSet[blockIndex]).take(block.sets.size)
            val programHere = program.drop(firstSet[blockIndex]).take(block.sets.size)
            val labels = roundLabels(block.rounds)
            var round = 0
            var taken = 0
            var headed = false
            // The place the Correct page gives each row of this card (notes and sets, rests left out), for a tap on a set to land on it.
            var draftAt = 0
            val held = mutableListOf<RestItem>()
            for (item in block.items) {
                if ((item is NoteItem && !isSidesMarker(item.text)) || item is SetItem) draftAt++
                when (item) {
                    is NoteItem -> if (item.text.isNotEmpty() && !isSidesMarker(item.text)) Text(item.text, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    is RestItem -> if (taken > 0) held.add(item) else Text("Rest ${clock((item.seconds ?: 0.0).toLong())}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    is SetItem -> if (block.paired) {
                        taken++
                        val current = block.rounds.getOrNull(round)
                        if (current != null && taken == listOfNotNull(current.left, current.right).size) {
                            val estimate = { set: SetItem -> estimateOf(set, loadType, bodyweight, rule) }
                            if (!headed) { RoundHeads(oneRm = block.sets.any { estimate(it) != null }); headed = true }
                            RoundRow(model, block, current, labels[round], kinds, estimate, program = programHere, named = true) { model.open(Screen.ExerciseDetail(block.exercise, tab = 0)) }
                            for (rest in held) Text("Rest ${clock((rest.seconds ?: 0.0).toLong())}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            held.clear()
                            round++
                            taken = 0
                        }
                    } else {
                        val mine = prs.getOrNull(setIndex++).orEmpty()
                        val w = item.weight
                        val r = item.reps
                        // The estimate for this set alone, on its real load; blank where there is none to give, and beside a warm-up.
                        val estimate = if (w != null && r != null && item.type != SetType.WARMUP) realLoad(loadType, w, bodyweight)?.let { estimate1Rm(it, r, rule.shown(), item.rpe) } else null
                        val itemAt = draftAt - 1
                        Row(Modifier.prWash(mine.any { !it.matched }).then(if (onSet != null) Modifier.clickable(onClickLabel = "Correct this set", role = Role.Button) { onSet(blockIndex, itemAt) } else Modifier).testTag("set ${block.exercise} ${setIndex - 1 - firstSet[blockIndex]}")) {
                            Text(setNames.getOrElse(setIndex - 1 - firstSet[blockIndex]) { item.row.setOrder }, Modifier.width(36.dp), style = MaterialTheme.typography.bodyMedium, color = typeColor(item.type), fontWeight = FontWeight.Bold)
                            SetValuesText((if (w != null && r != null) plus else "") + setValues(item, unit, rir), w, unit, Modifier.weight(1f), marked = other)
                            if (estimate != null) MorphText(
                                androidx.compose.ui.text.AnnotatedString(showWeight(roundHalfUp(estimate).toDouble(), unit)), if (setIndex - 1 - firstSet[blockIndex] == bestEstimate) "est" else null,
                                Modifier.clickable { model.open(Screen.ExerciseDetail(block.exercise, tab = 0)) }, onPage = true,
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, id = blockIndex.toString(), alignment = Alignment.CenterEnd,
                                fontWeight = if (setIndex - 1 - firstSet[blockIndex] == bestEstimate) FontWeight.Bold else null,
                            )
                        }
                        // v59: every record of the set is a badge naming its kind, under the set again (the folded mark is gone).
                        val here = program.getOrNull(setIndex - 1).orEmpty()
                        PrBadges(mine, Modifier.padding(start = 36.dp).testTag("set badges ${block.exercise} ${setIndex - 1 - firstSet[blockIndex]}").clickable { if (onPrs != null && mine.any { !it.matched }) onPrs() else model.open(Screen.ExerciseDetail(block.exercise, tab = 0)) }, program = here, named = true)
                    }
                }
            }
          }
    }
}

/** Round 63 (WO-22): the line under an exercise's name: its working sets, the top set and the volume, as commas: `4 sets, top 80 kg × 9, 2,735 kg`. Parts with nothing to say are left out. */
internal fun exerciseLine(model: AppModel, workout: Workout, block: Block, unit: String): String {
    val working = block.sets.filter { it.type != SetType.WARMUP }
    val top = working.filter { it.weight != null && it.reps != null }.maxWithOrNull(compareBy<SetItem>({ it.weight }, { it.reps }))
    val volume = working.sumOf { (model.loadOf(block.exercise, it.weight ?: 0.0, workout.date) ?: 0.0) * (it.reps ?: 0) * block.weightOf(it) }
    return listOfNotNull(
        setsText(shortNumber(block.workingCount)),
        top?.let { "top ${showWeight(it.weight!!, unit)} $unit × ${it.reps}" },
        if (volume > 0) model.volume(volume) else null,
    ).joinToString(", ")
}

@Composable
fun WorkoutDetailScreen(model: AppModel, date: String) {
    val workouts by model.allWorkouts.collectAsState()
    val allPrs by model.prs.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val rule by model.oneRm.collectAsState()
    val workout = workouts.firstOrNull { it.date == date }
    val prs = allPrs[date].orEmpty()
    // Program PRs (2026-12-10): the same shape as [prs], only while the workout is in the running era and followed its template, and the switch is on.
    val programPrs by model.programPrs.collectAsState()
    val programKinds = programPrs.kinds[date].orEmpty()
    var menu by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    // Raised each time the workout was sent, so the bar's Share says "Shared" for a moment.
    var sharedTick by remember { mutableStateOf(0) }
    val platform = LocalPlatform.current
    if (sharing && workout != null) ShareWorkoutDialog(model, workout, onShared = { sharedTick++ }) { sharing = false }
    var showPrs by rememberSaveable { mutableStateOf(false) }
    var showVolume by rememberSaveable { mutableStateOf(false) }
    // The block (by its place in the workout) whose options are open.
    var optionsFor by remember { mutableStateOf<Int?>(null) }
    Scaffold(containerColor = pageContainer(), topBar = {
        BackBar(shownName(workout?.name ?: ""), model::back) {
            IconButton(onClick = { menu = true }) { Icon(CleanIcons.More, "Workout options") }
            if (menu) Sheet({ menu = false }, workout?.name?.let(::shownName)) {
                SheetRow("Save as template", CleanIcons.Copy) { menu = false; workout?.let(model::saveAsTemplate) }
                SheetRow("Share as a template file", CleanIcons.Share) {
                    menu = false
                    workout?.let { platform.shareFile("${it.name}.clean.json", model.templatesFile(listOf(model.templateFrom(it))).encodeToByteArray(), "application/json") }
                }
                SheetRow("Copy as text", CleanIcons.Copy) {
                    menu = false
                    workout?.let { w ->
                        platform.copyToClipboard(w.name, exportText(w, model.profile.value?.unit == "lb"))
                        model.message = "Copied"
                    }
                }
                SheetRow("Every workout of this name", CleanIcons.History) { menu = false; workout?.let { model.open(Screen.Routine(it.name)) } }
            }
        }
    }) { padding ->
        if (workout == null) return@Scaffold
        val list = rememberLazyListState()
        val haze = dev.chrisbanes.haze.rememberHazeState()
        Box(Modifier.padding(padding).fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().hazeSource(haze), state = list, contentPadding = PaddingValues(bottom = 140.dp)) {
            item {
                // The name is in the bar above; the day leads to its month.
                MorphText(
                    androidx.compose.ui.text.AnnotatedString(parseDate(workout.date)?.format(LONG) ?: workout.date), "date",
                    Modifier.fillMaxWidth().onPressStart { model.warm(Screen.Month(workout.day.take(7))) }.clickable { model.open(Screen.Month(workout.day.take(7))) }.padding(horizontal = Space.l, vertical = Space.s), onPage = true,
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Right column: estimated 1RM", Modifier.padding(horizontal = Space.l).testTag("one rm legend"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                var note by remember(workout.date, workout.notes) { mutableStateOf(workout.notes) }
                val tags by model.workoutTags.collectAsState()
                val gyms by model.workoutGyms.collectAsState()
                NoteLine(note, { note = it }, Modifier.padding(horizontal = Space.l), onDone = { model.setWorkoutNote(workout.date, note) }) {
                    TagLine(model, tags[workout.date].orEmpty()) { model.setWorkoutTag(workout.date, it) }
                    GymLine(model, gyms[workout.date].orEmpty(), live = false, Modifier.padding(start = Space.l)) { model.setWorkoutGym(workout.date, it) }
                }
            }
            // Audit UX-21: what the letters mean, once, above the first card.
            setLegendFor(workout.blocks.flatMap { b -> b.sets.map { it.type } })?.let { legend ->
                item(key = "set-legend") { Text(legend, Modifier.padding(horizontal = Space.l), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(workoutCards(model, workout), key = { it.first() }, contentType = { "card" }) { card ->
                // A workout is many exercises, so they are set down plainly, with no card around each: small text, the sets one under another.
                WorkoutCardSets(model, workout, card, prs, bodyweights, rule, Modifier.padding(horizontal = Space.l, vertical = Space.s), program = programKinds, onOptions = { optionsFor = it }, onSet = { b, i -> model.editWorkout(workout, b to i) }, onPrs = { showPrs = true })
            }
            item { CompareLastSection(model, workout, workouts) }
        }
        // What the workout came to, afloat over the list while there is more below; at the end it settles into the bottom edge.
        val docked = !list.canScrollForward
        val side = if (docked) 0.dp else 16.dp
        val cardTop = cardCorner()
        val corner = if (docked) 0.dp else cardTop
        val volume = remember(workout) { volumeOf(workout, model::loadOf) }
        val records = recordCount(workout, prs)
        val totalsShape = RoundedCornerShape(topStart = cardTop, topEnd = cardTop, bottomStart = corner, bottomEnd = corner)
        // Glass: the list scrolls under it and is blurred there (solid where there is no blur).
        Surface(
            Modifier.align(Alignment.BottomCenter).padding(start = side, end = side, bottom = side / 2).fillMaxWidth().glass(totalsShape, haze, lift = if (docked) 0.dp else 10.dp),
            shape = totalsShape, color = androidx.compose.ui.graphics.Color.Transparent,
        ) {
            Column {
                Row(Modifier.padding(vertical = Space.xs), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Total(CleanIcons.TimerLine, "Duration", duration(workout.durationSeconds), null, "duration")
                    Total(CleanIcons.DumbbellLine, "Volume", model.volume(volume), { showVolume = true }, "volume")
                    Total(CleanIcons.SparkleLine, "PRs", shortNumber(records), if (records > 0) ({ showPrs = true }) else null, "prs")
                }
                // Round 62 (sheet 15b, B): the actions share the bar with the totals, one row, one height.
                ActionBar(
                    "Do again", { model.startFrom(workout) }, { model.editWorkout(workout) }, { sharing = true }, sharedTick,
                    { model.back(); model.deleteWorkout(date) }, "Delete workout?", Modifier.padding(horizontal = Space.m).padding(bottom = Space.xs),
                )
            }
        }
        }
    }
    optionsFor?.let { at ->
        val block = workout?.blocks?.getOrNull(at)
        if (workout != null && block != null) Sheet({ optionsFor = null }, block.exercise) {
            // Only the marker row is added or taken away: the sets and everything else stay as they were stored.
            SheetRow(if (block.paired) "Read as ordinary sets" else "Read as left and right", CleanIcons.LeftRight) {
                optionsFor = null
                model.readAsSides(workout.date, block.exercise, workout.blocks.take(at).count { it.exercise == block.exercise }, !block.paired)
            }
        }
    }
    if (workout != null && showPrs) PrListDialog(model, workout) { showPrs = false }
    if (workout != null && showVolume) VolumeDialog(model, workout) { showVolume = false }
}

/** Stage 4: a thin stripe in the colour of the program a workout was done in, at the top of its card; nothing for a workout outside every program. */
@Composable
private fun ProgramStripe(model: AppModel, workout: Workout) {
    val of by model.workoutPrograms.collectAsState()
    val programs by model.programs.collectAsState()
    val program = of[workout.date]?.let { id -> programs.firstOrNull { it.id == id } } ?: return
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxWidth().padding(bottom = Space.s).height(3.dp).clip(androidx.compose.foundation.shape.CircleShape).background(programColour(program))
            .testTag("program stripe").semantics { contentDescription = "Done in ${program.name}" },
    )
}
