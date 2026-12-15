package clean.core

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus

/*
 * Program stats (2026-12-15, program revamp stage 4; docs/domain.md "Program scores"). Everything is worked out from the stored workouts, the program's
 * templates and its eras, every time; nothing here is stored. Two scores from 0 to 100 come with short reasons, the figures of a program (how many
 * workouts, how long they take, how each lift has gone) and the 4-week check-in that gathers them.
 */

/** A score from 0 to 100 with the reasons behind it; [score] is null when there is nothing to judge yet (the reasons then say why). */
data class ProgramScore(val score: Int?, val reasons: List<String>)

private fun gap(from: String, to: String): Int = LocalDate.parse(from.take(10)).daysUntil(LocalDate.parse(to.take(10)))

private fun clamp01(x: Double) = if (x < 0.0) 0.0 else if (x > 1.0) 1.0 else x

/** The sessions a week a program of [templates] templates asks for: one go round its rotation a week, never fewer than 2 or more than 6. */
fun programPace(templates: Int): Int = templates.coerceIn(2, 6)

/** How many weeks the consistency score looks back over, at most. */
const val CONSISTENCY_WEEKS = 8

// --- Consistency ---

/**
 * The consistency score of a program over its era: [workouts] are the era's workouts of the program's templates, [order] the template names in the rotation,
 * [start] the era's first day (null before any workout) and [today] the day it is read. It looks back over the era's last [CONSISTENCY_WEEKS] weeks (all of
 * it when shorter) and is made of three parts: the sessions done against the program's own pace ([programPace], counted in rolling 7-day blocks back from
 * today, a block's surplus not making up for another's gap; weight 50), the longest break (up to the pace's own gap of `7 / pace * 2` days, at least 3, is
 * free, 14 days or more is nothing; weight 25) and how often the session after one was the next template of the order (weight 25; left out for a one-template
 * program or fewer than two sessions, the other weights then share the whole).
 */
fun consistencyScore(order: List<String>, workouts: List<Workout>, start: String?, today: String): ProgramScore {
    if (start == null || workouts.isEmpty()) return ProgramScore(null, listOf("Not trained yet"))
    val pace = programPace(order.size)
    val sorted = workouts.sortedBy { it.date }
    val span = (gap(start, today) + 1).coerceAtLeast(1)
    val windowDays = minOf(span, CONSISTENCY_WEEKS * 7)
    val from = LocalDate.parse(today.take(10)).minus(kotlinx.datetime.DatePeriod(days = windowDays - 1)).toString()
    val inWindow = sorted.filter { it.day >= from && it.day <= today.take(10) }
    // Pace: rolling blocks of 7 days back from today, the oldest one the part left over.
    var expected = 0
    var done = 0
    var block = 0
    while (block * 7 < windowDays) {
        val length = minOf(7, windowDays - block * 7)
        val quota = kotlin.math.ceil(pace * length / 7.0).toInt()
        val newest = gap(from, today.take(10)) - block * 7
        val oldest = newest - length + 1
        val count = inWindow.count { val at = gap(from, it.day); at in oldest..newest }
        expected += quota
        done += minOf(count, quota)
        block++
    }
    val pacePart = if (expected == 0) 1.0 else done.toDouble() / expected
    // Gaps: the longest stretch with no session, from the window's start and to today included.
    val days = inWindow.map { it.day }
    val marks = listOf(from) + days + listOf(today.take(10))
    val longest = (1 until marks.size).maxOf { gap(marks[it - 1], marks[it]) }
    val allowed = maxOf(3, kotlin.math.round(7.0 / pace * 2).toInt())
    val gapPart = if (longest <= allowed) 1.0 else clamp01((14.0 - longest) / (14.0 - allowed))
    // Order: the session after a template of the order should be the next one.
    var steps = 0
    var followed = 0
    if (order.size >= 2) for (i in 1 until sorted.size) {
        if (sorted[i].day < from) continue
        val at = order.indexOf(sorted[i - 1].name)
        if (at < 0) continue
        steps++
        if (sorted[i].name == order[(at + 1) % order.size]) followed++
    }
    var weight = 75.0
    var sum = 50.0 * pacePart + 25.0 * gapPart
    if (steps > 0) { weight += 25.0; sum += 25.0 * followed / steps }
    val reasons = ArrayList<String>()
    val missed = expected - done
    reasons += if (missed > 0) "Missed $missed of the last $expected sessions" else "Did all of the last $expected planned sessions"
    reasons += if (longest > allowed) "The longest break was $longest days" else "No long breaks"
    if (steps > 0) reasons += "Followed the order $followed of $steps times"
    return ProgramScore(kotlin.math.round(sum / weight * 100).toInt().coerceIn(0, 100), reasons)
}

