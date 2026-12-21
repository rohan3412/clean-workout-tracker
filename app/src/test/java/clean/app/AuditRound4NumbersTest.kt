package clean.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.MeasurementEntity
import clean.app.data.Profile
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.NBSP
import clean.core.NARROW_NBSP
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.decimalText
import clean.core.rowsFor
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Audit round 4 (2026-12-10), "one way to write numbers and periods": the figure writers (volume, signed change, counts, range names), the Weight page's
 * figures following its range control, one point in a range shown as a point, and the Calendar's week column following the Time / Volume / Sets switch.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class AuditRound4NumbersTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"

    private fun launch(rows: List<clean.core.WorkoutRow> = emptyList(), weights: List<Pair<Long, Double>> = emptyList()): ActivityScenario<MainActivity> {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.update(Profile(id, "Test", "kg", 178.0))
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
            repo.dao.insertMeasurements(weights.map { (daysAgo, kg) ->
                MeasurementEntity(0, id, "weight.csv", LocalDate.now().minusDays(daysAgo).atTime(8, 0).format(STRONG_DATE_FORMAT), decimalText(kg))
            })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(60_000) { model.loaded && (rows.isEmpty() || model.workouts.value.isNotEmpty()) }
        settle()
        return scenario
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle(ms: Long = 1_000) { compose.waitForIdle(); compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }
    private fun open(screen: Screen) { go { model.stack.clear(); model.open(screen) }; settle() }
    private fun textOf(node: SemanticsNode) = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
    /** Taps the first button whose text is [text] (the semantics action, as the page is taller than the screen). */
    private fun press(text: String) {
        val node = compose.onAllNodes(androidx.compose.ui.test.hasText(text) and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().first()
        compose.runOnIdle { node.config[SemanticsActions.OnClick].action!!.invoke() }
        settle()
    }

    private fun texts(): List<String> =
        compose.onAllNodes(SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { textOf(it) }

    /** Waits for a text that [match]es (the page's figures are made off the main thread). */
    private fun see(match: (String) -> Boolean): String {
        repeat(40) { texts().firstOrNull(match)?.let { return it }; Thread.sleep(100); compose.waitForIdle() }
        throw AssertionError("no such text; texts: " + texts().distinct().take(80))
    }

    private fun lifts(n: Int, daysAgo: Long, sets: Int): List<clean.core.WorkoutRow> {
        val day = LocalDate.now().minusDays(daysAgo).atTime(10, 0).format(STRONG_DATE_FORMAT)
        return rowsFor(n, day, "Push", 3600, listOf(NewBlock(bench, List(sets) { NewSet(SetType.NORMAL, 100.0, 10) })))
    }

    @Test fun oneWayToWriteAVolumeAChangeACountAndARange() {
        launch()
        // A volume keeps its unit on its number; a count has its thousands; a change has the app's own minus, a plus, "same", the unit.
        assertEquals("12,400${NBSP}kg", volumeText(12400.0, "kg"))
        assertEquals("1,284 workouts", plural(1284, "workout"))
        assertEquals("+0.4${NBSP}kg", signed(0.4, "kg"))
        assertEquals("−0.5${NBSP}kg", signed(-0.5, "kg"))
        assertEquals("same", signed(0.001, "kg"))
        assertEquals("+3", signed(3.0, ""))
        assertEquals("+12$NARROW_NBSP%", percentDelta(112.0, 100.0))
        assertEquals("1h${NBSP}5m", duration(3900))
        assertEquals("1${NBSP}h${NBSP}5${NBSP}min", hoursMinutes(3900))
        // One name for a span: 30 days is "1M" everywhere, "Week" is left to Monday to Sunday.
        assertEquals(listOf("7D", "1M", "3M", "1Y", "All"), listOf(7L, 30L, 90L, 365L, 0L).map(::rangeLabel))
    }

    @Test fun theWeightPagesFiguresFollowItsRangeControl() {
        // 3M is the range at first: the 70 kg of 300 days ago is outside it, so it is neither the lowest nor in the average.
        launch(weights = listOf(300L to 70.0, 20L to 80.0, 5L to 82.0, 1L to 81.0))
        open(Screen.MeasurementDetail("weight.csv"))
        see { it == "80" }
        val all = texts()
        assertTrue("the highest is 82 in range: $all", "82" in all)
        assertFalse("70 kg is outside the range and is not the lowest figure: $all", "70" in all)
        assertTrue("the average is 81 over the three in range: $all", "81" in all)
        // The date is short enough for the tile: "20 May", no weekday.
        val line = see { it.contains(" · ") && it.startsWith("kg") }
        assertFalse(line, Regex("^kg · (Mon|Tue|Wed|Thu|Fri|Sat|Sun) ").containsMatchIn(line))
    }

    @Test fun oneEntryInTheRangeIsShownAsThatEntryWithAWayToWidenIt() {
        launch(weights = listOf(300L to 70.0, 200L to 71.0, 10L to 82.0))
        open(Screen.MeasurementDetail("weight.csv"))
        val line = see { it.startsWith("One entry in this period") }
        assertTrue(line, line.contains(", "))
        assertFalse("not the old sentence", texts().any { it.startsWith("Not enough entries") })
        assertTrue("its value is on the page", "82" in texts())
        // "All" widens the range to every entry: the chart and the figures come back.
        press("All")
        settle()
        see { it == "70" }
        assertFalse(texts().any { it.startsWith("One entry in this period") })
    }

    @Test fun theCalendarsWeekColumnFollowsTheMeasureTheSquaresAreShadedBy() {
        launch(rows = lifts(1, 3, sets = 3) + lifts(2, 2, sets = 2))
        val done = model.workouts.value
        val kept = { w: clean.core.Workout -> model.keptVolume(w) }
        assertEquals(duration(done.sumOf { it.durationSeconds }), weekColumnText("Time", done, kept, "kg"))
        // 100 kg x 10 x (3 + 2) sets is 5,000 kg: "5k kg" (thousands cut to a tenth, never rounded up).
        assertEquals("5k${NBSP}kg", weekColumnText("Volume", done, kept, "kg"))
        assertEquals("29.8k${NBSP}kg", weekColumnText("Volume", listOf(done[0]), { 29_899.0 }, "kg"))
        assertEquals("850${NBSP}kg", weekColumnText("Volume", listOf(done[0]), { 850.4 }, "kg"))
        assertEquals("5${NBSP}sets", weekColumnText("Sets", done, kept, "kg"))
        // On the page itself: with Sets chosen the column says sets, not hours.
        open(Screen.Calendar())
        see { Regex("\\d+h${NBSP}\\d+m|\\d+m").matches(it) }
        press("Sets")
        settle()
        see { Regex("\\d+${NBSP}sets?").matches(it) }
    }
}
