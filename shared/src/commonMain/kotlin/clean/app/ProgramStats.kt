package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.LocalCleanColors
import clean.core.CheckIn
import clean.core.LiftProgress
import clean.core.Muscle
import clean.core.OneRm
import clean.core.ProgramEra
import clean.core.ProgramFigures
import clean.core.ProgramScore
import clean.core.TrainingProgram
import clean.core.Workout
import clean.core.balanceScore
import clean.core.checkInNumber
import clean.core.checkInOf
import clean.core.consistencyScore
import clean.core.enoughForBalance
import clean.core.erasOfProgram
import clean.core.liftProgress
import clean.core.programFigures
import clean.core.shortNumber
import clean.core.weeklyFromTemplates
import clean.core.weeklyFromWorkouts
import clean.core.workoutsOfEras
import clean.core.SetType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/*
 * Stage 4 of the program revamp (2026-12-15): the program's two scores as rings with their reasons, its figures, and the 4-week check-in. The sums are core's
 * (`ProgramScores.kt`); this file gathers what they read from the app's state and draws it. Nothing here is stored but the dismissed check-in (kv).
 */

/** Everything the program page and the check-in say about [program], worked out once from the stored workouts, the era list and the program's templates. */
class ProgramReport(
    val figures: ProgramFigures, val consistency: ProgramScore, val balance: ProgramScore, val lifts: List<LiftProgress>, val weekly: Map<Muscle, Double>,
    val workouts: List<Workout>, val checkIn: CheckIn?,
)

/**
 * The report of [program]: its figures and lifts over all its eras (since it began), the consistency score of its latest era and the balance score from the
 * era's sets per muscle per week once it has a round of workouts, else from its templates.
 */
fun programReport(
    model: AppModel, program: TrainingProgram, templates: List<Template>, workouts: List<Workout>, eras: List<ProgramEra>, programs: List<TrainingProgram>, rule: OneRm,
    bodyweights: clean.core.Bodyweights, today: LocalDate,
): ProgramReport {
    val mine = erasOfProgram(eras, program.id, programs)
    val order = programOrder(templates, program.id)
    val since = mine.firstOrNull()?.start
    val all = workoutsOfEras(mine, workouts)
    val latest = mine.lastOrNull()
    val own = if (latest == null) emptyList() else workoutsOfEras(listOf(latest), workouts)
    val day = today.toString()
    val consistency = consistencyScore(order.map { it.name }, own, latest?.start, day)
    val shares = { e: String -> model.musclesOf(e).shares }
    val weekly = if (latest?.start != null && enoughForBalance(own.size, order.size)) weeklyFromWorkouts(own, latest.start!!, day, shares)
    else weeklyFromTemplates(order.map { t -> t.blocks.map { b -> b.exercise to b.sets.count { it != SetType.WARMUP }.toDouble() } }, shares)
    val balance = balanceScore(weekly)
    val lifts = liftProgress(all, rule, model::loadTypeOf, bodyweights::at)
    val number = checkInNumber(latest?.start, day)
    return ProgramReport(programFigures(all, since, day), consistency, balance, lifts, weekly, all, if (number >= 1) checkInOf(number, lifts, consistency, balance) else null)
}

/** The arrow for a trend: up, down or level; empty with none. */
internal fun trendArrow(trend: Int?): String = when (trend) { 1 -> "↑"; -1 -> "↓"; 0 -> "→"; else -> "" }

/** The arrow's words, for a screen reader. */
internal fun trendSpoken(trend: Int?): String = when (trend) { 1 -> "up"; -1 -> "down"; 0 -> "level"; else -> "no trend yet" }

@Composable
private fun trendColor(trend: Int?) = when (trend) { 1 -> LocalCleanColors.current.done; -1 -> LocalCleanColors.current.failure; else -> MaterialTheme.colorScheme.onSurfaceVariant }

/** "+8%", "−3%", "0%": a change in percent as a person reads it. */
internal fun percentText(value: Double): String {
    val n = roundHalfUp(value)
    return if (n > 0) "+$n%" else if (n < 0) "−${-n}%" else "0%"
}

/** The time since a program began: "5 weeks", "12 days", "today". */
internal fun sinceText(days: Int): String = if (days >= 14) plural(days / 7, "week") else if (days <= 1) "today" else plural(days, "day")

/** A score as the ring's number: "82", or a dash when there is none yet. */
internal fun scoreText(score: ProgramScore): String = score.score?.toString() ?: "–"