// --- Balance ---

private val PUSH = setOf(Muscle.CHEST, Muscle.SHOULDERS, Muscle.TRICEPS)
private val PULL = setOf(Muscle.LATS, Muscle.UPPER_BACK, Muscle.TRAPS, Muscle.BICEPS)
private val UPPER = PUSH + PULL + setOf(Muscle.FOREARMS, Muscle.NECK, Muscle.ROTATOR_CUFF)
private val LOWER = setOf(Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.CALVES, Muscle.ADDUCTORS)
private val FRONT = setOf(Muscle.CHEST, Muscle.SHOULDERS, Muscle.BICEPS, Muscle.ABS, Muscle.OBLIQUES, Muscle.QUADS, Muscle.HIP_FLEXORS, Muscle.ADDUCTORS, Muscle.TIBIALIS, Muscle.SERRATUS)
private val BACK = setOf(Muscle.TRAPS, Muscle.LATS, Muscle.UPPER_BACK, Muscle.LOWER_BACK, Muscle.TRICEPS, Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.CALVES)

/** The muscles that must each get a fair share: the ones a balanced week trains. */
private val MAJOR = listOf(Muscle.CHEST, Muscle.SHOULDERS, Muscle.LATS, Muscle.UPPER_BACK, Muscle.BICEPS, Muscle.TRICEPS, Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.CALVES, Muscle.ABS)

/**
 * Working sets per muscle: [exerciseSets] is (exercise, working sets) pairs, [shares] the muscles an exercise trains with their share of each set
 * (main 1, supporting [SECONDARY_SHARE], minor [MINOR_SHARE], as the Body tab counts). Muscles with no sets are absent.
 */
fun muscleSetsOf(exerciseSets: List<Pair<String, Double>>, shares: (String) -> Map<Muscle, Double>): Map<Muscle, Double> {
    val sets = HashMap<Muscle, Double>()
    for ((exercise, n) in exerciseSets) for ((muscle, share) in shares(exercise)) sets[muscle] = (sets[muscle] ?: 0.0) + n * share
    return sets
}

/** The working sets of [workouts] as (exercise, sets) pairs for [muscleSetsOf]. */
fun workingSetsOf(workouts: List<Workout>): List<Pair<String, Double>> = workouts.flatMap { w -> w.blocks.filter { it.workingCount > 0 }.map { it.exercise to it.workingCount } }

private class Pair3(val first: String, val second: String, val one: Set<Muscle>, val other: Set<Muscle>, val full: Double)

/**
 * The balance score of [weekly] sets per muscle: how evenly the week is shared push against pull, upper against lower and front against back (each pair is
 * full marks from a ratio of 0.8, 0.6 and 0.7 of the larger side, nothing at 0.25 or less, 25 points each), and whether any of eleven main muscles gets
 * under half the median (25 points; the share of each that reaches it, averaged). A pair with no sets on either side is left out. Null with no sets at all.
 */
fun balanceScore(weekly: Map<Muscle, Double>): ProgramScore {
    if (weekly.values.sum() <= 0.0) return ProgramScore(null, listOf("No sets to judge yet"))
    fun sum(of: Set<Muscle>) = of.sumOf { weekly[it] ?: 0.0 }
    val reasons = ArrayList<String>()
    var weight = 0.0
    var total = 0.0
    for (p in listOf(Pair3("Push", "Pull", PUSH, PULL, 0.8), Pair3("Upper", "Lower", UPPER, LOWER, 0.6), Pair3("Front", "Back", FRONT, BACK, 0.7))) {
        val a = sum(p.one)
        val b = sum(p.other)
        val larger = maxOf(a, b)
        if (larger <= 0.0) continue
        val ratio = minOf(a, b) / larger
        weight += 25.0
        total += 25.0 * clamp01((ratio - 0.25) / (p.full - 0.25))
        reasons += if (ratio >= p.full) "${p.first} and ${p.second.lowercase()} are about even"
        else "${if (a < b) p.first else p.second} is ${kotlin.math.round((1 - ratio) * 100).toInt()}% below ${(if (a < b) p.second else p.first).lowercase()}"
    }
    val median = MAJOR.map { weekly[it] ?: 0.0 }.sorted()[MAJOR.size / 2]
    val low = MAJOR.filter { (weekly[it] ?: 0.0) < median / 2 }.sortedBy { weekly[it] ?: 0.0 }
    val coverage = if (median <= 0.0) 0.0 else MAJOR.sumOf { clamp01((weekly[it] ?: 0.0) / (median / 2)) } / MAJOR.size
    weight += 25.0
    total += 25.0 * coverage
    reasons += when {
        low.isEmpty() -> "No muscle is far behind the rest"
        low.size == 1 -> "${low[0].label}: far fewer sets than the rest"
        else -> "${low[0].label} and ${low[1].label.lowercase()}${if (low.size > 2) " and ${low.size - 2} more" else ""}: far fewer sets than the rest"
    }
    return ProgramScore(kotlin.math.round(total / weight * 100).toInt().coerceIn(0, 100), reasons)
}

