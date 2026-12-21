package clean.app

import clean.core.Bodyweights
import clean.core.EraEntry
import clean.core.EraSummary
import clean.core.SlotTemplate
import clean.core.eraSummaries
import clean.core.programEras
import clean.core.Head
import clean.core.MuscleBreakdown
import clean.core.Muscle
import clean.core.MuscleExercise
import clean.core.OneRm
import clean.core.SideCredit
import clean.core.Workout
import clean.core.YearReview
import clean.core.headBreakdown
import clean.core.headSetsBySide
import clean.core.headSideWeeks
import clean.core.progressOf
import clean.core.yearReview
import clean.core.muscleBreakdown
import clean.core.muscleSets
import clean.core.muscleSetsBySide
import clean.core.muscleSideWeeks
import clean.core.time.*
import clean.core.weekStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/*
 * Round 50: what a muscle's, a week's and a month's page work out as they open (their whole history read on the main thread, in the frame
 * the page first shows) is worked out off the main thread instead, from the moment a finger lands on what opens them, as exercise pages are
 * since Round 48 (`AppModel.warm`), and kept for the next visit while the history and settings are the same.
 *
 * A page asks [pageNow] in its first frame: the kept figures if there are some, else, if the touch's work is still under way, nothing
 * for a frame or two (the page shows its bar and waits), else the figures worked out there and then, as before Round 50, so a page that
 * was not touched first (a deep link, a widget) is never blank. [pageLater] then keeps the page in step with later changes, off the main thread.
 */

/** Figures one page worked out, with the inputs they came from (compared by identity: the model hands out a new list or map on every change). */
internal class KeptPage(val inputs: List<Any?>, val value: Any)

/** A muscle's page over the Body tab's time frame: where its sets come from, by side where some of the work was left and right, and by week. [now] is when it was worked out. */
class MuscleFigures(
    val now: LocalDateTime, val parts: MuscleBreakdown, val sideCredit: SideCredit?, val sideWeeks: Map<LocalDate, SideCredit>, val weekly: List<Pair<LocalDate, Double>>,
)

/** A week's or a month's page: its workouts and the ones it is read against, with the volume, sets per muscle and PRs of each. */
class PeriodFigures(
    val list: List<Workout>, val earlier: List<Workout>, val sets: Map<Muscle, Double>, val earlierSets: Map<Muscle, Double>,
    val volume: Double, val earlierVolume: Double, val prs: List<PrRow>, val earlierPrs: Double,
)

/** How long a muscle page's figures are good for: its time frame ends now, so after a while a workout may have moved out of it. The page itself kept its first "now" while open. */
private const val MUSCLE_FRESH_MINUTES = 10L

fun muscleKey(muscle: Muscle, days: Long) = "muscle:${muscle.name}:$days"
fun weekKey(start: LocalDate) = "week:$start"
fun monthKey(month: YearMonth) = "month:$month"

@Suppress("UNCHECKED_CAST")
private fun <T : Any> AppModel.kept(key: String, inputs: List<Any?>, fresh: (T) -> Boolean): T? {
    val kept = pageCache[key] ?: return null
    if (kept.inputs.size != inputs.size || kept.inputs.indices.any { kept.inputs[it] !== inputs[it] }) return null
    return (kept.value as T).takeIf(fresh)
}

private fun AppModel.keep(key: String, inputs: List<Any?>, value: Any) {
    // What was made from an older history is dropped, so the old lists are not held on to (the first input is always the workouts). The stats list and
    // [AppModel.allWorkouts] are different lists once a tag or gym is left out; what was made from the current one of either stays (G-7).
    val history = inputs.firstOrNull()
    val current = workouts.value
    val all = allWorkouts.value
    pageCache.entries.removeAll { val h = it.value.inputs.firstOrNull(); h !== history && h !== current && h !== all }
    pageCache[key] = KeptPage(inputs, value)
}

/** The page's figures for its first frame: see the note at the top of this file. Main thread only. */
internal fun <T : Any> AppModel.pageNow(key: String, inputs: List<Any?>, fresh: (T) -> Boolean = { true }, make: () -> T): T? {
    kept(key, inputs, fresh)?.let { return it }
    if (isWarming(key)) return null
    return make().also { keep(key, inputs, it) }
}

