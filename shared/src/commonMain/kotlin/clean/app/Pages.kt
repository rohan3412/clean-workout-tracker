package clean.app

import kotlinx.datetime.isoDayNumber
import clean.core.time.*
import kotlinx.datetime.LocalTime
import clean.core.roundWorkoutLine
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.pointerInput
import clean.app.ui.theme.GlassWindowShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.PaddingValues
import clean.app.ui.theme.LocalLook
import clean.core.records
import androidx.compose.animation.core.Animatable
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import clean.core.Muscle
import clean.core.fatigueWord
import androidx.compose.ui.graphics.graphicsLayer
import clean.core.Earned
import clean.core.LoadType
import clean.core.SetType
import clean.core.Award
import clean.core.ProgramOutcome
import clean.core.earnedBy
import clean.core.programOutcome
import clean.core.weekStart
import clean.app.ui.theme.LocalCleanColors
import clean.core.RangeState
import clean.core.goalReachedOn
import clean.core.parseGoal
import clean.core.weeklySetState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import clean.app.ui.theme.SmallShape
import clean.core.recordsOf
import clean.core.progressOf
import clean.core.Progress
import clean.core.NoteItem
import clean.core.KG_PER_LB
import androidx.compose.material3.TextButton
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.width
import clean.core.volumeByDay
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clean.core.PrKind
import clean.core.realLoad
import clean.core.Side
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import clean.core.imbalanceOf
import clean.core.sentence
import clean.core.SetItem
import clean.core.Workout
import clean.core.muscleSets
import clean.core.secondsByDay
import clean.core.shortNumber
import clean.core.volumeOf
import kotlinx.datetime.LocalDate
import dev.chrisbanes.haze.hazeSource

internal val MONTH_TITLE = LocalePattern("MMMM yyyy")
internal val MONTH_SHORT = LocalePattern("MMM")

/** What a [LinkRow]'s title (or the first part of its line, the date) is on the page its card opens: the same role and [id] there make it one text that travels (see [MorphText]). */
class RowMorph(val role: String, val id: String)

/**
 * A row that leads somewhere: a title with a line under it, and a value on the right. [titleMorph] makes the title travel into the same
 * words on the page the row's card opens; [dateMorph] does that for the line's first part, the words before its first " · ".
 */
