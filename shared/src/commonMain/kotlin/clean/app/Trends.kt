package clean.app

import clean.core.time.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.core.shortNumber
import clean.core.weeklyTotals
import kotlinx.datetime.LocalDate

/**
 * Training week by week: how many workouts, how long, how much volume and how many working sets,
 * each as a line with a trend through it. A point opens that week's report.
 */
@Composable
fun TrendsScreen(model: AppModel) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    // Round 51: the model keeps each week's totals, worked out off the main thread whenever the workouts, load types or weigh-ins change
    // (the Home tiles read them), so the page takes those instead of adding up the whole history on the main thread as it opens. Only
    // before the model's first are there (the first moment after start-up) does it add them up itself, as before.
    val kept by model.weekTotals.collectAsState()
    val pick = rememberGymPick(model, workouts)
    // 2026-12-09 (audit D-1): the volume chart is in the profile's unit (storage stays kg), and says so.
    val unitOfVolume = model.profile.collectAsState().value?.unit ?: "kg"
    val atGym = remember(pick.gym, pick.workouts, settings, bodyweights) { pick.gym?.let { weeklyTotals(pick.workouts, model::loadOf) } }
    val weeks = atGym ?: if (kept.isNotEmpty() || workouts.isEmpty()) kept else remember(workouts, settings, bodyweights) { weeklyTotals(workouts, model::loadOf) }
    var range by model.remembered("trendRange", "365")
    val days = range.toLongOrNull() ?: 365L
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Trends", model::back) }) { padding ->
        // Opened by a tile with a chart (Volume), the page starts at that chart, so the tile's line has its own to travel to.
        val from = LocalPageCard.current
        val lines = LocalChartLines.current
        val focus = remember { TREND_TITLES.indexOfFirst { lines?.containsKey("$from/chart:$it/card") == true } }
        LazyColumn(Modifier.padding(padding).fillMaxSize(), rememberLazyListState(initialFirstVisibleItemIndex = if (focus > 0) focus + 1 else 0)) {
            item {
                GymFilter(pick.gyms, pick.gym, pick.select)
                PageSection("", Modifier.settleIn(0)) {
                    Segmented(listOf(90L, 365L, 0L), days, ::rangeLabel) { range = it.toString() }
                    // 2026-12-10 (audit D-13): the explanation is said once, here; it used to be said again under each of the four charts.
                    Text("One point a week, Monday to Sunday; a week off counts as nothing. Dashed: this week so far, left out of the trend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val shown = if (days == 0L) weeks else weeks.filter { it.monday >= LocalDate.now().minusDays(days) }
            // The week that is still running is drawn as "so far" and kept out of the trend and the averages (round 23).
            val running = shown.lastOrNull()?.let { isRunningWeek(it.monday, LocalDate.now()) } == true
            val openWeek = { day: LocalDate -> model.open(Screen.Week(day.toString())) }
            val charts = listOf(
                Triple("Workouts a week", "", shown.map { it.monday to it.workouts.toDouble() }),
                Triple("Hours a week", "h", shown.map { it.monday to roundHalfUp(it.seconds / 360.0) / 10.0 }),
                Triple("Volume a week", unitOfVolume, shown.map { it.monday to if (unitOfVolume == "lb") volumeIn(it.volume, unitOfVolume) else roundHalfUp(it.volume).toDouble() }),
                Triple("Working sets a week", "sets", shown.map { it.monday to it.sets.toDouble() }),
            )
            for ((title, unit, points) in charts) item(key = title) {
                PageSection(title, Modifier.settleIn(1 + TREND_TITLES.indexOf(title))) {
                    if (weeks.size < 3) EmptyPreview("Log ${3 - weeks.size} more ${if (weeks.size == 2) "week" else "weeks"} of workouts to see this.") { PreviewSamples.Line() }
                    // 2026-12-10 (audit D-15): one week in the period is shown, with a way to widen the range.
                    else if (points.size == 1) OnePoint(chartNumber(points[0].second, isVolumeSeries(title, unit)), unit, points[0].first, "week", if (days != 0L) ({ range = "0" }) else null)
                    else if (points.size < 3) Text("Not enough weeks in this period to draw a line.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else {
                        // 2026-12-10 (audit D-13): the section leads with its answer: the last four weeks against the average, in a figure, before the chart.
                        // The plain average and the last four weeks are of the whole weeks only.
                        val whole = if (running) points.dropLast(1) else points
                        val average = whole.map { it.second }.average()
                        val recent = whole.takeLast(4).map { it.second }.average()
                        TrendHeadline(shortNumber(roundHalfUp(recent * 10) / 10.0), unit, shortNumber(roundHalfUp(average * 10) / 10.0))
                        LineChart(points, unit, trend = true, title = title, onTap = openWeek, morph = "chart:$title", selector = RangeSelector(days, { range = it.toString() }), partialLast = running, trendUnit = if (title == "Volume a week") "$unitOfVolume a week" else TREND_WORDS[title], steps = title in TREND_COUNTS)
                    }
                }
            }
            item { Spacer(Modifier.height(96.dp)) }
        }
    }
}

/** 2026-12-10 (audit D-13): a Trends section's answer: the last four weeks' figure large, with the average beside it in grey. */
@Composable
private fun TrendHeadline(recent: String, unit: String, average: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(recent, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            if (unit.isNotEmpty()) Text(unit, Modifier.padding(bottom = Space.xxs), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Last 4 weeks, average ${withUnit(average, unit)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The four charts of Trends, in order (each one's item comes after the range choice). */
private val TREND_TITLES = listOf("Workouts a week", "Hours a week", "Volume a week", "Working sets a week")

/** The charts that count whole things, drawn as steps (B9, UX-42). */
private val TREND_COUNTS = setOf("Workouts a week", "Working sets a week")

/** What each chart counts, in words, for the trend line under it ("−0.03 workouts a week, per month"). */
private val TREND_WORDS = mapOf("Workouts a week" to "workouts a week", "Hours a week" to "h a week", "Working sets a week" to "sets a week")

/** Whether the week starting [monday] is the one [today] is in: a week still running, so its totals are not a whole week's. */
fun isRunningWeek(monday: LocalDate, today: LocalDate): Boolean = monday == clean.core.weekStart(today)