/** The page's figures, kept or worked out off the main thread; waits for the same work begun at the touch rather than doing it twice. Called on the main thread. */
internal suspend fun <T : Any> AppModel.pageLater(key: String, inputs: List<Any?>, fresh: (T) -> Boolean = { true }, make: () -> T): T {
    kept(key, inputs, fresh)?.let { return it }
    val mine = currentCoroutineContext()[Job]
    warmingJob(key)?.takeIf { it !== mine }?.join()
    kept(key, inputs, fresh)?.let { return it }
    return withContext(Dispatchers.Default) { make() }.also { keep(key, inputs, it) }
}

private fun muscleFresh(f: MuscleFigures) = Duration.between(f.now, LocalDateTime.now()).toMinutes() < MUSCLE_FRESH_MINUTES

/** What a muscle's page shows, worked out from scratch (the work its `remember` blocks did before Round 50). */
internal fun AppModel.makeMuscle(muscle: Muscle, days: Long, workouts: List<Workout>): MuscleFigures {
    val now = LocalDateTime.now()
    val from = if (days == 0L) null else now.minusDays(days)
    val musclesOf = { name: String -> musclesOf(name) }
    val parts = muscleBreakdown(workouts, from, musclesOf, muscle)
    // Only where some of the work was left and right (otherwise the sides are the same).
    val sideCredit = if (parts.exercises.none { it.weighted != it.sets.toDouble() }) null else muscleSetsBySide(workouts, from, musclesOf)[muscle]
    val sideWeeks = if (sideCredit == null) emptyMap() else muscleSideWeeks(workouts, from, musclesOf, muscle)
    // One point per week, Monday to Sunday, weeks without the muscle included as zero.
    val byWeek = HashMap<LocalDate, Double>()
    for (w in parts.workouts) {
        val monday = parseDate(w.date)?.toLocalDate()?.let(::weekStart) ?: continue
        byWeek[monday] = (byWeek[monday] ?: 0.0) + w.counted
    }
    val weekly = byWeek.keys.minOrNull()?.let { first ->
        val weeks = ChronoUnit.WEEKS.between(first, weekStart(now.toLocalDate()))
        (0..weeks).map { first.plusWeeks(it) }.map { it to (byWeek[it] ?: 0.0) }
    }.orEmpty()
    return MuscleFigures(now, parts, sideCredit, sideWeeks, weekly)
}

fun AppModel.muscleNow(muscle: Muscle, days: Long, workouts: List<Workout>, settings: Any?): MuscleFigures? =
    pageNow(muscleKey(muscle, days), listOf(workouts, settings), ::muscleFresh) { makeMuscle(muscle, days, workouts) }

suspend fun AppModel.muscleLater(muscle: Muscle, days: Long, workouts: List<Workout>, settings: Any?): MuscleFigures =
    pageLater(muscleKey(muscle, days), listOf(workouts, settings), ::muscleFresh) { makeMuscle(muscle, days, workouts) }

/** A period's figures: the workouts whose day [inList] takes, read against those [inEarlier] takes. */
private fun AppModel.makePeriod(workouts: List<Workout>, prs: Map<String, List<Set<clean.core.PrKind>>>, inList: (String) -> Boolean, inEarlier: (String) -> Boolean): PeriodFigures {
    val list = workouts.filter { inList(it.day) }
    val earlier = workouts.filter { inEarlier(it.day) }
    val musclesOf = { name: String -> musclesOf(name) }
    return PeriodFigures(
        list, earlier, muscleSets(list, null, musclesOf), muscleSets(earlier, null, musclesOf),
        list.sumOf { keptVolume(it) }, earlier.sumOf { keptVolume(it) }, prRows(list, prs), prCount(prRows(earlier, prs)),
    )
}