@Composable
fun LinkRow(title: String, subtitle: String, value: String, spoken: String? = null, modifier: Modifier = Modifier, titleMorph: RowMorph? = null, dateMorph: RowMorph? = null, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).then(if (spoken != null) Modifier.semantics(mergeDescendants = true) { contentDescription = spoken } else Modifier).padding(vertical = Space.xs),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (titleMorph != null) MorphText(androidx.compose.ui.text.AnnotatedString(title), titleMorph.role, id = titleMorph.id) else Text(title)
            if (subtitle.isNotEmpty()) {
                val small = MaterialTheme.typography.bodySmall
                val quiet = MaterialTheme.colorScheme.onSurfaceVariant
                val cut = listOf(subtitle.indexOf(" · "), subtitle.indexOf(", ")).filter { it > 0 }.minOrNull() ?: -1
                if (dateMorph != null && cut > 0) Row {
                    MorphText(androidx.compose.ui.text.AnnotatedString(subtitle.substring(0, cut)), dateMorph.role, style = small, color = quiet, id = dateMorph.id)
                    Text(subtitle.substring(cut), style = small, color = quiet)
                } else Text(subtitle, style = small, color = quiet)
            }
        }
        Text(value, Modifier.padding(start = Space.s), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One set that set PRs. A set of a left and right block has its [side] and counts [weight] 0.5 in a count of PRs. */
class PrRow(val date: String, val exercise: String, val set: SetItem, val kinds: Set<PrKind>, val side: Side? = null, val weight: Double = 1.0) {
    /** `L ` or `R ` to put before the set, nothing for an ordinary set. */
    val sidePrefix: String get() = when (side) { Side.LEFT -> "L "; Side.RIGHT -> "R "; null -> "" }

    /** The side in words, `left ` or `right `, for a screen reader. */
    val sideWord: String get() = when (side) { Side.LEFT -> "left "; Side.RIGHT -> "right "; null -> "" }
}

/** The PRs of [rows] as counted: each set's kinds times what the set weighs, so both sides of a round make one. */
fun prCount(rows: List<PrRow>): Double = rows.sumOf { it.weight * it.kinds.records() }

/**
 * 2026-12-10 (audit D-19): what the Calendar's week column says under the count of workouts, for the [mode] (Time, Volume or Sets) the squares are shaded by:
 * the time trained ("3h 15m"), the volume lifted in short form ("29.8k kg": thousands cut to a tenth, never rounded up; whole under a thousand), or the working sets ("36 sets").
 */
fun weekColumnText(mode: String, done: List<Workout>, volumeKg: (Workout) -> Double, unit: String): String = when (mode) {
    "Volume" -> {
        val total = done.sumOf(volumeKg).let { if (unit == "lb") clean.core.kgToLb(it) else it }
        if (total < 1000) thousands(kotlin.math.floor(total).toLong()) + clean.core.NBSP + unit
        else shortNumber(kotlin.math.floor(total / 100) / 10) + "k" + clean.core.NBSP + unit
    }
    "Sets" -> setsText(shortNumber(done.sumOf { it.workingCount })).replace(" ", clean.core.NBSP)
    else -> duration(done.sumOf { it.durationSeconds })
}

/** Every PR-setting set in [workouts], oldest first, from the model's per-workout PR lists. */
fun prRows(workouts: List<Workout>, prs: Map<String, List<Set<PrKind>>>): List<PrRow> = workouts.flatMap { w ->
    val mine = prs[w.date].orEmpty()
    w.blocks.flatMap { b -> b.sets.mapIndexed { i, set -> Triple(b, set, b.setSides[i]) } }
        .mapIndexedNotNull { i, (b, set, side) ->
            mine.getOrNull(i)?.filterTo(HashSet()) { !it.matched }?.takeIf { it.isNotEmpty() }?.let { PrRow(w.date, b.exercise, set, it, side, b.weightOf(set)) }
        }
}

/** The id under which a PR's count-up is remembered as played (`reward.seen`): the set's day, exercise (commas out, they separate the stored list), weight and reps. */
fun prRollId(row: PrRow): String = "prroll:${row.date}:${row.exercise.replace(',', ' ')}:${row.set.weight}x${row.set.reps}"

/** [rollFrom] (kg): the previous best, when this PR's weight counts up from it once (round 17, 11), after the summary's own numbers have. */
@Composable
fun PrLine(model: AppModel, row: PrRow, rollFrom: Double? = null, onClick: () -> Unit) {
    val kinds = PrKind.entries.filter { it in row.kinds }.joinToString(", ") { it.label }
    val unit = model.shownUnitOf(row.exercise)
    val rir = model.effortRir
    val set = setValues(row.set, unit, rir)
    val weight = row.set.weight
    val rolls = rollFrom != null && weight != null && LocalMotion.current
    val roll = remember(rollFrom) { androidx.compose.animation.core.Animatable(if (rolls) 0f else 1f) }
    LaunchedEffect(roll) {
        if (roll.value >= 1f) return@LaunchedEffect
        delay(Motion.countUpMillis(4))
        roll.animateTo(1f, Motion.prRoll())
    }
    val shown = if (rollFrom != null && weight != null && roll.value < 1f) {
        "${showWeight(rolledWeight(rollFrom, weight, roll.value, unit), unit)} $unit × ${row.set.reps}" + if (row.set.row.rpe.isBlank()) "" else if (rir) ", " + effortText(row.set.row.rpe, true) else " " + effortText(row.set.row.rpe, false)
    } else set
    LinkRow(
        row.exercise, "${prettyDay(row.date)}, ${row.sidePrefix}$shown", kinds,
        spoken = if (row.side == null) null else "${row.exercise}, ${prettyDay(row.date)}, ${row.sideWord}set $set, $kinds",
        onClick = onClick,
    )
}

/** Every workout done under one name: how its volume and length have moved, and what it is made of. */
@Composable
fun RoutineScreen(model: AppModel, name: String) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val list = remember(workouts, name) { workouts.filter { it.name == name } }
    // settings and bodyweights are keys only so the volume is worked out again when they change.
    val volumes = remember(list, settings, bodyweights) { list.map { model.keptVolume(it) } }
    val days = remember(list) { list.map { parseDate(it.date)?.toLocalDate() } }
    val openOn = { day: LocalDate -> list.lastOrNull { it.day == day.toString() }?.let { model.open(Screen.WorkoutDetail(it.date)) }; Unit }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar(shownName(name), model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            if (list.isEmpty()) item { EmptyState("No workouts yet", "No workout has been done under the name $name. Finish one and its volume and time are drawn here.") }
            else {
                item {
                    Section("") {
                        LabelValue("Workouts", thousands(list.size.toLong()))
                        LabelValue("First", prettyDay(list.first().date)) { model.open(Screen.WorkoutDetail(list.first().date)) }
                        LabelValue("Latest", prettyDay(list.last().date)) { model.open(Screen.WorkoutDetail(list.last().date)) }
                        LabelValue("Average time", duration(list.sumOf { it.durationSeconds } / list.size))
                        LabelValue("Average volume", model.volume(volumes.average()))
                    }
                }
                item {
                    Section("Volume") {
                        // 2026-12-09 (audit D-1): a pound profile's chart is in pounds, labelled so, like the average above it.
                        val volumeUnit = model.profile.value?.unit ?: "kg"
                        val points = days.zip(volumes).mapNotNull { (d, v) -> d?.let { it to volumeIn(v, volumeUnit) } }
                        if (points.size < 2) Text("Not enough workouts to draw a line.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else LineChart(points, volumeUnit, title = "Volume", onTap = openOn)
                    }
                }
                item {
                    Section("Time") {
                        val points = days.zip(list).mapNotNull { (d, w) -> d?.let { it to w.durationSeconds / 60.0 } }
                        if (points.size < 2) Text("Not enough workouts to draw a line.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else LineChart(points, "min", onTap = openOn)
                    }
                }
                item {
                    Section("Exercises") {
                        val counts = list.flatMap { w -> w.blocks.map { it.exercise }.distinct() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
                        for ((exercise, n) in counts) LinkRow(exercise, "", "in $n of ${list.size}") { model.open(Screen.ExerciseDetail(exercise)) }
                    }
                }
                // R-10: a routine done for years has hundreds of workouts; one row each is a lazy item (the heading and the gaps are what Section would have drawn).
                item { Section("Workouts") { } }
                items(list.size, key = { list[list.lastIndex - it].date }) { n ->
                    val i = list.lastIndex - n
                    val w = list[i]
                    Box(Modifier.padding(start = Space.l, end = Space.l, bottom = Space.s * clean.app.ui.theme.LocalTextScale.current)) {
                        LinkRow(prettyDate(w.date), duration(w.durationSeconds), model.volume(volumes[i])) { model.open(Screen.WorkoutDetail(w.date)) }
                    }
                }
            }
        }
    }
}

/** One calendar month, given as yyyy-MM: its volume against the month before, sets per muscle, PRs, a small calendar and the workouts; the buttons under the bar step to the months around it. */
@Composable
fun MonthScreen(model: AppModel, month: String) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val allPrs by model.prs.collectAsState()
    // Kept with the page (Round 57), so a workout opened from another month and closed again comes back to that month.
    var shownText by rememberSaveable { mutableStateOf(month) }
    val shownMonth = runCatching { YearMonth.parse(shownText) }.getOrDefault(YearMonth.now())
    val key = shownMonth.toString()
    val title = runCatching { shownMonth.format(MONTH_TITLE) }.getOrDefault(key)
    val today = LocalDate.now()
    // Round 50: worked out off the main thread from the touch that opened the page, and kept (`PageWork.kt`); the months either side are
    // worked out once this one is up, so the buttons under the bar step to a month that is ready. Null only while the touch's work finishes.
    var page by remember(key) { mutableStateOf(model.monthNow(shownMonth, workouts, settings, bodyweights, allPrs)) }
    LaunchedEffect(key, workouts, settings, bodyweights, allPrs) {
        page = model.monthLater(shownMonth, workouts, settings, bodyweights, allPrs)
        model.warm(Screen.Month(shownMonth.minusMonths(1).toString()))
        if (shownMonth < YearMonth.from(today)) model.warm(Screen.Month(shownMonth.plusMonths(1).toString()))
    }
    val pick = rememberGymPick(model, workouts)
    val atGym = remember(key, pick.gym, pick.workouts, settings, bodyweights, allPrs) { pick.gym?.let { model.makeMonth(shownMonth, pick.workouts, allPrs) } }
    val here = atGym ?: page ?: run {
        Scaffold(containerColor = pageContainer(), topBar = { BackBar(title, model::back) }) { }
        return
    }
    val list = here.list
    val earlier = here.earlier
    val volume = here.volume
    val volumeBefore = here.earlierVolume
    val sets = remember(here) { here.sets.entries.sortedByDescending { it.value } }
    val prs = here.prs
    val prsBefore = here.earlierPrs
    val seen = remember { HashSet<String>() }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar(title, model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item { GymFilter(pick.gyms, pick.gym, pick.select) }
            item { PeriodNav("Month before", "Month after", shownMonth < YearMonth.from(today), { shownText = shownMonth.minusMonths(1).toString() }, { shownText = shownMonth.plusMonths(1).toString() }) }
            if (list.isEmpty()) {
                item { EmptyState("No workouts in $title", "Nothing was logged this month. Step to another month with the buttons above.") }
                return@LazyColumn
            }
            item {
                val timeBefore = earlier.sumOf { it.durationSeconds }
                val time = list.sumOf { it.durationSeconds }
                val prNow = prCount(prs)
                val versus = clean.core.monthVersusWord(shownMonth, today)
                val statVersus = runCatching { shownMonth.minusMonths(1).format(MONTH_SHORT) }.getOrDefault("last month")
                PeriodHero(
                    countUpOnce(seen, "volume", 0, volume) { model.volume(it) }, percentDelta(volume, volumeBefore), volume >= volumeBefore, versus,
                    listOf(
                        HeroStat("Workouts", countUpOnce(seen, "workouts", 1, list.size.toDouble()) { roundHalfUp(it).toString() }, if (earlier.isEmpty()) null else workoutsDelta((list.size - earlier.size).toDouble()), list.size > earlier.size, "${signed((list.size - earlier.size).toDouble())} against $versus"),
                        HeroStat("Time", countUpOnce(seen, "time", 2, time.toDouble()) { duration(roundHalfUp(it)) }, percentDelta(time.toDouble(), timeBefore.toDouble()), time > timeBefore, "against $versus"),
                        HeroStat("PRs", countUpOnce(seen, "prs", 3, prNow) { prsFigure(it) }, if (prsBefore > 0) prsDelta(prNow - prsBefore) else null, prNow > prsBefore, "${signed(prNow - prsBefore, 1)} against $versus", note = prsSideNote(prNow)),
                    ), statVersus = statVersus, caption = heroCaption(versus),
                )
            }
            item {
                Section("Calendar") {
                    MonthGrid(
                        shownMonth, secondsByDay(list), list.groupingBy { LocalDate.parse(it.day) }.eachCount(), today, LocalLook.current.scale,
                    ) { day -> model.open(Screen.Calendar(day.toString())) }
                }
            }
            if (sets.isNotEmpty()) item {
                Section("Sets per muscle") {
                    val top = sets.first().value.coerceAtLeast(1.0)
                    for ((muscle, n) in sets) SetsRow(muscle.label, shortNumber(roundHalfUp(n * 10) / 10.0), "${muscle.label}, ${setsText(shortNumber(roundHalfUp(n * 10) / 10.0))}", onPress = { model.warm(Screen.MuscleDetail(muscle)) }, onClick = { model.open(Screen.MuscleDetail(muscle)) }) { m ->
                        ThinBar((n / top).toFloat(), MaterialTheme.colorScheme.primary, 6.dp, m)
                    }
                }
            }
            if (prs.isNotEmpty()) item {
                Section("PRs") { for (row in prs.reversed()) PrChipRow(model, row) { model.open(Screen.WorkoutDetail(row.date)) } }
            }
            item {
                Section("Workouts") {
                    for (w in list.reversed()) LinkRow(shownName(w.name), prettyDate(w.date), duration(w.durationSeconds)) { model.open(Screen.WorkoutDetail(w.date)) }
                }
            }
        }
    }
}

/**
 * Every time a record of [exercise] was broken, newest first, as a timeline: grouped by month, a thin rail joining the PRs, each with a chip for what it broke, its value and how far
 * each record rose over the one before. A tap opens the workout, a hold peeks at it.
 */
