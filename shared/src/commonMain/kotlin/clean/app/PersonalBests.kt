package clean.app

import clean.core.time.*
import kotlinx.datetime.LocalDate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.core.LoadType
import clean.core.PrKind
import clean.core.Record
import clean.core.progressOf
import clean.core.recordsBySide
import clean.core.sidesLine
import clean.core.sidesSpoken
import clean.core.sessionsByExercise
import clean.core.stalled
import clean.core.shortNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * An exercise's best estimated 1RM and the set it came from, with the unit and sign that exercise is read in. For an
 * exercise with left and right history [record] is the weaker side's, and [left] and [right] each side's own.
 */
/** B3 (UX-1): what the big figure on each row of Best lifts is. */
const val BESTS_CAPTION = "Best estimated one-rep max for each lift"

/** B3 (UX-1): a row's big figure says it is an estimate: "48 kg est.". */
fun bestFigure(figure: String, unit: String) = "$figure $unit est."

/** Round 51: what the page shows, worked out together: every lift by its best estimated 1RM, the PRs by month (newest first), the top exercise. */
class BestsFigures internal constructor(
    internal val lifts: List<BestLift>, val months: List<Pair<String, List<PrRow>>>, val top: Pair<String, Double>?,
    /** Round 52: each day's first workout, for a row's hold peek, so no row looks through the whole history on the main thread as it is drawn. */
    val byDate: Map<String, clean.core.Workout> = emptyMap(),
) {
    val liftNames: List<String> get() = lifts.map { it.name }
    /** 2026-12-10 (audit D-12), for the tests: the lifts that carry the "no new best" word. */
    val stalledNames: Set<String> get() = lifts.filter { it.stalled }.map { it.name }.toSet()
}

/** How many best lifts (or PR rows) the page's first frame draws; the rest come a frame later (Round 52). */
const val BESTS_FIRST = 3

/** Round 52, for the tests: how many best lifts, and how many of the workout's cards, a page drew in its first frame before the rest came (-1: never cut). */
object TopFirstProbe {
    @kotlin.concurrent.Volatile var bests = -1
    @kotlin.concurrent.Volatile var cards = -1
    /** Round 53: 0 once Home drew a first frame without its tiles. */
    @kotlin.concurrent.Volatile var homeTiles = -1
}

/** [BestsFigures] from scratch: what the page's `remember` and two `produceState` blocks did before Round 51. Off the main thread. */
internal fun AppModel.makeBests(workouts: List<clean.core.Workout>, bodyweights: clean.core.Bodyweights, rule: clean.core.OneRm, allPrs: Map<String, List<Set<PrKind>>>): BestsFigures {
    // The exercise with most working sets over the whole history (it moved here from Progress, 1.1.0).
    val top = workouts.firstOrNull()?.let { LocalDate.parse(it.day) }?.let { clean.core.topExercise(workouts, clean.core.DayRange(it, LocalDate.now())) }
    val lifts = sessionsByExercise(workouts).mapNotNull { (name, sessions) ->
        val type = loadTypeOf(name)
        val sign = when (type) {
            LoadType.BODYWEIGHT -> "+"
            LoadType.ASSISTED -> "−"
            else -> ""
        }
        val records = recordsBySide(sessions, rule, type, bodyweights::at)
        records.comparable.estimated1Rm?.let {
            // The estimated 1RM of each session, for the line beside the lift.
            val progress = progressOf(sessions, rule, type, bodyweights::at)
            val history = progress.mapNotNull { p -> p.estimated1Rm }
            // 2026-12-10 (audit D-12): the exercise page's own five-session rule, so a stall shows on the row too.
            BestLift(name, unitOf(name), sign, it, records.left.estimated1Rm, records.right.estimated1Rm, sessions.any { s -> s.paired }, history, stalled(progress))
        }
        // 2026-12-10 (audit D-11): newest record first ("what moved lately"), the larger estimated 1RM first on one day. Not by 1RM: a cable stack,
        // a per-dumbbell weight and a barbell are not on one scale, so a ranking by it only said "heaviest kind of lift".
    }.sortedWith(compareByDescending<BestLift> { it.record.date }.thenByDescending { it.record.value })
    val months = prRows(workouts, allPrs).groupBy { it.date.take(7) }.entries.sortedByDescending { it.key }.map { (month, rows) -> month to rows.reversed() }
    val byDate = HashMap<String, clean.core.Workout>()
    for (w in workouts) if (w.date !in byDate) byDate[w.date] = w
    return BestsFigures(lifts, months, top, byDate)
}