/** The week from [start] (a Monday) to the Sunday, read against the eight weeks before. */
internal fun AppModel.makeWeek(start: LocalDate, workouts: List<Workout>, prs: Map<String, List<Set<clean.core.PrKind>>>): PeriodFigures {
    val from = start.toString()
    val end = start.plusDays(7).toString()
    val before = start.minusWeeks(8).toString()
    // B3 (UX-6): a week still running is read against the same weekdays of the eight before.
    val cut = clean.core.weekCut(start, LocalDate.now())
    return makePeriod(workouts, prs, { it >= from && it < end }, { it >= before && it < from && clean.core.inEarlierWeekPart(LocalDate.parse(it), start, cut) })
}

/** The calendar month [month], read against the month before. */
internal fun AppModel.makeMonth(month: YearMonth, workouts: List<Workout>, prs: Map<String, List<Set<clean.core.PrKind>>>): PeriodFigures {
    val key = month.toString()
    val earlierKey = month.minusMonths(1).toString()
    // B3 (UX-6): a month still running is read against the month before up to the same day.
    val cut = clean.core.earlierMonthCut(month, LocalDate.now())
    return makePeriod(workouts, prs, { it.startsWith(key) }, { it.startsWith(earlierKey) && (cut == null || it.substring(8, 10).toInt() <= cut) })
}

fun AppModel.weekNow(start: LocalDate, workouts: List<Workout>, settings: Any?, bodyweights: Any?, prs: Map<String, List<Set<clean.core.PrKind>>>): PeriodFigures? =
    pageNow(weekKey(start), listOf(workouts, settings, bodyweights, prs)) { makeWeek(start, workouts, prs) }

suspend fun AppModel.weekLater(start: LocalDate, workouts: List<Workout>, settings: Any?, bodyweights: Any?, prs: Map<String, List<Set<clean.core.PrKind>>>): PeriodFigures =
    pageLater(weekKey(start), listOf(workouts, settings, bodyweights, prs)) { makeWeek(start, workouts, prs) }

fun AppModel.monthNow(month: YearMonth, workouts: List<Workout>, settings: Any?, bodyweights: Any?, prs: Map<String, List<Set<clean.core.PrKind>>>): PeriodFigures? =
    pageNow(monthKey(month), listOf(workouts, settings, bodyweights, prs)) { makeMonth(month, workouts, prs) }

suspend fun AppModel.monthLater(month: YearMonth, workouts: List<Workout>, settings: Any?, bodyweights: Any?, prs: Map<String, List<Set<clean.core.PrKind>>>): PeriodFigures =
    pageLater(monthKey(month), listOf(workouts, settings, bodyweights, prs)) { makeMonth(month, workouts, prs) }

/*
 * Round 51: a muscle head's page as a muscle's above; Year in review and Personal bests, which already worked out off the main thread but
 * only once open (so each showed an empty page for that moment), from the touch too and kept. Those two never work out on the main thread:
 * a page with nothing kept shows its bar alone until [pageLater] has it.
 */

/** The figures kept for [key], or null; never works anything out. Main thread only. */
internal fun <T : Any> AppModel.pageKept(key: String, inputs: List<Any?>): T? = kept(key, inputs) { true }

/** A head's page over the Body tab's time frame: the exercises its sets come from, and by side and by week where some were left and right. */
class HeadFigures(val now: LocalDateTime, val exercises: List<MuscleExercise>, val sideCredit: SideCredit?, val sideWeeks: Map<LocalDate, SideCredit>)

fun headKey(head: Head, days: Long) = "head:${head.name}:$days"

private fun headFresh(f: HeadFigures) = Duration.between(f.now, LocalDateTime.now()).toMinutes() < MUSCLE_FRESH_MINUTES

/** What a head's page worked out in its `remember` blocks before Round 51. */
internal fun AppModel.makeHead(head: Head, days: Long, workouts: List<Workout>): HeadFigures {
    val now = LocalDateTime.now()
    val from = if (days == 0L) null else now.minusDays(days)
    val musclesOf = { name: String -> musclesOf(name) }
    val exercises = headBreakdown(workouts, from, musclesOf, head)
    val sideCredit = if (exercises.none { it.weighted != it.sets.toDouble() }) null else headSetsBySide(workouts, from, musclesOf)[head]
    val sideWeeks = if (sideCredit == null) emptyMap() else headSideWeeks(workouts, from, musclesOf, head)
    return HeadFigures(now, exercises, sideCredit, sideWeeks)
}