@Composable
fun PrTimelineScreen(model: AppModel, exercise: String) {
    val workouts by model.workouts.collectAsState()
    val allPrs by model.prs.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val rule by model.oneRm.collectAsState()
    val settings by model.settings.collectAsState()
    val loadType = remember(settings, exercise) { model.loadTypeOf(exercise) }
    val oldest = remember(workouts, allPrs, exercise) { prRows(workouts, allPrs).filter { it.exercise == exercise } }
    val unit = model.shownUnitOf(exercise)
    val lines = remember(oldest, loadType, bodyweights, rule, unit) {
        prLines(oldest, unit) { row, kind ->
            val w = row.set.weight
            val r = row.set.reps
            when (kind) {
                PrKind.ONE_RM -> estimateOf(row.set, loadType, bodyweights.at(row.date), rule)
                PrKind.WEIGHT -> w
                PrKind.VOLUME -> if (w != null && r != null) (realLoad(loadType, w, bodyweights.at(row.date)) ?: w) * r else null
                PrKind.REPS -> r?.toDouble()
                PrKind.DURATION -> row.set.seconds
                else -> null
            }
        }
    }
    val rir = model.effortRir
    val byDate = remember(workouts) { workouts.associateBy { it.date } }
    val months = remember(oldest) { oldest.indices.reversed().groupBy { oldest[it].date.take(7) }.entries.toList() }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("PR history", model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Space.xxxl)) {
            if (oldest.isEmpty()) item { EmptyState("No records yet", "No record of $exercise has been broken yet. An exercise's first workout sets the marks to beat.") }
            else {
                item {
                    Section(exercise) {
                        // A PR of one side of a round counts a half, so the total can end in one.
                        LabelValue("PRs", shortNumber(prCount(oldest)), spoken = "PRs, ${prsText(prCount(oldest))}")
                    }
                }
                for ((m, entry) in months.withIndex()) {
                    val month = entry.key
                    val indices = entry.value
                    item(key = "m$month") {
                        TimelineMonth(
                            runCatching { YearMonth.parse(month).format(MONTH_TITLE) }.getOrDefault(month),
                            prsText(prCount(indices.map { oldest[it] })), first = m == 0,
                        )
                    }
                    for (i in indices) item(key = "r$i") {
                        val row = oldest[i]
                        val kinds = PrKind.entries.filter { it in row.kinds }
                        val set = setValues(row.set, unit, rir)
                        val line = lines[i]
                        TimelineRow(
                            row.sidePrefix + set, prettyDay(row.date), kinds.map { it.label }, line,
                            spoken = "${prettyDay(row.date)}, ${row.sideWord}set $set, ${kinds.joinToString(", ") { it.label }}, $line",
                            last = i == 0, peek = byDate[row.date]?.let { w -> { WorkoutPeek(model, w) } },
                        ) { model.open(Screen.WorkoutDetail(row.date)) }
                    }
                }
            }
        }
    }
}

