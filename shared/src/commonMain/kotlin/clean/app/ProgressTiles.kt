package clean.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clean.core.Consistency
import clean.core.DayRange
import clean.core.PrKind
import clean.core.StatsPeriod
import clean.core.WeekTotal
import clean.core.Workout
import clean.core.periodWords
import clean.core.records
import clean.core.shortNumber
import clean.core.time.*
import clean.core.weekStart
import kotlinx.datetime.LocalDate

/** What [StatisticsSection] has already worked out and the tiles show (nothing here is computed again). */
internal class TileFigures(
    val pbs: Double, val trend: String?, val daysTrained: Int, val first: LocalDate?, val years: List<Int>, val consistency: Consistency?, val range: DayRange,
)

/** How tall a tile's little picture is. */
private val PREVIEW_HEIGHT = 20.dp
/** How many whole weeks the Trends and Trophies pictures show. */
private const val PREVIEW_WEEKS = 12

/**
 * The newest lift with a record in [range] (the order Personal bests leads with: newest first): the exercise of the last block, in the newest workout, that
 * has a set which set one. [prs] is as [AppModel.prs] gives it (one set of kinds for each set, in the order of `blocks.flatMap { it.sets }`).
 */
fun latestRecordLift(workouts: List<Workout>, prs: Map<String, List<Set<PrKind>>>, range: DayRange): String? {
    for (w in workouts.asReversed()) {
        if (LocalDate.parse(w.day) !in range) continue
        val kinds = prs[w.date] ?: continue
        var at = 0
        var found: String? = null
        for (b in w.blocks) {
            var any = false
            for (set in b.sets) if ((kinds.getOrNull(at++)?.records() ?: 0) > 0) any = true
            if (any) found = b.exercise
        }
        if (found != null) return found
    }
    return null
}

/**
 * The workouts of the last [n] whole weeks, oldest first, from the first week there was a workout in (a week off is 0); the week still running is left out,
 * as Trends leaves it out of its averages, so the last four of these are the "last 4 weeks" figure Trends opens with.
 */
fun wholeWeeks(totals: List<WeekTotal>, today: LocalDate, n: Int = PREVIEW_WEEKS): List<Double> {
    val first = totals.firstOrNull()?.monday ?: return emptyList()
    val byWeek = totals.associate { it.monday to it.workouts.toDouble() }
    val thisMonday = weekStart(today)
    return (n downTo 1).mapNotNull { i -> thisMonday.minusDays(7L * i).takeIf { it >= first }?.let { byWeek[it] ?: 0.0 } }
}

/** Which days of the month [today] is in have a workout, the first day first. */
fun trainedThisMonth(workouts: List<Workout>, today: LocalDate): List<Boolean> {
    val month = today.toString().take(7)
    val days = BooleanArray(today.lengthOfMonth())
    for (i in workouts.indices.reversed()) {
        val day = workouts[i].day
        if (day.startsWith(month)) days[day.substring(8, 10).toInt() - 1] = true else if (day < month) break
    }
    return days.toList()
}

/** One of the six tiles: its page's name, its figure large with a few words after it, and (when it has one) a little live picture of the page. */
@Composable
private fun StatTile(
    title: String, figure: String, words: String, key: String, modifier: Modifier, onPress: (() -> Unit)? = null,
    picture: (@Composable ColumnScope.() -> Unit)? = null, onClick: () -> Unit,
) = MiniPage(title, "", modifier, key, onClick, onPress = onPress) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        if (figure.isNotEmpty()) RollingText(figure, "tile:$title", MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        // A tile with no figure (Explore) says its few words in the figure's place.
        if (words.isNotEmpty()) Text(words, Modifier.weight(1f, fill = false).padding(bottom = if (figure.isEmpty()) 0.dp else Space.xxs), style = if (figure.isEmpty()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = if (figure.isEmpty()) 2 else 1, overflow = TextOverflow.Ellipsis)
    }
    picture?.invoke(this)
}

/**
 * A row of dots, one for each of [on]: a filled one in the accent's quiet tone where there was training, a small faint one where there was none, the one at
 * [current] in the accent itself (a ring when it is not trained yet), and those from [future] on fainter still. Decoration: a screen reader skips it.
 */
@Composable
private fun DotStrip(on: List<Boolean>, current: Int, future: Int = Int.MAX_VALUE) {
    val accent = MaterialTheme.colorScheme.primary
    val quiet = accent.copy(alpha = 0.55f)
    val off = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    val ahead = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    Spacer(Modifier.fillMaxWidth().height(PREVIEW_HEIGHT).drawWithCache {
        val pitch = size.width / on.size.coerceAtLeast(1)
        val r = minOf(pitch * 0.36f, 3.dp.toPx())
        val ring = Stroke(1.dp.toPx())
        onDrawBehind {
            for (i in on.indices) {
                val at = Offset((i + 0.5f) * pitch, size.height / 2)
                when {
                    i == current && on[i] -> drawCircle(accent, r, at)
                    i == current -> drawCircle(accent, r - ring.width / 2, at, style = ring)
                    on[i] -> drawCircle(quiet, r, at)
                    i >= future -> drawCircle(ahead, r * 0.6f, at)
                    else -> drawCircle(off, r * 0.6f, at)
                }
            }
        }
    })
}