fun AppModel.headNow(head: Head, days: Long, workouts: List<Workout>, settings: Any?): HeadFigures? =
    pageNow(headKey(head, days), listOf(workouts, settings), ::headFresh) { makeHead(head, days, workouts) }

suspend fun AppModel.headLater(head: Head, days: Long, workouts: List<Workout>, settings: Any?): HeadFigures =
    pageLater(headKey(head, days), listOf(workouts, settings), ::headFresh) { makeHead(head, days, workouts) }

/** One year's review; [review] is null for a year with no workout. */
class YearFigures(val review: YearReview?)

fun yearKey(year: Int) = "year:$year"

internal fun AppModel.makeYear(year: Int, workouts: List<Workout>, prs: Map<String, List<Set<clean.core.PrKind>>>, bodyweights: Bodyweights, rule: OneRm) =
    YearFigures(yearReview(workouts, year, { keptVolume(it) }, { exercise, sessions -> progressOf(sessions, rule, loadTypeOf(exercise), bodyweights::at) }, prs))

fun AppModel.yearReady(year: Int, workouts: List<Workout>, prs: Map<String, List<Set<clean.core.PrKind>>>, settings: Any?, bodyweights: Bodyweights, rule: OneRm): YearFigures? =
    pageKept(yearKey(year), listOf(workouts, prs, settings, bodyweights, rule))

suspend fun AppModel.yearLater(year: Int, workouts: List<Workout>, prs: Map<String, List<Set<clean.core.PrKind>>>, settings: Any?, bodyweights: Bodyweights, rule: OneRm): YearFigures =
    pageLater(yearKey(year), listOf(workouts, prs, settings, bodyweights, rule)) { makeYear(year, workouts, prs, bodyweights, rule) }

const val BESTS_KEY = "bests"

fun AppModel.bestsReady(workouts: List<Workout>, settings: Any?, bodyweights: Bodyweights, rule: OneRm, prs: Map<String, List<Set<clean.core.PrKind>>>): BestsFigures? =
    pageKept(BESTS_KEY, listOf(workouts, settings, bodyweights, rule, prs))

suspend fun AppModel.bestsLater(workouts: List<Workout>, settings: Any?, bodyweights: Bodyweights, rule: OneRm, prs: Map<String, List<Set<clean.core.PrKind>>>): BestsFigures =
    pageLater(BESTS_KEY, listOf(workouts, settings, bodyweights, rule, prs)) { makeBests(workouts, bodyweights, rule, prs) }

/*
 * Round 53: "Compared with last time" on a finished workout's page (and the summary after one), worked out off the main thread from the touch
 * on what opens the workout (a History card, Home's Last workout tile, a calendar day's workout, a PR row), kept by workout. The first input
 * is the model's workouts, as for every kept page, so what was made from an older history is dropped.
 */
fun compareKey(date: String) = "compare:$date"

private fun AppModel.compareInputs(workout: Workout, all: List<Workout>, settings: Any?, rule: OneRm) = listOf(workouts.value, all, workout, settings, rule)

private fun AppModel.makeCompare(workout: Workout, all: List<Workout>, rule: OneRm) = clean.core.compareWithLast(workout, { sessionsIn(all, it) }, ::loadTypeOf, rule)

/** For the first frame: kept, or nothing while the touch's work is under way, or worked out there and then (a page opened another way). */
fun AppModel.compareNow(workout: Workout, all: List<Workout>, settings: Any?, rule: OneRm): clean.core.LastTimeComparison? =
    pageNow(compareKey(workout.date), compareInputs(workout, all, settings, rule)) { makeCompare(workout, all, rule) }

suspend fun AppModel.compareLater(workout: Workout, all: List<Workout>, settings: Any?, rule: OneRm): clean.core.LastTimeComparison =
    pageLater(compareKey(workout.date), compareInputs(workout, all, settings, rule)) { makeCompare(workout, all, rule) }

/*
 * Round 53, the speed goal ("every step in one frame"): Home's two estimated-1RM tiles read the whole history of the most logged lifts (every
 * session's estimate). That ran on the main thread in the frame the tiles first showed; it is now worked out off the main thread from Home's
 * first frame, kept while the history, settings, weigh-ins and 1RM rule are the same and the day has not changed.
 */