/**
 * The activity calendar at full size: every month from the first workout down to this one, the
 * newest at the bottom. It opens on [selected]'s month (a day tapped on the small calendar), that
 * day outlined, or else on this month. A day shows what was done on it, a month title opens its page.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(model: AppModel, selected: String?) {
    val workouts by model.workouts.collectAsState()
    val palette = LocalLook.current.scale
    val tick = rememberTick()
    var mode by model.remembered("calendarMode", "Time")
    val weekTotals = true
    // What a day is shaded by, worked out off the main thread and kept in the model (reopening is instant). Until it is there the page shows its bar,
    // mode switch and scale over an empty body of the same size, and the months fade in; switching mode keeps the old shading until the new is there.
    var data by remember { mutableStateOf(model.cachedCalendar(mode, workouts)) }
    LaunchedEffect(mode, workouts) { data = model.calendarData(mode, workouts) }
    val seconds: Map<LocalDate, Double> = data?.seconds.orEmpty()
    val byDay = data?.byDay.orEmpty()
    // Round 56 (the user's pick): days with a workout away from the main gym carry a small dot in the colour History gives an away gym.
    val gyms by model.workoutGyms.collectAsState()
    val mainGym by model.mainGym.collectAsState()
    val gymsOn = model.flag(GYMS_KEY)
    val awayDays = remember(workouts, gyms, mainGym, gymsOn) {
        if (!gymsOn) emptySet() else workouts.filter { w -> gyms[w.date].let { !it.isNullOrEmpty() && it != mainGym } }.mapTo(HashSet()) { it.day }
    }
    // The day a past workout is being added to.
    var logging by remember { mutableStateOf<LocalDate?>(null) }
    // Shaded between a short day and a long one (the 5th and 95th percentiles), so ordinary days spread over the whole scale.
    val low = data?.low ?: 0.0
    val top = data?.top ?: 0.0
    val months = remember(workouts) {
        val first = workouts.firstOrNull()?.let { runCatching { YearMonth.parse(it.day.take(7)) }.getOrNull() } ?: YearMonth.now()
        generateSequence(first) { it.plusMonths(1) }.takeWhile { it <= YearMonth.now() }.toList()
    }
    val today = LocalDate.now()
    val marked = remember(selected) { selected?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }
    // The day whose workouts are showing in a small card, the days' places on the screen (to put the card by its day) and the day held and where.
    var open by remember { mutableStateOf<LocalDate?>(null) }
    val dayRects = remember { HashMap<LocalDate, androidx.compose.ui.geometry.Rect>() }
    // The months are a blur source for the day card floating over them, only while a card is open (the card is their sibling).
    val cardHaze = dev.chrisbanes.haze.rememberHazeState()
    var pageTop by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (marked?.let { months.indexOf(YearMonth.from(it)) }?.takeIf { it >= 0 } ?: months.lastIndex).coerceAtLeast(0))
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    // The squares come in from the top left the first time this page opens in a session; not when it grew out of the Activity card, which
    // already moves it (that first time is used up too). Each square's diagonal counts from the month the page opens on (Roll.kt).
    val wave = rememberWave("calendar", true, skip = LocalPageCard.current != null)
    val firstMonth = remember { state.firstVisibleItemIndex }
    val rowsBefore = remember(months, today) {
        var sum = 0
        months.map { m -> val here = sum; sum += 1 + (m.atDay(1).dayOfWeek.isoDayNumber - 1 + (if (m == YearMonth.from(today)) today.dayOfMonth else m.lengthOfMonth()) + 6) / 7; here }
    }
    val arrive = remember { androidx.compose.animation.core.Animatable(if (data != null) 1f else 0f) }
    val motion = LocalMotion.current
    LaunchedEffect(data != null) { if (data != null && arrive.value < 1f) { if (motion) arrive.animateTo(1f, Motion.short()) else arrive.snapTo(1f) } }
    logging?.let { day ->
        var time by remember(day) { mutableStateOf("18:00") }
        var minutes by remember(day) { mutableStateOf("60") }
        val start = runCatching { LocalTime.parse(time.trim()) }.getOrNull()
        val length = minutes.trim().toLongOrNull()?.takeIf { it > 0 }
        CleanDialog(
            onDismissRequest = { logging = null },
            title = { Text("Log a workout on ${prettyDay(day)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("For a session that was not logged at the time. You enter its sets as usual; it is saved under this date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CleanTextField(time, { time = it }, label = { Text("Started at (HH:mm)") }, singleLine = true, isError = start == null)
                    CleanTextField(minutes, { minutes = it }, label = { Text("Lasted (minutes)") }, singleLine = true, isError = length == null)
                }
            },
            confirmButton = {
                TextButton(enabled = start != null && length != null, onClick = {
                    // Closed whether it started, or the workout in progress is being asked about.
                    if (model.startPast("$day ${start!!.format(LocalePattern("HH:mm:ss"))}", length!! * 60)) logging = null
                }) { Text("Start") }
            },
            dismissButton = { TextButton(onClick = { logging = null }) { Text("Cancel") } },
        )
    }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Calendar", model::back) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = Space.l)) {
            // The scale stays put while the months scroll.
            Row(Modifier.fillMaxWidth().padding(vertical = Space.s), verticalAlignment = Alignment.CenterVertically) {
                Segmented(listOf("Time", "Volume", "Sets"), mode, { it }, Modifier.weight(1f).padding(end = Space.m)) { mode = it }
                Text("Less ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.size(width = 84.dp, height = 12.dp).background(Brush.horizontalGradient(palette), clean.app.ui.theme.LegendShape))
                Text(" More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val perMonth = data?.perMonth.orEmpty()
            // A card open and a tap anywhere that nothing took (not a day, not the card) closes it; a tap on another day is that day's own and opens its card at once.
            Box(
                Modifier.fillMaxSize().onGloballyPositioned { pageTop = it.positionInRoot() }.pointerInput(open != null) {
                    if (open == null) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var dragged = false
                        while (true) {
                            val c = awaitPointerEvent(PointerEventPass.Final).changes.first()
                            if (c.positionChanged() && c.isConsumed) dragged = true
                            if (!c.pressed) { if (dragged || !c.isConsumed) open = null; break }
                        }
                    }
                },
            ) {
            if (data != null) LazyColumn(
                Modifier.fillMaxSize().graphicsLayer { alpha = arrive.value }.then(if (open != null) Modifier.hazeSource(cardHaze) else Modifier),
                state = state,
            ) {
                items(months, key = { it.toString() }) { month ->
                    val count = perMonth[month.toString()] ?: 0
                    Row(Modifier.fillMaxWidth().onPressStart { model.warm(Screen.Month(month.toString())) }.clickable { model.open(Screen.Month(month.toString())) }.padding(top = Space.l, bottom = Space.s), horizontalArrangement = Arrangement.SpaceBetween) {
                        Caption(month.format(MONTH_TITLE))
                        Text(plural(count, "workout"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        for (d in "MTWTFSS") Text(d.toString(), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (weekTotals) Spacer(Modifier.width(72.dp))
                    }
                    // Monday first; blanks before the 1st fill the first week out, and the last cell is today: no day after it is drawn.
                    val cells: List<LocalDate?> = List(month.atDay(1).dayOfWeek.isoDayNumber - 1) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }.filter { it <= today }
                    val monthAt = rowsBefore[months.indexOf(month).coerceAtLeast(0)] - rowsBefore.getOrElse(firstMonth) { 0 } + 1
                    for ((row, week) in cells.chunked(7).withIndex()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            for ((col, day) in week.withIndex()) {
                                if (day == null) { Spacer(Modifier.weight(1f)); continue }
                                val value = seconds[day] ?: 0.0
                                val share = if (top > low) ((value - low).toDouble() / (top - low)).coerceIn(0.0, 1.0) else 1.0
                                // shade() takes a square root, which is undone here: this scale is already spread out.
                                val color = if (value <= 0) empty else shade(palette, share * share)
                                androidx.compose.runtime.DisposableEffect(day) { onDispose { dayRects.remove(day) } }
                                Box(
                                    Modifier.weight(1f).aspectRatio(1f).waved(wave, monthAt + row + col).padding(Space.xxs).background(color, SmallShape)
                                        .border(if (day == marked) 2.5.dp else 0.dp, if (day == marked) MaterialTheme.colorScheme.onSurface else Color.Transparent, SmallShape)
                                        // A tap shows the day (a tap on the open day closes it).
                                        .onGloballyPositioned { dayRects[day] = it.boundsInRoot() }
                                        .clickable(enabled = day <= today) { tick(); open = if (open == day) null else day },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // v57 (B11, text at twice the size): the square keeps its size, so its number grows with the text only as far as the square allows (a quarter more); past that the system's larger text is kept elsewhere.
                                    val density = androidx.compose.ui.platform.LocalDensity.current
                                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, density.fontScale.coerceAtMost(1.25f))) {
                                    // Today sits on a solid disc, which shows on an empty day and on any shade.
                                    if (day == today) Box(
                                        Modifier.size((28f * density.fontScale.coerceIn(1f, 1.25f)).dp).background(MaterialTheme.colorScheme.onSurface, clean.app.ui.theme.PillShape).testTag("today"),
                                        contentAlignment = Alignment.Center,
                                    ) { Text(day.dayOfMonth.toString(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.surface) }
                                    else Text(
                                        day.dayOfMonth.toString(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                                        color = if (value <= 0) MaterialTheme.colorScheme.onSurfaceVariant else color.readableOn(),
                                    )
                                    }
                                    if (day.toString() in awayDays) Box(
                                        Modifier.align(Alignment.BottomCenter).padding(bottom = Space.xs).size(5.dp)
                                            .background(MaterialTheme.colorScheme.tertiary, clean.app.ui.theme.PillShape).testTag("away gym"),
                                    )
                                }
                            }
                            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            if (weekTotals) {
                                // The whole week's workouts and time, Monday to Sunday: a week cut in two by the end of a month
                                // shows the same total on both of its rows.
                                val monday = clean.core.weekStart(week.firstNotNullOf { it })
                                val done = (0L..6L).flatMap { byDay[monday.plusDays(it).toString()].orEmpty() }
                                Column(Modifier.width(72.dp), horizontalAlignment = Alignment.End) {
                                    if (done.isNotEmpty()) {
                                        Text(plural(done.size, "workout"), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                        // 2026-12-10 (audit D-19): the second line is the measure the squares are shaded by (time, volume or sets).
                                        Text(weekColumnText(mode, done, model::keptVolume, model.profile.value?.unit ?: "kg"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.padding(Space.m)) }
            }
            // What was done on the open day, in a card by its square (it is in the page, not a window, so a tap on another day reaches that day); there can be more than one workout.
            open?.let { day ->
                dayRects[day]?.let { r ->
                    val done = byDay[day.toString()].orEmpty()
                    Column(
                        Modifier.placeBy(r.translate(-pageTop), pageTop.x).width(DAY_CARD_WIDTH).glass(GlassWindowShape, cardHaze, lift = 12.dp).padding(vertical = Space.xs),
                    ) {
                        Text(prettyDay(day), Modifier.padding(horizontal = Space.m, vertical = Space.xs), fontWeight = FontWeight.Medium)
                        if (done.isEmpty()) Text("No workout", Modifier.padding(horizontal = Space.m, vertical = Space.s), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        for (w in done) DayWorkoutLines(model, w, Modifier.fillMaxWidth().onPressStart { model.warm(Screen.WorkoutDetail(w.date)) }.clickable { open = null; model.open(Screen.WorkoutDetail(w.date)) }.padding(horizontal = Space.m, vertical = Space.s))
                        // Holding a day does not peek on this page: this card, from a tap, has all of it.
                        Text("Log a workout", Modifier.fillMaxWidth().clickable { open = null; logging = day }.padding(horizontal = Space.m, vertical = Space.s), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            }
        }
    }
}

/** Every variation of [exercise]'s overall exercise taken together: one history, one set of charts, and each variation's best. */
@Composable
fun OverallScreen(model: AppModel, exercise: String) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val overall = remember(settings, exercise) { model.overallOf(exercise) }
    val members = remember(settings, workouts, exercise) { model.variationsOf(exercise).ifEmpty { listOf(exercise) } }
    RollUp(model, overall, overall, members, exercise, chips = null)
}

/**
 * Round 57: the "All" chip of an exercise's variations (the user's design: one page per `Exercise (Equipment)`, the grip, stance and
 * attachment variations as chips under it, each chip its own records, All their volume and sets together).
 */
@Composable
fun FamilyScreen(model: AppModel, parent: String) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val family = remember(settings, workouts, parent) { model.familyOf(parent) }
    RollUp(model, parent, parent, family, parent, chips = { VariationChips(model, parent, family, null) })
}