/**
 * Progress's pages as tiles (2026-12-10, Rohan: the plain rows under the chart looked plain), two by two: each is its page's name, its figure for the period
 * chosen above (the figures are [TileFigures], already worked out) and a small live picture from the log, and opens its page growing out of itself.
 * Personal bests and Year in review start their work as the finger lands (`PageWork.kt`).
 */
@Composable
internal fun StatTiles(model: AppModel, period: StatsPeriod, f: TileFigures) {
    val workouts by model.workouts.collectAsState()
    val prs by model.prs.collectAsState()
    val weekTotals by model.weekTotals.collectAsState()
    val today = model.today
    val latest = remember(workouts, prs, f.range, f.pbs) { if (f.pbs <= 0.0) null else latestRecordLift(workouts, prs, f.range) }
    val weeks = remember(weekTotals, today) { wholeWeeks(weekTotals, today) }
    val month = remember(workouts, today) { trainedThisMonth(workouts, today) }
    val streak = f.consistency?.streak?.length ?: 0
    val trained = remember(f.consistency) { f.consistency?.weeks?.takeLast(PREVIEW_WEEKS)?.map { it.count > 0 } ?: emptyList() }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val tiles = ArrayList<@Composable (Modifier) -> Unit>()
    tiles += { m ->
        StatTile("Personal bests", shortNumber(f.pbs), periodWords(period), "progress:stat:bests", m, onPress = { model.warm(Screen.PersonalBests) }, picture = {
            if (latest != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                Icon(CleanIcons.Sparkle, null, Modifier.size(12.dp), tint = prColor())
                Text(latest, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }) { model.open(Screen.PersonalBests) }
    }
    tiles += { m ->
        // The figure is Trends' own lead (the last four whole weeks, a week still running left out), with the headline under it and the same weeks as a line.
        val recent = weeks.takeLast(4).average()
        StatTile("Trends", if (f.trend == null || weeks.isEmpty()) "not yet" else shortNumber(roundHalfUp(recent * 10) / 10.0), if (f.trend == null || weeks.isEmpty()) "" else "a week", "progress:stat:trends", m, picture = {
            if (f.trend != null) Text(f.trend, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (f.trend != null && weeks.size >= 2) Sparkline(weeks, height = PREVIEW_HEIGHT, minSpan = 2.0)
        }) { model.open(Screen.Trends) }
    }
    tiles += { m ->
        StatTile("Trophies", streak.toString(), "week streak", "progress:stat:trophies", m, picture = {
            if (trained.isNotEmpty()) DotStrip(trained, trained.lastIndex)
        }) { model.open(Screen.Trophies) }
    }
    // Program PRs (stage B): the program followed now, or the last one, once any era has a workout; with the switch off there is no tile.
    val eraList by model.programEraList.collectAsState()
    val programNow by model.programPrs.collectAsState()
    eraList.lastOrNull()?.let { newest ->
        tiles += { m ->
            val figure = if (newest.current) shortNumber(programNow.prCount) else eraList.size.toString()
            val words = if (newest.current) "program PRs" else if (eraList.size == 1) "past era" else "past eras"
            StatTile("Program PRs", figure, words, "progress:stat:program", m, onPress = { model.warm(Screen.ProgramEras) }, picture = {
                Text(eraLine(newest.label, newest.start, newest.end, newest.current), style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }) { model.open(Screen.ProgramEras) }
        }
    }
    tiles += { m ->
        val all = period == StatsPeriod.ALL
        StatTile(
            "Calendar", if (all) (f.first?.format(LocalePattern("MMM yyyy")) ?: NONE) else f.daysTrained.toString(),
            if (all) "first workout" else if (f.daysTrained == 1) "day ${periodWords(period)}" else "days ${periodWords(period)}", "progress:stat:calendar", m,
            picture = { DotStrip(month, today.toString().substring(8, 10).toInt() - 1, today.toString().substring(8, 10).toInt()) },
        ) { model.open(Screen.Calendar()) }
    }
    tiles += { m ->
        StatTile("Explore", "", "by gym, date, exercise", "progress:stat:explore", m, picture = {
            Icon(CleanIcons.Search, null, Modifier.size(PREVIEW_HEIGHT - 4.dp), tint = muted.copy(alpha = 0.5f))
        }) { model.open(Screen.Explore) }
    }
    // Any year with a workout, newest first: its page has the other years as chips.
    if (f.years.isNotEmpty()) {
        val year = f.years.first()
        val inYear = remember(workouts, year) { workouts.count { it.day.startsWith(year.toString()) } }
        tiles += { m ->
            StatTile("Year in review", year.toString(), plural(inYear, "workout"), "progress:stat:years", m, onPress = { model.warm(Screen.YearReview(year)) }) { model.open(Screen.YearReview(year)) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        for (row in tiles.chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            // A tile left on its own (Explore, with no year to review) takes the whole row.
            for (tile in row) tile(Modifier.weight(1f).fillMaxHeight())
        }
    }
}