const val HOME_LIFTS_KEY = "home:lifts"

/** A lift's estimated 1RM (kg) by day, oldest first. */
class HomeLift(val name: String, val points: List<Pair<LocalDate, Double>>)

/** The lifts Home's tiles draw, with the day they were picked on ("the last twelve weeks" moves with it). */
class HomeLifts(val today: LocalDate, val lifts: List<HomeLift>)

private fun AppModel.makeHomeLifts(workouts: List<Workout>, bodyweights: Bodyweights, rule: OneRm): HomeLifts {
    val today = LocalDate.now()
    val since = today.minusDays(HOME_LIFT_DAYS.toLong()).toString()
    val lifts = liftsByFrequency(workouts, since).asSequence().map { name ->
        HomeLift(name, progressOf(sessionsIn(workouts, name), rule, loadTypeOf(name), bodyweights::at).mapNotNull { p -> p.estimated1Rm?.let { e -> parseDate(p.date)?.toLocalDate()?.let { it to e } } })
    }.filter { it.points.size >= 2 }.take(2).toList()
    return HomeLifts(today, lifts)
}

private fun homeLiftsFresh(h: HomeLifts) = h.today == LocalDate.now()

/** For the tiles' first frame: kept, or nothing while Home's own start is working them out, or worked out there and then. */
fun AppModel.homeLiftsNow(workouts: List<Workout>, settings: Any?, bodyweights: Bodyweights, rule: OneRm): HomeLifts? =
    pageNow(HOME_LIFTS_KEY, listOf(workouts, settings, bodyweights, rule), ::homeLiftsFresh) { makeHomeLifts(workouts, bodyweights, rule) }

suspend fun AppModel.homeLiftsLater(workouts: List<Workout>, settings: Any?, bodyweights: Bodyweights, rule: OneRm): HomeLifts =
    pageLater(HOME_LIFTS_KEY, listOf(workouts, settings, bodyweights, rule), ::homeLiftsFresh) { makeHomeLifts(workouts, bodyweights, rule) }

/*
 * Program PRs, stage B (2026-12-10): the Program page's eras (the running one and the past ones), each worked out like the running era's program PRs, off the main
 * thread from the touch on the Progress tile, kept while the history, the program and the templates are the same.
 */
const val PROGRAM_ERAS_KEY = "program:eras"

/** The eras of the Program page, newest last as [programEras] gives them, with their figures. */
class ProgramErasFigures(val eras: List<EraSummary>)

private fun programErasInputs(workouts: List<Workout>, entries: List<EraEntry>, live: EraEntry?, templates: List<Template>, rule: OneRm, bodyweights: Bodyweights, settings: Any?, day: String) =
    listOf(workouts, entries, live, templates, rule, bodyweights, settings)

private fun AppModel.makeProgramEras(workouts: List<Workout>, entries: List<EraEntry>, live: EraEntry?, templates: List<Template>, rule: OneRm, bodyweights: Bodyweights, day: String) =
    ProgramErasFigures(eraSummaries(workouts, programEras(entries, live, workouts, day), emptyList(), rule, ::loadTypeOf, bodyweights::at, ::slotTemplatesOf))

fun AppModel.programErasReady(workouts: List<Workout>, entries: List<EraEntry>, live: EraEntry?, templates: List<Template>, rule: OneRm, bodyweights: Bodyweights, settings: Any?, day: String): ProgramErasFigures? =
    pageKept(PROGRAM_ERAS_KEY, programErasInputs(workouts, entries, live, templates, rule, bodyweights, settings, day))

suspend fun AppModel.programErasLater(workouts: List<Workout>, entries: List<EraEntry>, live: EraEntry?, templates: List<Template>, rule: OneRm, bodyweights: Bodyweights, settings: Any?, day: String): ProgramErasFigures =
    pageLater(PROGRAM_ERAS_KEY, programErasInputs(workouts, entries, live, templates, rule, bodyweights, settings, day)) { makeProgramEras(workouts, entries, live, templates, rule, bodyweights, day) }