@Composable
private fun RollUp(model: AppModel, title: String, overall: String, members: List<String>, exercise: String, chips: (@Composable () -> Unit)?) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val rule by model.oneRm.collectAsState()
    val unit = model.unitOf(exercise)
    fun shown(kg: Double) = if (unit == "lb") kg / KG_PER_LB else kg
    // Per variation: its sessions, its PRs and one line of progress per session.
    val per = remember(members, workouts, bodyweights, settings, rule) {
        members.associateWith { m ->
            val done = model.sessionsIn(workouts, m)
            val type = model.loadTypeOf(m)
            Triple(done, recordsOf(done, rule, type, bodyweights::at), progressOf(done, rule, type, bodyweights::at))
        }
    }
    val done = members.filter { per.getValue(it).first.isNotEmpty() }
    // Per workout: which variations were done and how they went.
    val byDate = remember(per) {
        val map = HashMap<String, MutableList<Pair<String, Progress>>>()
        for ((m, triple) in per) for (line in triple.third) map.getOrPut(line.date) { mutableListOf() } += m to line
        // Oldest first.
        map.entries.sortedBy { it.key }.associateTo(LinkedHashMap()) { it.key to it.value }
    }
    var chart by rememberSaveable { mutableStateOf(0) }
    var only by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(containerColor = pageContainer(), topBar = { Column { BackBar(title, model::back); chips?.invoke() } }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                Section("") {
                    LabelValue("Variations done", "${done.size} of ${members.size}")
                    LabelValue("Workouts", thousands(byDate.size.toLong()))
                    byDate.keys.firstOrNull()?.let { first -> LabelValue("First", prettyDay(first)) { model.open(Screen.WorkoutDetail(first)) } }
                    byDate.keys.lastOrNull()?.let { last -> LabelValue("Latest", prettyDay(last)) { model.open(Screen.WorkoutDetail(last)) } }
                }
            }
            item {
                Section("All variations together") {
                    Choice(listOf(0, 1), chart, { if (it == 0) "Best est. 1RM" else "Volume" }) { chart = it }
                    // B9 (UX-5): 1RMs of different variations share no scale, so that line opens on the variation done most recently and has no "All" chip;
                    // volume adds up, and keeps it.
                    val recent = remember(per, done) { clean.core.mostRecentVariation(done.associateWith { per.getValue(it).first.last().date }) }
                    val oneRm = chart == 0
                    val picked = if (oneRm) (only ?: recent) else only
                    // One variation's line on the same chart, a chip away.
                    if (done.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        if (!oneRm) CleanChip(selected = only == null, onClick = { only = null }, label = { Text("All") })
                        for (m in done) CleanChip(selected = picked == m, onClick = { only = m }, label = { Text(shortVariation(m, overall)) })
                    }
                    val points = if (oneRm) clean.core.variationOneRmPoints(byDate.mapValues { (_, all) -> all.map { it.first to it.second.estimated1Rm } }, picked ?: "").mapNotNull { (date, value) ->
                        parseDate(date)?.toLocalDate()?.let { it to shown(value) }
                    } else byDate.entries.mapNotNull { (date, all) ->
                        val lines = all.filter { only == null || it.first == only }
                        val day = parseDate(date)?.toLocalDate() ?: return@mapNotNull null
                        lines.mapNotNull { it.second.volume }.takeIf { it.isNotEmpty() }?.sum()?.let { day to shown(it) }
                    }
                    if (points.size < 2) Text("Not enough workouts to draw a line.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else LineChart(points, unit) { day -> byDate.keys.lastOrNull { it.startsWith(day.toString()) }?.let { model.open(Screen.WorkoutDetail(it)) } }
                }
            }
            item {
                Section("Variations") {
                    for (m in done.sortedByDescending { per.getValue(it).first.size }) {
                        val (sessions, records, _) = per.getValue(m)
                        val u = model.unitOf(m)
                        LinkRow(m, "${thousands(sessions.size.toLong())} sessions, last ${prettyDay(sessions.last().date)}", records.estimated1Rm?.let { "1RM ${showEstimate(it.value, u)} $u" } ?: NONE) { model.open(Screen.ExerciseDetail(m)) }
                    }
                    val rest = members - done.toSet()
                    if (rest.isNotEmpty()) Text("${rest.size} more not done yet: ${rest.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Section("History") {
                    if (byDate.isEmpty()) Text("Not logged yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for ((date, lines) in byDate.entries.reversed()) LinkRow(prettyDate(date), lines.joinToString(", ") { it.first }, "") { model.open(Screen.WorkoutDetail(date)) }
                }
            }
        }
    }
}

/** A note that opens blocks of one exercise: [key] is how it is matched, [text] how it was first written. */
private class NoteGroup(val exercise: String, val key: String, val text: String, val blocks: Int, val last: String)

/** What the note would be called as a variation of [overall]: `Wide grip` under `Pull Up` is `Pull Up (Wide Grip)`. */
private fun noteVariationName(overall: String, text: String) =
    "$overall (${text.split(' ').filter { it.isNotEmpty() }.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }})"

/**
 * Notes that may really be variations ("Wide grip"), gathered so the sets under each can be moved
 * to a variation of their own. Nothing is guessed: the user picks which notes and where they go.
 */
@Composable
fun NoteReviewScreen(model: AppModel, exercise: String?) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val groups = remember(workouts, exercise) {
        val map = LinkedHashMap<Pair<String, String>, NoteGroup>()
        for (w in workouts) for (b in w.blocks) {
            if ((exercise != null && b.exercise != exercise) || b.sets.isEmpty()) continue
            // The block's own marker is among the opening notes but is not one of the user's.
            for (item in b.items.takeWhile { it is NoteItem }.filter { it in b.notes }) {
                val text = (item as NoteItem).text
                val key = text.trim().lowercase()
                if (key.isEmpty()) continue
                val old = map[b.exercise to key]
                map[b.exercise to key] = NoteGroup(b.exercise, key, old?.text ?: text.trim(), (old?.blocks ?: 0) + 1, w.date)
            }
        }
        map.values.toList()
    }
    // The variation a note already is: one the exercise has history under whose name is the note, with or without its
    // overall exercise in front. Those are the safe ones to move, so they come first; then the shortest notes, since
    // "Wide grip" is far more likely a variation than a sentence; then the most often written.
    val existing = remember(groups, settings, workouts) {
        groups.associateWith { g ->
            val overall = model.overallOf(g.exercise)
            val candidate = noteVariationName(overall, g.text).lowercase()
            model.variationsOf(g.exercise).firstOrNull { v ->
                v != g.exercise && model.hasHistory(v) &&
                    (v.lowercase() == candidate || v.lowercase().removePrefix(overall.lowercase()).trim().removeSurrounding("(", ")").trim() == g.key)
            }
        }
    }
    val sorted = remember(existing) {
        existing.keys.sortedWith(compareBy<NoteGroup> { existing[it] == null }.thenBy { it.key.length }.thenByDescending { it.blocks })
    }
    var moving by remember { mutableStateOf<NoteGroup?>(null) }
    moving?.let { g ->
        val overall = model.overallOf(g.exercise)
        var name by remember(g) { mutableStateOf(existing[g] ?: noteVariationName(overall, g.text)) }
        CleanDialog(
            onDismissRequest = { moving = null },
            title = { Text("Move to a variation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("${g.blocks} ${if (g.blocks == 1) "block" else "blocks"} of ${g.exercise} noted “${g.text}” become this exercise. The note stays on them. From then on they are exported under the new name.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CleanTextField(name, { name = it }, label = { Text("Variation") }, modifier = Modifier.fillMaxWidth())
                    for (v in model.variationsOf(g.exercise).filter { it != g.exercise && model.hasHistory(it) }) Text(v, Modifier.clickable { name = v }.padding(vertical = Space.xs), color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && name.trim() != g.exercise, onClick = { model.moveNoted(g.exercise, g.key, name.trim()); moving = null }) { Text("Move") }
            },
            dismissButton = { TextButton(onClick = { moving = null }) { Text("Cancel") } },
        )
    }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Notes to variations", model::back) }) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding).fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            if (groups.isEmpty()) item { EmptyState("No notes to review", "A note written at the top of an exercise in a workout is listed here, so it can become a variation of its own.") }
            else item {
                Section("") {
                    Text(
                        "Each line is a note that opens sets of an exercise, with how often it was written. Tap one that is really a variation, such as a grip, to give those sets their own exercise with its own history and PRs. Leave the others alone.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    for (g in sorted) LinkRow("“${g.text}”", "${isolated(g.exercise)}, " + (existing[g]?.let { "is already $it, " } ?: "") + "last ${prettyDay(g.last)}", "${g.blocks}×") { moving = g }
                }
            }
        }
        }
    }
}