/**
 * Sets per muscle per week of a program that has not been trained yet, from its templates: [templates] is one list of (exercise, working sets) per
 * template. One go round the rotation is taken as a week at the program's pace ([programPace]).
 */
fun weeklyFromTemplates(templates: List<List<Pair<String, Double>>>, shares: (String) -> Map<Muscle, Double>): Map<Muscle, Double> {
    if (templates.isEmpty()) return emptyMap()
    val scale = programPace(templates.size).toDouble() / templates.size
    return muscleSetsOf(templates.flatten(), shares).mapValues { it.value * scale }
}

/** Sets per muscle per week of an era's [workouts] from [start] to [today]; weeks are at least one. */
fun weeklyFromWorkouts(workouts: List<Workout>, start: String, today: String, shares: (String) -> Map<Muscle, Double>): Map<Muscle, Double> {
    val weeks = ((gap(start, today) + 1) / 7.0).coerceAtLeast(1.0)
    return muscleSetsOf(workingSetsOf(workouts), shares).mapValues { it.value / weeks }
}

/** Whether an era has enough workouts to be read for balance instead of the templates: one go round the rotation (3 at most). */
fun enoughForBalance(sessions: Int, templates: Int): Boolean = sessions >= minOf(maxOf(templates, 1), 3)

// --- Figures ---

/** Which way a series went: -1 down, 0 level, 1 up; null with too few values. Compares the average of the newer half with the older half's, within [band]. */
fun trendOf(values: List<Double>, band: Double = 0.05): Int? {
    if (values.size < 4) return null
    val half = values.size / 2
    val older = values.take(half).average()
    val newer = values.takeLast(half).average()
    if (older <= 0.0) return null
    return when {
        newer > older * (1 + band) -> 1
        newer < older * (1 - band) -> -1
        else -> 0
    }
}

/** How long a template's sessions took in a program: its number, average and trend (null with fewer than four). */
data class TemplateTime(val template: String, val sessions: Int, val averageSeconds: Long, val trend: Int?)

/** A program's own figures: [workouts] done, [perWeek], [days] since it began, how long they took and each template's. */
data class ProgramFigures(
    val workouts: Int, val perWeek: Double, val days: Int, val averageSeconds: Long, val durationTrend: Int?, val perTemplate: List<TemplateTime>,
)

/** [ProgramFigures] of an era's [workouts] from [start] (null: none yet) to [today]. Workouts logged with no time (under a minute) say nothing of duration. */
fun programFigures(workouts: List<Workout>, start: String?, today: String): ProgramFigures {
    if (start == null || workouts.isEmpty()) return ProgramFigures(0, 0.0, 0, 0, null, emptyList())
    val days = gap(start, today) + 1
    val timed = workouts.filter { it.durationSeconds >= 60 }.sortedBy { it.date }
    val perTemplate = timed.groupBy { it.name }.map { (name, list) -> TemplateTime(name, list.size, list.sumOf { it.durationSeconds } / list.size, trendOf(list.map { it.durationSeconds.toDouble() })) }
        .sortedByDescending { it.sessions }
    return ProgramFigures(
        workouts.size, workouts.size / (days / 7.0).coerceAtLeast(1.0), days,
        if (timed.isEmpty()) 0 else timed.sumOf { it.durationSeconds } / timed.size, trendOf(timed.map { it.durationSeconds.toDouble() }), perTemplate,
    )
}

/**
 * How one exercise has gone in a program: its [sessions], the heaviest weight and best estimated 1RM, the first and last estimate and the change between
 * them in percent ([gainPercent], null with fewer than two estimates). [trend] is -1, 0 or 1 by that change, within 1 percent being level.
 */