internal class BestLift(val name: String, val unit: String, val sign: String, val record: Record, val left: Record? = null, val right: Record? = null, val sided: Boolean = false, val history: List<Double> = emptyList(), val stalled: Boolean = false) {
    /** The history cut to a line the row's small chart can draw (worked out with the list, off the main thread). */
    val sparkHistory: List<Double> = clean.core.sparkPoints(history)
}

private val MONTH_HEAD = LocalePattern("MMMM yyyy")

/**
 * Every exercise by its best estimated 1RM, and every PR by the month it was set in. Both are worked out once for the whole
 * history, off the main thread, from the model's PR lists and the same record rules the exercise pages use.
 */
@Composable
fun PersonalBestsScreen(model: AppModel) {
    val workouts by model.workouts.collectAsState()
    val allPrs by model.prs.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val rule by model.oneRm.collectAsState()
    var view by model.remembered("personalBests", "Best lifts")
    // Round 51: the best lifts, the PRs by month and the top exercise are worked out together off the main thread, from the touch that
    // opened the page (`AppModel.warm`), and kept for the next visit (`PageWork.kt`). Until they are there (a frame or two after a touch,
    // longer when the page was opened another way) the page shows its bar alone, not the empty page it used to show for that moment.
    var figures by remember { mutableStateOf(model.bestsReady(workouts, settings, bodyweights, rule, allPrs)) }
    LaunchedEffect(workouts, settings, bodyweights, rule, allPrs) { figures = model.bestsLater(workouts, settings, bodyweights, rule, allPrs) }
    val pick = rememberGymPick(model, workouts)
    val atGym = remember(pick.gym, pick.workouts, settings, bodyweights, rule, allPrs) { pick.gym?.let { model.makeBests(pick.workouts, bodyweights, rule, allPrs) } }
    val here = atGym ?: figures ?: run {
        Scaffold(containerColor = pageContainer(), topBar = { BackBar("Personal bests", model::back) }) { }
        return
    }
    val topExercise = here.top
    val lifts = here.lifts
    val months = here.months
    // The newest month is open to begin with; the others open when touched.
    var opened by remember { mutableStateOf<Set<String>?>(null) }
    val open = opened ?: setOfNotNull(months.firstOrNull()?.first)
    val byDate = here.byDate
    // Round 52: the first frame draws the bar, the top exercise, the switch and the first three lifts (or the newest month's first rows); the rest
    // come in the next frame, as on exercise pages since Round 49. Only from the top of the list: a list coming back to where it was scrolled
    // draws whole at once, so it is never cut short under its own position.
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    var bodyNow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; bodyNow = true }
    val whole = bodyNow || list.firstVisibleItemIndex != 0 || list.firstVisibleItemScrollOffset != 0
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Personal bests", model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), state = list) {
            item {
                GymFilter(pick.gyms, pick.gym, pick.select)
                if (view == "Best lifts") Text(BESTS_CAPTION, Modifier.padding(horizontal = Space.l), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.padding(horizontal = Space.l, vertical = Space.xs), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    topExercise?.let { (name, sets) -> NavRow("Top exercise", "$name, ${setsText(shortNumber(sets))}", { model.open(Screen.ExerciseDetail(name)) }, "progress:stat:exercise") }
                    Segmented(listOf("Best lifts", "By month"), view, { it }) { view = it }
                }
            }
            if (view == "Best lifts") {
                val shown = if (whole) lifts else lifts.take(BESTS_FIRST)
                if (lifts.isEmpty()) item { EmptyPreview("Log a set with weight and reps and your best lifts appear here.", modifier = Modifier.padding(Space.l)) { PreviewSamples.Rows(96.dp) } }
                itemsIndexed(shown, key = { _, l -> l.name }) { index, lift ->
                    if (!whole) TopFirstProbe.bests = maxOf(TopFirstProbe.bests, index + 1)
                    val r = lift.record
                    val w = r.weight
                    // Program revamp, stage 2: every lift in the profile's unit (or the unit it is logged in, with that setting), a weight logged in the other unit marked.
                    val unit = model.shownUnitOf(lift.name)
                    val other = model.loggedInOtherUnit(lift.name)
                    val set = (if (w != null && r.reps != null) "${lift.sign}${showWeight(w, unit)} ${unit} × ${r.reps} · " else "") + prettyDay(r.date)
                    // The line opens the exercise on its PRs.
                    // Round 19: holding the line peeks at the workout the record was set in.
                    val setIn = byDate[r.date]
                    HoldPeekBox("workout peek", setIn?.let { w -> { WorkoutPeek(model, w) } }, Modifier.settleIn(index + 1).fillMaxWidth()) {
                    // Round 24 gave the top three a place number and a larger figure; 2026-12-10 (audit D-11) took that away: the list is by date, not a ranking.
                    Row(
                        Modifier.fillMaxWidth().onPressStart { model.warm(Screen.ExerciseDetail(lift.name, tab = 3)) }.clickable { model.open(Screen.ExerciseDetail(lift.name, tab = 3)) }.padding(horizontal = Space.l, vertical = Space.s),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
                    ) {
                        Column(Modifier.weight(1f)) {
                            MorphText(androidx.compose.ui.text.AnnotatedString(lift.name), "pr:name", onPage = true, id = lift.name)
                            Text(markUnit(set, unit, other), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            // 2026-12-10 (audit D-12): a lift that has stalled says so, quietly, in grey (no colour; the exercise page's "Stalled" section has the advice).
                            if (lift.stalled) Text("No new best in 5 sessions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            // Done left and right: each side's own best under the weaker side's.
                            if (lift.sided) {
                                fun side(r: Record?) = r?.let { showWeight(roundHalfUp(it.value * 10) / 10.0, unit) }
                                val l = side(lift.left)
                                val rt = side(lift.right)
                                Text(
                                    sidesLine(l, rt).orEmpty(), Modifier.semantics { contentDescription = "${sidesSpoken(l, rt)} ${unit}" },
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (lift.history.size >= 2) Sparkline(lift.sparkHistory, Modifier.width(64.dp), height = 28.dp, minSpan = clean.core.liftSparkSpan(lift.sparkHistory)) else Spacer(Modifier.width(64.dp))
                        Text(
                            // 2026-12-15: the figure itself from the first frame. It counted up from 0 when a row first came (opening, and every row a scroll brought
                            // in), and its changing width pushed the sparkline beside it about (Rohan: the page jittered opening and scrolling).
                            markUnit(bestFigure(showWeight(roundHalfUp(lift.record.value * 10) / 10.0, unit), unit), unit, other), fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current,
                        )
                    }
                    }
                    HorizontalDivider()
                }
            } else {
                if (months.isEmpty()) item { EmptyPreview("Log a workout: a set that beats an exercise's best is a PR, and a first workout sets the marks.", modifier = Modifier.padding(Space.l)) { PreviewSamples.Bars() } }
                for ((month, all) in if (whole) months else months.take(1)) {
                    val isOpen = month in open
                    val rows = if (whole) all else all.take(BESTS_FIRST)
                    item(key = month) {
                        Row(
                            Modifier.fillMaxWidth().clickable { opened = if (isOpen) open - month else open + month }.padding(start = Space.l, end = Space.l, top = Space.l, bottom = Space.s),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s),
                        ) {
                            Caption(runCatching { YearMonth.parse(month).format(MONTH_HEAD) }.getOrDefault(month), Modifier.weight(1f))
                            // A PR of one side of a round counts a half.
                            Text("${prsText(roundHalfUp(prCount(rows) * 2) / 2.0)}  ${if (isOpen) "▾" else "▸"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (isOpen) itemsIndexed(rows, key = { i, _ -> "$month#$i" }) { _, row ->
                        HoldPeekBox("workout peek", byDate[row.date]?.let { w -> { WorkoutPeek(model, w) } }, Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().onPressStart { model.warm(Screen.WorkoutDetail(row.date)) }.clickable { model.open(Screen.WorkoutDetail(row.date)) }
                                .then(if (row.side == null) Modifier else Modifier.semantics(mergeDescendants = true) {
                                    contentDescription = "${row.exercise}, ${prettyDay(row.date)}, ${row.sideWord}set ${setValues(row.set, model.shownUnitOf(row.exercise), model.effortRir)}, " +
                                        PrKind.entries.filter { it in row.kinds }.joinToString(", ") { it.label }
                                })
                                .padding(horizontal = Space.l, vertical = Space.s),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(row.exercise)
                                Text(markUnit("${prettyDay(row.date)} · ${row.sidePrefix}${setValues(row.set, model.shownUnitOf(row.exercise), model.effortRir)}", model.shownUnitOf(row.exercise), model.loggedInOtherUnit(row.exercise)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            PrBadges(row.kinds)
                        }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(Space.xxl)) }
        }
    }
}