/** What a workout came to, shown when it is finished: next to the last one of the same name, with its PRs and muscles. */
@Composable
fun SummaryScreen(model: AppModel, date: String) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val allPrs by model.prs.collectAsState()
    val programKinds = model.programPrs.collectAsState().value.kinds[date].orEmpty()
    val rule by model.oneRm.collectAsState()
    val workout = model.allWorkouts.collectAsState().value.firstOrNull { it.date == date }
    val scaleColours = LocalLook.current.scale
    val celebrate = model.flag("reward.celebrate")
    val motion = LocalMotion.current
    val targets by model.targets.collectAsState()
    // What this workout earned that has not been celebrated yet: decided once, when the workout and the targets are in.
    var reward by remember(date) { mutableStateOf<Earned?>(null) }
    var decided by remember(date) { mutableStateOf(false) }
    LaunchedEffect(workout != null, targets != null) {
        val done = workout
        val goals = targets
        if (done == null || goals == null || decided) return@LaunchedEffect
        decided = true
        if (!celebrate) return@LaunchedEffect
        val earned = withContext(Dispatchers.Default) { earnedBy(workouts, done, goals, LocalDate.now()) }
        val seen = model.rewardSeen()
        val monday = weekStart(LocalDate.parse(done.day)).toString()
        val fresh = earned.copy(
            targetHit = earned.targetHit && "week:$monday" !in seen,
            awards = earned.awards.filter { it.id !in seen },
            shield = earned.shield && "shield:$monday" !in seen,
        )
        if (!fresh.any) return@LaunchedEffect
        reward = fresh
        model.markSeen(fresh.awards.map { it.id } + listOfNotNull("week:$monday".takeIf { fresh.targetHit }, "shield:$monday".takeIf { fresh.shield }))
        if (motion) {
            model.buzz(Haptic.Heavy)
            model.platform.chime()
        }
    }
    // The top numbers count up one after another the first time this summary is shown in a session, with one light tick on the last.
    val countKey = "summary:count:$date"
    val play = remember(date) { motion && countKey !in model.seen }
    val tick = rememberTick()
    LaunchedEffect(workout != null) {
        if (workout == null || !play) return@LaunchedEffect
        delay(Motion.countUpMillis(4))
        tick()
        model.seen[countKey] = true
    }
    // The program day this workout met, if it met one, and what it earned there that has not been celebrated yet.
    val versions by model.program.collectAsState()
    var onProgram by remember(date) { mutableStateOf<ProgramOutcome?>(null) }
    var programFresh by remember(date) { mutableStateOf<Pair<List<Award>, Boolean>>(emptyList<Award>() to false) }
    LaunchedEffect(workout != null, versions.isNotEmpty()) {
        val done = workout
        if (done == null || versions.isEmpty() || onProgram != null) return@LaunchedEffect
        val outcome = withContext(Dispatchers.Default) { programOutcome(versions, workouts, done, LocalDate.now(), model::overallOf) } ?: return@LaunchedEffect
        onProgram = outcome
        if (!celebrate) return@LaunchedEffect
        val seen = model.rewardSeen()
        val week = "pweek:${outcome.monday}"
        val fresh = outcome.awards.filter { it.id !in seen } to (outcome.weekCompleted && week !in seen)
        if (fresh.first.isEmpty() && !fresh.second) return@LaunchedEffect
        programFresh = fresh
        model.markSeen(fresh.first.map { it.id } + listOfNotNull(week.takeIf { fresh.second }))
        if (motion) {
            model.buzz(Haptic.Heavy)
            model.platform.chime()
        }
    }
    // A goal this workout was the first to reach, said once (reward.seen `goal:<exercise>:<goal>`).
    var goalLines by remember(date) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(workout != null) {
        val done = workout
        if (done == null || !celebrate) return@LaunchedEffect
        val seen = model.rewardSeen()
        val rule = model.oneRm.value
        val fresh = withContext(Dispatchers.Default) {
            done.blocks.map { it.exercise }.distinct().mapNotNull { name ->
                val text = settings[name]?.goal.orEmpty()
                val (kg, reps) = parseGoal(text) ?: return@mapNotNull null
                // Commas separate the ids in the stored list.
                val id = "goal:${name.replace(',', ' ')}:$text"
                if (id in seen || goalReachedOn(model.sessionsIn(workouts, name), kg, reps, rule, model.loadTypeOf(name), bodyweights::at) != done.date) null
                else id to (name to "$name ${showWeight(kg, model.unitOf(name))} ${model.unitOf(name)} \u00d7 $reps")
            }
        }
        if (fresh.isEmpty()) return@LaunchedEffect
        goalLines = fresh.map { it.second }
        model.markSeen(fresh.map { it.first })
    }
    // Round 17 (11): a weight PR that is new to the user counts up from the previous best, once (reward.seen `prroll:...`). Worked out in the same pass
    // that first draws the PR lines (so they never show the new weight first), against what was seen when the summary opened; marked seen at once.
    val seenAtOpen = remember(date) { model.rewardSeen() }
    val rolls = remember(date, workout != null, allPrs.containsKey(date), motion) {
        val done = workout
        if (done == null || !motion || !allPrs.containsKey(date)) emptyMap()
        else prRows(listOf(done), allPrs).mapNotNull { row ->
            val w = row.set.weight ?: return@mapNotNull null
            if (PrKind.WEIGHT !in row.kinds || row.set.reps == null || model.loadTypeOf(row.exercise) != LoadType.NORMAL) return@mapNotNull null
            val before = previousBestWeight(model.sessionsIn(workouts, row.exercise), done.date)?.takeIf { it < w } ?: return@mapNotNull null
            prRollId(row).takeIf { it !in seenAtOpen }?.let { it to before }
        }.toMap()
    }
    LaunchedEffect(rolls) { if (rolls.isNotEmpty()) model.markSeen(rolls.keys) }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar(shownName(workout?.name ?: ""), model::back) }, bottomBar = {
        // 2026-12-09 (audit E-11): the page's closing action is pinned in reach, like Start on a template's page, not at the end of a long page.
        // E-1: "Undo finish" under it for ten minutes (reopens the workout as it was; the same on Home's last-workout card).
        if (workout != null) Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            MainButton("Done", model::back, Modifier.fillMaxWidth().heightIn(min = 52.dp))
            if (model.canReopen(date)) QuietButton("Undo finish", model::undoFinish, Modifier.fillMaxWidth(), summary = "Reopens the workout as it was")
        }
    }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            if (workout == null) {
                item { Section("") { Text("Saving…") } }
                return@LazyColumn
            }
            val before = workouts.lastOrNull { it.name == workout.name && it.date < workout.date }
            val volume = volumeOf(workout, model::loadOf)
            val volumeBefore = before?.let { volumeOf(it, model::loadOf) }
            // A round of a left and right exercise is one set.
            val sets = workout.workingCount
            val prs = prRows(listOf(workout), allPrs)
            fun change(now: Double, then: Double?, unit: String, step: Double = 1.0) =
                if (then == null) "" else (now - then).let { " (" + signed(roundHalfUp(it / step) * step, unit) + ")" }
            // 2026-12-09 (audit D-1): the volume's change in the profile's unit, grouped like the volume it follows ("22,024 lb (+787 lb)"), not raw kilograms.
            fun volumeChange(now: Double, then: Double?) =
                if (then == null) "" else (now - then).let { " (" + (if (kotlin.math.abs(it) < 0.5) "same" else (if (it > 0) "+" else "−") + model.volume(kotlin.math.abs(it))) + ")" }
            reward?.let { earned -> item { CelebrationBlock(model, earned) } }
            if (goalLines.isNotEmpty()) item {
                Section("") {
                    for ((exercise, line) in goalLines) {
                        Text("Goal reached: $line", Modifier.fillMaxWidth().clickable { model.open(Screen.ExerciseDetail(exercise, tab = 0)) }, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            onProgram?.let { o ->
                item {
                    androidx.compose.runtime.CompositionLocalProvider(LocalCardKey provides "page:summary:program") { Section("", onClick = { model.open(Screen.Trophies) }) {
                        Text(if (o.different == 0) "${o.label}, on program" else "${o.label}, ${plural(o.different, "exercise")} different", fontWeight = FontWeight.Bold)
                        if (programFresh.second) Text("Week on program", color = MaterialTheme.colorScheme.primary)
                        for (award in programFresh.first) Text("New badge: ${award.title}", color = MaterialTheme.colorScheme.primary)
                    } }
                }
            }
            // Sets of bodyweight and assisted lifts that have no load because no weigh-in is near the workout.
            val unweighed = workout.blocks.sumOf { b ->
                val type = model.loadTypeOf(b.exercise)
                if (type != LoadType.BODYWEIGHT && type != LoadType.ASSISTED) 0.0
                else b.sets.filter { it.type != SetType.WARMUP && model.loadOf(b.exercise, it.weight ?: 0.0, workout.date) == null }.sumOf { b.weightOf(it) }
            }
            item {
                Section("Done") {
                    Text(prettyDate(workout.date), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // Round 57 (the user: the gym "should also be shown post workout"): where it was, or Add gym, a tap from changing.
                    val gyms by model.workoutGyms.collectAsState()
                    GymLine(model, gyms[workout.date].orEmpty(), live = false) { model.setWorkoutGym(workout.date, it) }
                    // The 10th, 25th, 50th, 100th... workout of this profile says so, quietly.
                    roundWorkoutLine(workouts.indexOfFirst { it.date == workout.date } + 1)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    var note by remember(workout.date, workout.notes) { mutableStateOf(workout.notes) }
                    NoteLine(note, { note = it }, onDone = { model.setWorkoutNote(workout.date, note) })
                    // Round 63 (WO-20): the three figures are the page's content, in display size, each with its change against last time under it.
                    fun bare(s: String) = s.trim().removeSurrounding("(", ")")
                    Row(Modifier.fillMaxWidth().padding(vertical = Space.s).testTag("summary figures"), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        BigFigure("Time", countUp(play, 0, workout.durationSeconds.toDouble()) { duration(roundHalfUp(it)) }, bare(change(workout.durationSeconds / 60.0, before?.durationSeconds?.div(60.0), "min")), "time", Modifier.weight(1f))
                        BigFigure("Volume", countUp(play, 1, volume) { model.volume(it) }, bare(volumeChange(volume, volumeBefore)), "volume", Modifier.weight(1.3f)) { model.open(Screen.WorkoutDetail(workout.date)) }
                        BigFigure("Sets", countUp(play, 2, sets) { setsText(prsFigure(it)) }, bare(change(sets, before?.workingCount, "sets", 0.5)), "sets", Modifier.weight(1f))
                    }
                    // Round 56 (the user's pick): first-time PRs are grey and not counted once the lifter is seasoned, so new exercises get a line of
                    // their own here; the PR count stays as it is. A tap opens the first of them.
                    val firsts = clean.core.firstTimes(workout, allPrs[workout.date].orEmpty())
                    if (firsts.isNotEmpty()) LabelValue("First times", firsts.size.toString(), spoken = "First times, ${firsts.size}: ${firsts.joinToString()}") {
                        model.open(Screen.ExerciseDetail(firsts.first()))
                    }
                    Text(if (before == null) "The first workout under this name." else "In brackets: against ${prettyDay(before.date)}, the last time you did ${workout.name}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // The records come first, straight under the figures: they are what the lifter finished the session for.
            if (prs.isNotEmpty()) item { Section("PRs", Modifier.testTag("summary prs")) { for (row in prs) PrLine(model, row, rolls[prRollId(row)]) { model.open(Screen.ExerciseDetail(row.exercise)) } } }
            if (unweighed > 0) item {
                Text(
                    "No recent weigh-in, so ${setsText(shortNumber(unweighed))} ${if (unweighed == 1.0) "has" else "have"} no volume or 1RM. Log your weight ›",
                    Modifier.fillMaxWidth().clickable { model.logWeight() }.padding(horizontal = Space.xxxl, vertical = Space.s),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // The exercises and their sets, as the workout's page lists them, straight after the totals.
            item {
                Section("Exercises") {
                    val sets = allPrs[workout.date].orEmpty()
                    Text("Right column: estimated 1RM", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for (card in workoutCards(model, workout)) WorkoutCardSets(model, workout, card, sets, bodyweights, rule, Modifier.padding(vertical = Space.xs), program = programKinds)
                }
            }
            item { CompareLastSection(model, workout, workouts) }
            // Exercises done one side at a time: their rounds, and how far one side lagged.
            val paired = workout.blocks.withIndex().filter { it.value.paired && it.value.sets.isNotEmpty() }
            if (paired.isNotEmpty()) item {
                val firstSet = workout.blocks.runningFold(0) { n, b -> n + b.sets.size }
                Section("Left and right") {
                    for ((at, block) in paired) {
                        val open = { model.open(Screen.ExerciseDetail(block.exercise, tab = 0)) }
                        Text(block.exercise, Modifier.fillMaxWidth().clickable(onClick = open), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        RoundRows(model, block, allPrs[workout.date].orEmpty().drop(firstSet[at]).take(block.sets.size), program = programKinds.drop(firstSet[at]).take(block.sets.size), onOpen = open)
                        val lag = imbalanceOf(block, workout.date, rule, model.loadTypeOf(block.exercise), bodyweights::at)
                        if (lag != null) Text(lag.sentence(block.exercise), Modifier.fillMaxWidth().clickable(onClick = open), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Section("Muscles worked") {
                    // The figure is the week so far (Monday on), this workout included; the list under it is this workout.
                    val week = remember(workouts, workout.day) {
                        val monday = weekStart(LocalDate.parse(workout.day))
                        muscleSets(workouts.filter { weekStart(LocalDate.parse(it.day)) == monday }, null) { model.musclesOf(it) }
                    }
                    if (week.isNotEmpty()) {
                        val palette = scaleColours
                        val meaning = LocalCleanColors.current
                        // The figure can also show fatigue and strength as the Body page works them out; it starts on the sets.
                        var view by rememberSaveable { mutableStateOf("Training") }
                        val figures by model.muscleFigures.collectAsState()
                        LaunchedEffect(Unit) { model.refreshMuscles() }
                        Choice(listOf("Training", "Fatigue", "Strength"), view, { it }) { view = it }
                        val muscleOpen = { m: Muscle -> model.open(Screen.MuscleDetail(m)) }
                        val lastLine = { m: Muscle -> figures?.lastTrained?.get(m)?.let { "Last trained ${prettyDay(it.toLocalDate())}" } ?: "Never trained" }
                        when (view) {
                            "Fatigue" -> {
                                val levels = figures?.fatigue.orEmpty()
                                BodyFigure(Muscle.entries.associateWith { fatigueColour(levels[it] ?: 0.0, meaning) }, muscleOpen, peekMore = lastLine) { m -> fatigueWord(levels[m] ?: 0.0) }
                                Legend("Fatigued", listOf(meaning.fatigued), "")
                                Legend("Recovering", listOf(meaning.recovering), "")
                                Legend("Ready", listOf(meaning.ready), "")
                            }
                            "Strength" -> {
                                val strength = figures?.strength.orEmpty()
                                val last = figures?.lastTrained.orEmpty()
                                BodyFigure(strength.filterKeys { it in last }.mapValues { (_, v) -> strengthColour(v, meaning, palette) }, muscleOpen, peekMore = lastLine) { m ->
                                    strength[m]?.takeIf { m in last }?.let { "${clean.core.percentText(roundHalfUp(it * 100))} retained" } ?: "not trained"
                                }
                                Legend("Full", listOf(meaning.full) + palette.reversed(), "Faded")
                            }
                            else -> {
                                val most = week.values.max()
                                BodyFigure(week.mapValues { (_, v) -> shade(palette, v / most) }, muscleOpen, peekMore = lastLine) { m ->
                                    week[m]?.let { setsText(shortNumber(roundHalfUp(it * 10) / 10.0)) + " this week" } ?: "not trained this week"
                                }
                                Text("The figure is shaded by sets this week.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    val muscles = muscleSets(listOf(workout), null) { model.musclesOf(it) }.entries.sortedByDescending { it.value }
                    if (muscles.isEmpty()) Text("None of these exercises has muscles set.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for ((muscle, n) in muscles) LabelValue(muscle.label, setsText(shortNumber(roundHalfUp(n * 10) / 10.0))) { model.open(Screen.MuscleDetail(muscle)) }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    QuietButton("Open the workout", { model.back(); model.open(Screen.WorkoutDetail(workout.date)) }, Modifier.fillMaxWidth())
                    var sharing by remember { mutableStateOf(false) }
                    QuietButton("Share", { sharing = true }, Modifier.fillMaxWidth())
                    if (sharing) ShareWorkoutDialog(model, workout) { sharing = false }
                }
            }
        }
    }
}

/** One of the summary's three figures: its small caption, the figure large and tabular (stepping down rather than wrapping), and the change against last time in small grey. */
@Composable
private fun BigFigure(label: String, value: String, delta: String, tag: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val fit = rememberFitScale(value)
    Column(
        modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).testTag("summary figure $tag")
            .semantics(mergeDescendants = true) { contentDescription = "$label, $value" + if (delta.isNotEmpty()) ", $delta" else "" },
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value, style = fit.fitted(MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")), fontWeight = FontWeight.Bold,
            maxLines = 1, softWrap = false, onTextLayout = fit::onLayout,
        )
        if (delta.isNotEmpty()) Text(delta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/**
 * What a finished workout earned: the ring completing for a week's target, a badge flipping in like a coin, a shield, one line
 * each. It opens the trophies. Still, and silent, when animations are off.
 */
@Composable
private fun CelebrationBlock(model: AppModel, earned: Earned) {
    val motion = LocalMotion.current
    // A badge, shield or streak just earned flips in like a coin, once.
    val flip = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { if (motion) flip.animateTo(1f, Motion.coin()) }
    val accent = MaterialTheme.colorScheme.primary
    val scaled = Modifier.coin { flip.value }
    androidx.compose.runtime.CompositionLocalProvider(LocalCardKey provides "page:summary:celebration") { Section("", onClick = { model.open(Screen.Trophies) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                if (earned.targetHit) ProgressRing(1f, Modifier.size(72.dp), from = 0f) { Icon(CleanIcons.Star, null, Modifier.size(32.dp).then(scaled), tint = accent) }
                if (earned.awards.isNotEmpty()) Icon(CleanIcons.Star, null, Modifier.size(40.dp).then(scaled), tint = accent)
                if (earned.shield) Icon(CleanIcons.ShieldLine, null, Modifier.size(40.dp).then(scaled), tint = accent)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                if (earned.targetHit) Text("Target hit: ${earned.count} of ${earned.target} this week", fontWeight = FontWeight.Bold)
                for (award in earned.awards) Text("New badge: ${award.title}")
                if (earned.shield) Text("Shield earned")
            }
        }
    } }
}

/** One week of training (Monday to Sunday): its volume and counts against the eight weeks before, each muscle's sets against what has been usual and the weekly target, PRs and the workouts. */
@Composable
fun WeekScreen(model: AppModel, monday: String) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val allPrs by model.prs.collectAsState()
    var start by remember { mutableStateOf(runCatching { LocalDate.parse(monday) }.getOrDefault(LocalDate.now())) }
    val end = start.plusDays(7)
    // Round 50: worked out off the main thread from the touch that opened the page, and kept (`PageWork.kt`); the weeks either side are
    // worked out once this one is up. Null only while the touch's work finishes, when the page shows its bar alone.
    var page by remember(start) { mutableStateOf(model.weekNow(start, workouts, settings, bodyweights, allPrs)) }
    LaunchedEffect(start, workouts, settings, bodyweights, allPrs) {
        page = model.weekLater(start, workouts, settings, bodyweights, allPrs)
        model.warm(Screen.Week(start.minusWeeks(1).toString()))
        if (end <= LocalDate.now()) model.warm(Screen.Week(start.plusWeeks(1).toString()))
    }
    val pick = rememberGymPick(model, workouts)
    val atGym = remember(start, pick.gym, pick.workouts, settings, bodyweights, allPrs) { pick.gym?.let { model.makeWeek(start, pick.workouts, allPrs) } }
    val here = atGym ?: page ?: run {
        Scaffold(containerColor = pageContainer(), topBar = { BackBar("Week of ${prettyDay(start)}", model::back) }) { }
        return
    }
    val list = here.list
    // What has been usual: the eight weeks before, averaged.
    val earlier = here.earlier
    val now = here.sets
    val usual = remember(here) { here.earlierSets.mapValues { it.value / 8 } }
    val volume = here.volume
    val usualVolume = here.earlierVolume / 8
    val prs = here.prs
    val usualPrs = here.earlierPrs / 8
    val ranges by model.setRanges.collectAsState()
    val colors = LocalCleanColors.current
    val seen = remember { HashSet<String>() }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Week of ${prettyDay(start)}", model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item { DeloadHint(model, Modifier.padding(horizontal = Space.l, vertical = Space.xs)) }
            item { GymFilter(pick.gyms, pick.gym, pick.select) }
            item { PeriodNav("Week before", "Week after", end <= LocalDate.now(), { start = start.minusWeeks(1) }, { start = start.plusWeeks(1) }) }
            item {
                val time = list.sumOf { it.durationSeconds }
                val usualTime = earlier.sumOf { it.durationSeconds } / 8.0
                val usualCount = earlier.size / 8.0
                val prNow = prCount(prs)
                val has = earlier.isNotEmpty()
                val weekCut = clean.core.weekCut(start, LocalDate.now())
                val versus = "8-week average" + (if (weekCut != null) " by ${start.plusDays(weekCut - 1L).dayOfWeek.englishName()}" else "")
                PeriodHero(
                    countUpOnce(seen, "volume", 0, volume) { model.volume(it) }, if (has) percentDelta(volume, usualVolume) else null, volume >= usualVolume, versus,
                    listOf(
                        HeroStat("Workouts", countUpOnce(seen, "workouts", 1, list.size.toDouble()) { roundHalfUp(it).toString() }, if (has) workoutsDelta(list.size - usualCount) else null, list.size > usualCount, "${signed(list.size - usualCount, 1)} against the $versus"),
                        HeroStat("Time", countUpOnce(seen, "time", 2, time.toDouble()) { duration(roundHalfUp(it)) }, if (has) percentDelta(time.toDouble(), usualTime) else null, time > usualTime, "against the $versus"),
                        HeroStat("PRs", countUpOnce(seen, "prs", 3, prNow) { prsFigure(it) }, if (has && usualPrs > 0) prsDelta(prNow - usualPrs) else null, prNow > usualPrs, "${signed(prNow - usualPrs, 1)} against the $versus", note = prsSideNote(prNow)),
                    ), caption = heroCaption("the $versus"),
                )
            }
            item {
                Section("Sets per muscle") {
                    Text("The bar is this week's sets and the tick the usual week, the average of the eight before. The shaded band is the weekly target: amber under it, the accent within it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val muscles = (now.keys + usual.keys).sortedByDescending { now[it] ?: 0.0 }
                    if (muscles.isEmpty()) Text("Nothing logged in these weeks.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val scaleMax = muscles.maxOfOrNull { maxOf(now[it] ?: 0.0, usual[it] ?: 0.0, ranges[it]?.max?.toDouble() ?: 0.0) }?.times(1.1)?.coerceAtLeast(1.0) ?: 1.0
                    for (muscle in muscles) {
                        val n = now[muscle] ?: 0.0
                        val u = usual[muscle] ?: 0.0
                        val range = ranges[muscle]
                        // Against the muscle's weekly target: under is amber, within is the accent, over is quiet.
                        val state = range?.let { weeklySetState(n, it) }
                        val color = when (state) {
                            RangeState.UNDER -> colors.warmup
                            RangeState.WITHIN -> goalColor()
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val said = shortNumber(roundHalfUp(n * 10) / 10.0)
                        val usualSaid = shortNumber(roundHalfUp(u * 10) / 10.0)
                        SetsRow(
                            muscle.label, said, "${muscle.label}, ${setsText(said)}, usual $usualSaid" + (state?.let { ", " + it.name.lowercase() + " the weekly target" } ?: ""),
                            sub = "usual $usualSaid", onPress = { model.warm(Screen.MuscleDetail(muscle)) }, onClick = { model.open(Screen.MuscleDetail(muscle)) },
                        ) { m -> SetsBar(n, scaleMax, color, m, usual = u, range = range) }
                    }
                }
            }
            if (prs.isNotEmpty()) item { Section("PRs") { for (row in prs.reversed()) PrChipRow(model, row) { model.open(Screen.WorkoutDetail(row.date)) } } }
            item {
                Section("Workouts") {
                    if (list.isEmpty()) Text("None this week.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for (w in list.reversed()) LinkRow(shownName(w.name), prettyDate(w.date), duration(w.durationSeconds)) { model.open(Screen.WorkoutDetail(w.date)) }
                }
            }
        }
    }
}

/**
 * [countUp] that plays once per page open (round 20): [seen] is remembered by the page, outside its lazy list, and holds the [key]s already played, so a
 * figure scrolled out and back, or the page recomposing, shows the figure; nothing counts with animations off.
 */
@Composable
fun countUpOnce(seen: MutableSet<String>, key: String, index: Int, target: Double, text: (Double) -> String): String {
    val motion = flourishOn()
    val play = remember { motion && key !in seen }
    androidx.compose.runtime.SideEffect { seen += key }
    return countUp(play, index, target, text)
}

/** [target] counting up from 0 over [Motion.COUNT_UP], starting [Motion.COUNT_STAGGER] after number [index - 1] began, shown by [text]; the figure itself when [play] is false. */
@Composable
fun countUp(play: Boolean, index: Int, target: Double, text: (Double) -> String): String {
    val go = play && flourishOn()
    val p = remember { androidx.compose.animation.core.Animatable(if (go) 0f else 1f) }
    LaunchedEffect(Unit) { if (go) p.animateTo(1f, Motion.countUp(index)) }
    return text(target * p.value)
}
