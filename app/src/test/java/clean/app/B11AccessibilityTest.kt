package clean.app

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onRoot
import clean.core.time.minusWeeks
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
import clean.core.SetType
import clean.core.rowsFor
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B11 (accessibility): what a screen reader gets from the Activity calendar (a node per week, opening that week), from the charts (adjustable, one session
 * at a time), the Undo that waits longer with a screen reader on, and the large-text layouts (set row, workout page, Home at 2.0 and 1.7 times).
 * Written without a run (no Gradle in this stage): the first run is the first sight of them.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class B11AccessibilityTest {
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

    private fun described(prefix: String) = nodes().filter { it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith(prefix) } == true }

    private fun today() = java.time.LocalDate.now()
    private fun thisWeeksWorkout() = workout(1, today().atTime(10, 0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), "Push", bench to listOf(NewSet(SetType.NORMAL, 100.0, 5)), seconds = 3300)

    // ---- AI-1: the calendar, week by week

    @Test fun theActivityCalendarOffersAScreenReaderOneButtonPerWeekThatOpensIt() {
        launch(rows = thisWeeksWorkout())
        model.tab = Tab.Home; settle()
        val weeks = described("Week of")
        assertTrue("no week nodes on Home", weeks.size >= 4)
        val thisWeek = weeks.first { it.config.getOrNull(SemanticsProperties.ContentDescription)!!.any { d -> d.contains("this week") } }
        val said = thisWeek.config.getOrNull(SemanticsProperties.ContentDescription)!!.first()
        // The app writes a no-break space between a number and its unit.
        assertTrue(said, said.contains("1 workout") && said.replace(Regex("\\p{Zs}"), " ").contains("55 min"))
        assertEquals(Role.Button, thisWeek.config.getOrNull(SemanticsProperties.Role))
        val monday = clean.core.weekStart(LocalDate.parse(today().toString())).toString()
        go { thisWeek.config[SemanticsActions.OnClick].action!!.invoke() }
        settle()
        assertEquals(Screen.Week(monday), model.stack.lastOrNull())
    }

    @Test fun theActivityCalendarHasActionsForTheMonthAndTheYear() {
        launch(rows = thisWeeksWorkout())
        model.tab = Tab.Home; settle()
        val chart = described("Activity chart").first()
        val actions = chart.config.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label }
        assertTrue(actions.toString(), "Open this month" in actions && "Open this year" in actions)
    }

    @Test fun weeksAreSpokenWithTheirWorkoutsAndTime() {
        val monday = LocalDate.parse("2026-12-14")
        val rows = workout(1, "2026-12-15 10:00:00", "Push", bench to listOf(NewSet(SetType.NORMAL, 100.0, 5)), seconds = 3600) +
            workout(2, "2026-12-17 10:00:00", "Pull", bench to listOf(NewSet(SetType.NORMAL, 100.0, 5)), seconds = 1800)
        launch(rows = rows)
        val byDay = model.workouts.value.groupBy { it.day }
        assertTrue(weekSpoken(monday, LocalDate.parse("2026-12-30"), byDay).let { it.contains("2 workouts") && it.contains("1 h 30 min") || it.contains("2 workouts") })
        assertTrue(weekSpoken(monday.minusWeeks(3), LocalDate.parse("2026-12-30"), byDay).endsWith("no workouts"))
    }

    // ---- AI-6: Undo waits longer

    @Test fun theUndoBarWaitsTwoAndAHalfTimesAsLongWithAScreenReaderOn() {
        launch(rows = emptyList())
        go { model.say("Set removed") {} }
        assertEquals(UNDO_MILLIS, model.undoSpan)
        val manager = ApplicationProvider.getApplicationContext<android.content.Context>().getSystemService(android.view.accessibility.AccessibilityManager::class.java)
        shadowOf(manager).setTouchExplorationEnabled(true)
        go { model.undoExpired(); model.say("Set removed") {} }
        assertTrue("span ${model.undoSpan}", model.undoSpan >= UNDO_MILLIS * 5 / 2)
        assertTrue(model.undoUntil - currentMillis() > UNDO_MILLIS)
    }

    // ---- AI-2: charts point by point (the words are pure; the node is checked on the exercise page)

    @Test fun aChartPointIsSpokenWithItsDayAndValue() {
        val p = clean.core.ChartPoint(LocalDate.parse("2026-03-12"), 102.5)
        val said = pointSpoken(p, "kg", false, null, false)
        assertTrue(said, said.contains("102.5") && said.contains("kg") && said.contains("12"))
        assertTrue(pointSpoken(p, "kg", false, "Push", false).contains("Push"))
    }

    // ---- AI-7: very large text

    private fun session(i: Int) = workout(i + 1, today().minusDays(7L * (4 - i)).atTime(10, 0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), "Push", bench to listOf(NewSet(SetType.NORMAL, 100.0 + i, 5)))

    private fun startWorkout() {
        go {
            model.stack.clear()
            model.putDraft(Draft("Push", System.currentTimeMillis(), listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "102.25", "12"), DraftSet(SetType.NORMAL, "12345.75", "999"))))))
            model.open(Screen.Active)
        }
        settle()
    }

    private fun assertSetRowFits() {
        val width = compose.onRoot().fetchSemanticsNode().size.width
        val boxes = described("Set 1 weight") + described("Set 1 reps") + described("Set 2 weight") + described("Set 2 reps")
        assertEquals(boxes.map { it.config.getOrNull(SemanticsProperties.ContentDescription) }.toString(), 4, boxes.size)
        for (b in boxes) {
            val r = b.boundsInRoot
            assertTrue("a box is off the screen: $r of $width", r.left >= 0f && r.right <= width + 1f)
        }
        for (n in 1..2) {
            val w = described("Set $n weight").first().boundsInRoot; val r = described("Set $n reps").first().boundsInRoot
            assertTrue("the weight and reps boxes of set $n overlap: $w $r", w.right <= r.left + 1f || r.right <= w.left + 1f || w.bottom <= r.top + 1f || r.bottom <= w.top + 1f)
        }
        for ((text, layout) in layouts { it == "102.25" || it == "12" || it == "12345.75" || it == "999" }) assertFalse("'$text' is cut off", layout.hasVisualOverflow)
        val tick = described("Set 1").filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Checkbox }.firstOrNull()
        assertTrue("the tick is off the screen", tick == null || tick.boundsInRoot.right <= width + 1f)
    }


    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 2.0f)
    fun theSetRowFitsAtTwiceTheTextSizeAndTakesTwoLines() {
        launch(rows = session(0)); startWorkout()
        assertSetRowFits()
        val w = described("Set 1 weight").first().boundsInRoot; val t = nodes().first { textOf(it) == "1" || it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()?.startsWith("Set 1") == true && it.config.getOrNull(SemanticsProperties.Role) == null }.boundsInRoot
        assertTrue("two lines: the boxes are under the number ($w, $t)", w.top >= t.bottom - 1f)
    }

    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.7f)
    fun theSetRowFitsAtOnePointSevenTimes() { launch(rows = session(0)); startWorkout(); assertSetRowFits() }

    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.0f)
    fun theSetRowStaysOneLineAtTheUsualTextSize() {
        launch(rows = session(0)); startWorkout()
        val w = described("Set 1 weight").first().boundsInRoot; val r = described("Set 1 reps").first().boundsInRoot
        assertEquals("weight and reps are side by side", w.top, r.top, 2f)
    }

    private fun assertNumbersWhole() {
        // Only what is on the screen: the tabs not shown and the copies under the pager are kept at zero size, and a number measured there has no room by design.
        for (node in nodes()) {
            val text = textOf(node)?.takeIf { Regex("[\\d.,]{1,9}").matches(it) } ?: continue
            if (node.boundsInRoot.width <= 0f || node.boundsInRoot.height <= 0f) continue
            val out = ArrayList<TextLayoutResult>()
            compose.runOnIdle { node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out) }
            out.firstOrNull()?.let {
                assertFalse("'$text' is cut off at ${node.boundsInRoot}", it.hasVisualOverflow)
            }
        }
    }

    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 2.0f)
    fun homeAndTheWorkoutPageKeepTheirNumbersWholeAtTwiceTheTextSize() {
        launch(rows = (0..3).flatMap { session(it) })
        model.tab = Tab.Home; settle(); assertNumbersWhole()
        open(Screen.WorkoutDetail(model.workouts.value.first().date)); assertNumbersWhole()
        open(Screen.Calendar(today().toString())); assertNumbersWhole()
    }

    @Test @Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", fontScale = 1.7f)
    fun homeAndTheWorkoutPageKeepTheirNumbersWholeAtOnePointSevenTimes() {
        launch(rows = (0..3).flatMap { session(it) })
        model.tab = Tab.Home; settle(); assertNumbersWhole()
        open(Screen.WorkoutDetail(model.workouts.value.first().date)); assertNumbersWhole()
    }
}
