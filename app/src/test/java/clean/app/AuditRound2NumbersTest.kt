package clean.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Profile
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.time.*
import kotlinx.datetime.LocalDate
import clean.core.rowsFor
import clean.core.shortNumber
import kotlinx.coroutines.runBlocking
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
 * Audit round 2 (2026-12-09), "numbers shown wrong or cut off": a figure is never cut or broken (the History card's 1RM, the set boxes, Previous,
 * the totals bar, the volume line), a pound profile's volume charts and change are in pounds, a warm-up has no 1RM on an exercise's History tab,
 * a blank-named workout is called "Workout", and the axis labels of a chart do not collide.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class AuditRound2NumbersTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val pulldown = "Lat Pulldown (Cable)"

    private fun workout(number: Int, date: String, name: String, vararg blocks: Pair<String, List<NewSet>>, seconds: Long = 3600) =
        rowsFor(number, date, name, seconds, blocks.map { (exercise, sets) -> NewBlock(exercise, sets) })

    private fun launch(unit: String = "kg", size: String = "Medium", rows: List<clean.core.WorkoutRow>): ActivityScenario<MainActivity> {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv("textSize", size))
            repo.dao.update(Profile(id, "Test", unit, 178.0))
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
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

    private fun nodes(): List<SemanticsNode> =
        compose.onAllNodes(SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes()

    /** The texts on screen with their layout, those that [match]. */
    private fun layouts(match: (String) -> Boolean): List<Pair<String, TextLayoutResult>> = nodes().mapNotNull { node ->
        val text = textOf(node)?.takeIf(match) ?: return@mapNotNull null
        val out = ArrayList<TextLayoutResult>()
        compose.runOnIdle { node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out) }
        out.firstOrNull()?.let { text to it }
    }

    /** Waits (in real time: the page's figures are made off the main thread) for a text that [match]es, scrolling the page's lists if it is not on screen. */
    private fun see(match: (String) -> Boolean): List<Pair<String, TextLayoutResult>> {
        repeat(40) {
            layouts(match).takeIf { it.isNotEmpty() }?.let { return it }
            Thread.sleep(100); compose.waitForIdle()
        }
        val lists = compose.onAllNodes(SemanticsMatcher("lazy list") { it.config.contains(SemanticsActions.ScrollToIndex) }, useUnmergedTree = true).fetchSemanticsNodes()
        for (index in 1..12) for (list in lists) {
            if (runCatching { compose.runOnIdle { list.config[SemanticsActions.ScrollToIndex].action!!.invoke(index) } }.isFailure) continue
            settle(300)
            layouts(match).takeIf { it.isNotEmpty() }?.let { return it }
        }
        throw AssertionError("no such text on the page; texts: " + nodes().mapNotNull { textOf(it) }.distinct().take(80))
    }

    private fun whole(shown: List<Pair<String, TextLayoutResult>>) {
        for ((text, layout) in shown) {
            assertEquals("'$text' is on more than one line", 1, layout.lineCount)
            assertFalse("'$text' is cut off", layout.hasVisualOverflow)
            assertEquals("'$text' is not drawn whole", text, layout.layoutInput.text.text)
        }
    }

    private val history = workout(
        1, "2025-12-01 10:00:00", "Push", pulldown to listOf(NewSet(SetType.NORMAL, 85.0, 10)), bench to listOf(NewSet(SetType.NORMAL, 95.0, 10)),
    )

    // R-1 (L-1): "113.3" was cut to "113." in a 44 dp column.
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.3f)
    fun aHistoryCardShowsItsEstimatedOneRepMaxWholeAtTheLargestTextSize() {
        launch(size = "Largest", rows = history)
        open(Screen.History)
        val figures = see { Regex("\\d{2,3}\\.\\d").matches(it) }
        assertTrue("both estimates are on the card: ${figures.map { it.first }}", figures.size >= 2)
        whole(figures)
    }

    @Test fun aHistoryCardShowsItsEstimatedOneRepMaxWholeAtTheDefaultTextSize() {
        launch(rows = history)
        open(Screen.History)
        whole(see { Regex("\\d{2,3}\\.\\d").matches(it) })
    }

    // R-6 and R-18: the volume stays whole on the History card's line and in the workout page's bar of totals.
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.3f)
    fun aBigVolumeInPoundsIsNotBrokenOnTheHistoryCardOrInTheTotalsBar() {
        // 200 kg x 300 = 60,000 kg, 132,277 lb or so.
        val big = workout(1, "2025-12-31 18:00:00", "Push", bench to listOf(NewSet(SetType.NORMAL, 200.0, 300)), seconds = 8100)
        launch(unit = "lb", size = "Largest", rows = big)
        open(Screen.History)
        val onCard = see { Regex("\\d{3},\\d{3}\\p{Zs}lb").matches(it) }
        whole(onCard)
        open(Screen.WorkoutDetail(model.workouts.value.first().date))
        val inBar = see { Regex("\\d{3},\\d{3}\\p{Zs}lb").matches(it) }
        for ((text, layout) in inBar) assertEquals("'$text' wraps in the totals bar", 1, layout.lineCount)
    }

    // D-1: pound profiles get pounds, labelled lb, on the routine page, Trends and the summary's change.
    private fun threeWeeksOfPush() = (0 until 3).flatMap { k ->
        val day = LocalDate.now().minusWeeks(3L - k).atTime(10, 0).format(STRONG_DATE_FORMAT)
        workout(k + 1, day, "Push", bench to listOf(NewSet(SetType.NORMAL, 100.0 + k * 20, 10)))
    }

    // The routine page has two charts: Volume (titled "Volume" since B3 UX-40) and Time (in min). This asserts the volume one.
    @Test fun aPoundProfilesRoutineChartIsInPoundsAndSaysSo() {
        launch(unit = "lb", rows = threeWeeksOfPush())
        open(Screen.Routine("Push"))
        val description = chartDescription("Volume")
        val biggest = model.workouts.value.maxOf { model.keptVolume(it) }
        assertTrue(description, description.contains("to ${shortNumber(volumeIn(biggest, "lb"))} lb"))
        assertFalse(description, description.contains("kg"))
    }

    @Test fun aPoundProfilesTrendsVolumeChartIsInPoundsAndSaysSo() {
        launch(unit = "lb", rows = threeWeeksOfPush())
        open(Screen.Trends)
        val description = chartDescription("Volume a week")
        assertTrue(description, description.contains(" lb,"))
        assertFalse(description, description.contains("kg"))
    }

    @Test fun aPoundProfilesWorkoutSummaryShowsItsVolumeChangeInPounds() {
        launch(unit = "lb", rows = threeWeeksOfPush())
        val last = model.workouts.value.last()
        open(Screen.Summary(last.date))
        // Round 63: the volume is a big figure and its change against last time is the line under it, without brackets.
        val volume = see { Regex("[\\d,]+\\p{Zs}lb").matches(it) }.first().first
        val line = see { Regex("[+\u2212][\\d,]+\\p{Zs}lb").matches(it) }.first().first
        assertFalse("$volume $line", (volume + line).contains("kg"))
    }

    /** The spoken summary of the first chart whose description starts with [start], waiting for it and scrolling the page to it. */
    private fun chartDescription(start: String): String {
        fun find() = nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() }.firstOrNull { it.startsWith(start) && it.contains("points") }
        repeat(40) { find()?.let { return it }; Thread.sleep(100); compose.waitForIdle() }
        val lists = compose.onAllNodes(SemanticsMatcher("lazy list") { it.config.contains(SemanticsActions.ScrollToIndex) }, useUnmergedTree = true).fetchSemanticsNodes()
        for (index in 1..12) for (list in lists) {
            if (runCatching { compose.runOnIdle { list.config[SemanticsActions.ScrollToIndex].action!!.invoke(index) } }.isFailure) continue
            settle(300)
            find()?.let { return it }
        }
        throw AssertionError("no chart '$start'")
    }

    // D-2: a warm-up has no 1RM on an exercise's History tab (as on the finished workout's page).
    @Test fun aWarmUpHasNoOneRepMaxOnAnExercisesHistoryTab() {
        val rows = workout(
            1, "2025-12-01 10:00:00", "Push",
            bench to listOf(NewSet(SetType.WARMUP, 20.0, 10), NewSet(SetType.NORMAL, 60.0, 5), NewSet(SetType.NORMAL, 60.0, 5), NewSet(SetType.NORMAL, 60.0, 5)),
        )
        launch(rows = rows)
        open(Screen.ExerciseDetail(bench, tab = EXERCISE_TABS.indexOf("History")))
        see { it.startsWith("1RM ") }
        val estimates = nodes().mapNotNull { textOf(it) }.count { it.startsWith("1RM ") }
        assertEquals("one 1RM for each of the three working sets, none for the warm-up", 3, estimates)
    }

    // R-7: a workout saved with a blank name is drawn as "Workout"; the stored name stays as it is.
    @Test fun aWorkoutWithABlankNameIsCalledWorkoutOnTheHistoryPageAndKeepsItsStoredName() {
        launch(rows = workout(1, "2025-12-01 10:00:00", " ", bench to listOf(NewSet(SetType.NORMAL, 60.0, 5))))
        assertEquals(" ", model.workouts.value.single().name)
        open(Screen.History)
        see { it == "Workout" }
        assertEquals(" ", model.workouts.value.single().name)
    }

    // R-2: the set boxes keep a long number on one line (it steps down in size instead of breaking inside the digits).
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.3f)
    fun aLongWeightInASetBoxStaysOnOneLineAtTheLargestTextSize() {
        launch(size = "Largest", rows = emptyList())
        go {
            model.stack.clear()
            model.putDraft(Draft("Push", System.currentTimeMillis(), listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "102.25", "12"), DraftSet(SetType.NORMAL, "12345.75", "999"))))))
            model.open(Screen.Active)
        }
        settle()
        for (value in listOf("102.25", "12", "12345.75", "999")) whole(see { it == value })
    }

    // R-3: last time's set is never cut to "84.5 kg × …".
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.3f)
    fun lastTimesSetIsNotCutOffAtTheLargestTextSize() {
        launch(size = "Largest", rows = workout(1, "2025-12-01 10:00:00", "Push", bench to listOf(NewSet(SetType.NORMAL, 102.5, 10))))
        go {
            model.stack.clear()
            model.putDraft(Draft("Push", System.currentTimeMillis(), listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL))))))
            model.open(Screen.Active)
        }
        settle()
        val previous = see { it.contains("102.5") && it.contains("10") }
        for ((text, layout) in previous) assertFalse("'$text' is cut off", layout.isLineEllipsized(layout.lineCount - 1))
    }

    // R-4: a long tag and a gym do not squeeze the note away.
    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.3f)
    fun aLongTagDoesNotSqueezeTheWorkoutNoteToNothing() {
        launch(size = "Largest", rows = rowsFor(1, "2025-12-01 10:00:00", "Push", 3600, listOf(NewBlock(bench, listOf(NewSet(SetType.NORMAL, 60.0, 5)))), "Felt strong; left shoulder tight on the last set "))
        val date = model.workouts.value.single().date
        go { model.setWorkoutTag(date, "Hypertrophy block 3 wk 2") }
        settle()
        open(Screen.WorkoutDetail(date))
        val note = see { it.startsWith("Felt strong") }.first().second
        assertTrue("the note has no room", note.size.width > 40)
    }

    // D-3, D-4, L-8: the axis labels are real data bounds, and one never lands on the goal's or the latest.
    @Test fun theAxisLabelsYieldToTheLatestValueAndTheGoalAndAreNeverCloserThanALine() {
        // y grows upwards in value: 10 px a unit.
        val y = { v: Double -> (100 - v * 10).toFloat() }
        // A goal of 78 on the lowest value 77.8: the goal wins.
        assertEquals(listOf(82.0), axisValues(82.0, 77.8, 80.0, 78.0, 13f, y))
        // Without a goal both ends are labelled; the latest hides the end it sits on.
        assertEquals(listOf(82.0, 77.8), axisValues(82.0, 77.8, 80.0, null, 13f, y))
        assertEquals(listOf(77.8), axisValues(82.0, 77.8, 82.0, null, 13f, y))
        // Two ends closer than a line: only the higher one.
        assertEquals(listOf(80.5), axisValues(80.5, 80.0, 90.0, null, 13f, y))
    }
}