/** One score as a ring with its number in the middle and its name under it; a tap [onClick] shows its reasons. */
@Composable
fun ScoreRing(name: String, score: ProgramScore, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ink = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier.clickable(onClick = onClick).padding(Space.s).testTag("ring $name")
            .semantics(mergeDescendants = true) { contentDescription = "$name ${score.score?.let { "$it out of 100" } ?: "not scored yet"}. Tap for the reasons" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        ProgressRing((score.score ?: 0) / 100f, Modifier.size(88.dp), color = MaterialTheme.colorScheme.primary, stroke = 8.dp) {
            Text(scoreText(score), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ink)
        }
        Text(name, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

/** The two rings side by side; the one tapped shows its reasons under them, a second tap hides them. */
@Composable
internal fun ScoreRings(report: ProgramReport) {
    var open by remember { mutableStateOf<String?>(null) }
    Section("Scores") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ScoreRing("Consistency", report.consistency, open == "Consistency", Modifier.weight(1f)) { open = if (open == "Consistency") null else "Consistency" }
            ScoreRing("Balance", report.balance, open == "Balance", Modifier.weight(1f)) { open = if (open == "Balance") null else "Balance" }
        }
        val shown = when (open) { "Consistency" -> report.consistency; "Balance" -> report.balance; else -> null }
        if (shown == null) Text(scoreHint(report.consistency != null && report.balance != null), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else Column(Modifier.testTag("reasons $open"), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Caption("Why ${open!!.lowercase()} is ${scoreText(shown)}")
            for (r in shown.reasons) Text(r)
        }
    }
}

/** The program's check-in as lines: how long it has been, the strength gained, the two scores and the best lift. */
@Composable
internal fun CheckInLines(model: AppModel, check: CheckIn) {
    LabelValue("Strength gained", check.strengthGain?.let { percentText(it) } ?: "Not enough sessions yet")
    LabelValue("Consistency", scoreText(check.consistency))
    LabelValue("Balance", scoreText(check.balance))
    val best = check.bestLift
    LabelValue("Best lift", if (best == null) "None yet" else best.exercise + (best.gainPercent?.let { " " + percentText(it) } ?: ""), onClick = best?.let { { model.open(Screen.ExerciseDetail(it.exercise)) } })
}

/** A lift as a line: its name and sessions, the heaviest weight and best estimated 1RM, and an arrow with the change since the program began. */
@Composable
internal fun LiftLine(model: AppModel, lift: LiftProgress) {
    val unit = model.shownUnitOf(lift.exercise)
    val words = listOfNotNull(lift.bestWeight?.let { "best ${showWeight(it, unit)} $unit" }, lift.bestE1Rm?.let { "1RM ${showEstimate(it, unit)} $unit" }).joinToString(" · ")
    Row(
        Modifier.fillMaxWidth().clickable { model.open(Screen.ExerciseDetail(lift.exercise)) }.padding(vertical = Space.xs)
            .semantics(mergeDescendants = true) { contentDescription = "${lift.exercise}, $words, ${lift.gainPercent?.let { percentText(it) + ", " }.orEmpty()}${trendSpoken(lift.trend)}" },
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(lift.exercise)
            Text(words.ifEmpty { plural(lift.sessions, "session") }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        lift.gainPercent?.let { Text(percentText(it), Modifier.padding(start = Space.s), style = MaterialTheme.typography.bodySmall, color = trendColor(lift.trend)) }
        Text(trendArrow(lift.trend), Modifier.padding(start = Space.s), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = trendColor(lift.trend))
    }
}

/** The sections of a program's stats under its rotation: check-in, figures, time, progress and sets per muscle per week. */
@Composable
internal fun ProgramStatsSections(model: AppModel, report: ProgramReport, program: TrainingProgram) {
    val f = report.figures
    if (report.checkIn != null) Section("Check-in", Modifier.testTag("program check-in")) {
        Text("${program.name}, ${plural(report.checkIn.number * 4, "week")} in", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        CheckInLines(model, report.checkIn)
    }
    if (f.workouts == 0) {
        Section("Stats") { Text("Nothing to count until a workout from this program is done.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else {
        Section("Since it began") {
            LabelValue("Workouts done", f.workouts.toString())
            LabelValue("Per week", shortNumber(roundHalfUp(f.perWeek * 10) / 10.0))
            LabelValue("Since it began", sinceText(f.days))
        }
        if (f.averageSeconds > 0) Section("Time") {
            LabelValue("Average", duration(f.averageSeconds) + if (f.durationTrend != null) " ${trendArrow(f.durationTrend)}" else "", spoken = "Average ${duration(f.averageSeconds)}, ${if (f.durationTrend == null) "no trend yet" else "taking " + (if (f.durationTrend == 1) "longer" else if (f.durationTrend == -1) "less time" else "about the same time")}")
            for (t in f.perTemplate) LabelValue(t.template, duration(t.averageSeconds) + if (t.trend != null) " ${trendArrow(t.trend)}" else "")
            Text("The arrow compares the newer half of the sessions with the older half.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (report.lifts.isNotEmpty()) Section("Progress") {
            for (lift in report.lifts.take(12)) LiftLine(model, lift)
            Text("Best weight and estimated 1RM since the program began; the arrow is the change in estimated 1RM from the first session to the last.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    val muscles = report.weekly.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }
    if (muscles.isNotEmpty()) Section("Sets per muscle per week") {
        for ((m, sets) in muscles) LabelValue(m.label, setsText(shortNumber(roundHalfUp(sets * 10) / 10.0))) { model.open(Screen.MuscleDetail(m)) }
        Text(if (f.workouts == 0) "From the templates, one go round the rotation a week." else "From the workouts done in the program.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Home's card for the 4-week check-in: shown once when due; "Keep going" dismisses it, "Open program" goes to the program page. */
@Composable
fun CheckInCard(model: AppModel, due: AppModel.CheckInDue) {
    val templates by model.templates.collectAsState()
    val workouts by model.workouts.collectAsState()
    val eras by model.allEras.collectAsState()
    val programs by model.programs.collectAsState()
    val rule by model.oneRm.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val report = remember(due.program, templates, workouts, eras, programs, rule, bodyweights) { programReport(model, due.program, templates, workouts, eras, programs, rule, bodyweights, model.today) }
    Section("", Modifier.testTag("check-in card"), card = true) {
        Caption("4-week check-in")
        Text("${due.program.name}, ${plural(due.number * 4, "week")} in", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        report.checkIn?.let { CheckInLines(model, it) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            QuietButton("Keep going", { model.dismissCheckIn(due) }, Modifier.weight(1f))
            MainButton("Open program", { model.dismissCheckIn(due); model.open(Screen.ProgramPage(due.program.id)) }, Modifier.weight(1f))
        }
    }
}