data class LiftProgress(
    val exercise: String, val sessions: Int, val bestWeight: Double?, val bestE1Rm: Double?, val firstE1Rm: Double?, val lastE1Rm: Double?, val gainPercent: Double?,
) {
    val trend: Int? get() = gainPercent?.let { if (it > 1.0) 1 else if (it < -1.0) -1 else 0 }
}

/** [LiftProgress] of each exercise of an era's [workouts], the most trained first. */
fun liftProgress(workouts: List<Workout>, rule: OneRm, loadTypeOf: (String) -> LoadType = { LoadType.NORMAL }, bodyweightAt: (String) -> Double? = { null }): List<LiftProgress> {
    val sessions = sessionsByExercise(workouts.sortedBy { it.date })
    return sessions.map { (exercise, list) ->
        val loadType = loadTypeOf(exercise)
        val progress = progressOf(list, rule, loadType, bodyweightAt)
        val estimates = progress.mapNotNull { it.estimated1Rm }
        val weights = progress.mapNotNull { it.topWeight }
        val first = estimates.firstOrNull()
        val last = estimates.lastOrNull()
        LiftProgress(
            exercise, list.size, if (loadType == LoadType.ASSISTED) weights.minOrNull() else weights.maxOrNull(), estimates.maxOrNull(), first, last,
            if (estimates.size >= 2 && first != null && first > 0.0) (last!! - first) / first * 100 else null,
        )
    }.sortedWith(compareByDescending<LiftProgress> { it.sessions }.thenBy { it.exercise })
}

// --- The 4-week check-in ---

/** Days between check-ins. */
const val CHECK_IN_DAYS = 28

/** Which check-in an era has reached: 1 after four weeks, 2 after eight; 0 before the first or for an era not started. */
fun checkInNumber(start: String?, today: String): Int = if (start == null) 0 else (gap(start, today).coerceAtLeast(0)) / CHECK_IN_DAYS

/** Whether check-in [number] is due: it has been reached and the one the user last dismissed ([seen]) is an earlier one. */
fun checkInDue(number: Int, seen: Int): Boolean = number >= 1 && number > seen

/** What a check-in says: strength gained (the mean change of the estimated 1RMs of the lifts with two or more, in percent), the two scores and the best lift. */
data class CheckIn(val number: Int, val strengthGain: Double?, val consistency: ProgramScore, val balance: ProgramScore, val bestLift: LiftProgress?)

/** The best lift of a check-in: the largest gain in estimated 1RM, else the heaviest estimate; null with none. */
fun bestLiftOf(lifts: List<LiftProgress>): LiftProgress? =
    lifts.filter { it.gainPercent != null }.maxByOrNull { it.gainPercent!! } ?: lifts.filter { it.bestE1Rm != null }.maxByOrNull { it.bestE1Rm!! }

/** The check-in of [number] from the lifts and the two scores. */
fun checkInOf(number: Int, lifts: List<LiftProgress>, consistency: ProgramScore, balance: ProgramScore): CheckIn =
    CheckIn(number, lifts.mapNotNull { it.gainPercent }.takeIf { it.isNotEmpty() }?.average(), consistency, balance, bestLiftOf(lifts))

// --- Whose workout ---

/** The eras that are [programId]'s, an era from before programs had ids being found by its label (the program's name). */
fun erasOfProgram(eras: List<ProgramEra>, programId: Long, programs: List<TrainingProgram>): List<ProgramEra> =
    eras.filter { it.start != null && programOfEra(it.programId, it.label, programs)?.id == programId }

/** The workouts [eras] hold: done on a day from an era's start up to its end and under the name of one of its templates. */
fun workoutsOfEras(eras: List<ProgramEra>, workouts: List<Workout>): List<Workout> = workouts.filter { w ->
    eras.any { it.start != null && w.day >= it.start && (it.end == null || w.day < it.end) && w.name in it.templates }
}

/** The program each workout (by its date) was done in: the one whose era holds it; workouts outside every program are absent. */
fun programOfWorkouts(eras: List<ProgramEra>, programs: List<TrainingProgram>, workouts: List<Workout>): Map<String, Long> {
    val map = HashMap<String, Long>()
    for (era in eras) {
        val id = programOfEra(era.programId, era.label, programs)?.id ?: continue
        val start = era.start ?: continue
        for (w in workouts) if (w.day >= start && (era.end == null || w.day < era.end) && w.name in era.templates) map[w.date] = id
    }
    return map
}
