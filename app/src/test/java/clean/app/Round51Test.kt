package clean.app

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.headBreakdown
import clean.core.progressOf
import clean.core.time.*
import clean.core.weeklyTotals
import clean.core.yearReview
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 51 (2026-12-04, the user's picks): a muscle head's page, a year's review and Personal bests work out what they show from the
 * touch and keep it; Trends takes the model's weekly totals; the body figure starts a muscle's page as a finger lands on it; the speed
 * check keeps its runs and reads each line against the last. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round51Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val squat = "Squat (Barbell)"
    private val row = "Bent Over Row (Barbell)"

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Ten invented workouts over five weeks: bench and squat each time, rows every other time; [kv] is stored before the app starts. */
    private fun launch(kv: Map<String, String> = emptyMap(), extra: String? = null) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            for ((k, v) in kv) repo.dao.put(Kv(k, v))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 10) {
                val exercises = (if (w % 2 == 0) listOf(bench, squat, row) else listOf(bench, squat)) + listOfNotNull(extra)
                for ((e, exercise) in exercises.withIndex()) for (s in 1..3) {
                    rows += WorkoutRow((w + 1).toString(), date(33L - w * 3L), "Day", "3600", exercise, s.toString(), decimalText(50.0 + (w * 7 % 5) * 2.5 + e * 20), (6 + s).toString(), "", "", "", "", "")
                }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 10 }
        waitReal("the records") { model.prs.value.size == 10 }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun shows(text: String) = compose.onAllNodesWithText(text, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun aHeadPageWorkedOutAtTheTouchIsWhatItWorkedOutItself() {
        // An incline press names a head (the upper chest); the flat bench press names none.
        launch(extra = "Incline Bench Press (Barbell)")
        val head = model.musclesOf("Incline Bench Press (Barbell)").heads.keys.first()
        val days = model.muscleDays
        compose.runOnIdle { model.warm(Screen.HeadDetail(head)) }
        // The touch's work runs off the main thread and is kept when done.
        waitReal("the touch's work") { compose.runOnIdle { headKey(head, days) in model.pagesKept } }
        val f = compose.runOnIdle { model.headNow(head, days, model.workouts.value, model.settings.value) }!!
        val from = if (days == 0L) null else f.now.minusDays(days)
        val direct = headBreakdown(model.workouts.value, from, { model.musclesOf(it) }, head)
        assertTrue(direct.isNotEmpty())
        assertEquals(direct.map { it.name to it.counted }, f.exercises.map { it.name to it.counted })
        compose.runOnIdle { model.open(Screen.HeadDetail(head)) }
        compose.waitForIdle()
        assertSame(f, compose.runOnIdle { model.headNow(head, days, model.workouts.value, model.settings.value) })
        assertTrue(shows("What makes up these sets") || shows(head.group.label))
    }

    @Test fun aYearsReviewIsReadyFromTheTouchAndNeverSaysNoWorkouts() {
        launch()
        val year = LocalDate.parse(model.workouts.value.last().day).year
        // Opened with nothing ready: the bar alone, never "No workouts in", until the figures are there.
        compose.runOnIdle { model.open(Screen.YearReview(year)) }
        var sawNoWorkouts = false
        waitReal("the review") {
            if (shows("No workouts in")) sawNoWorkouts = true
            shows("in training")
        }
        assertTrue("the page said there were no workouts while it was working", !sawNoWorkouts)
        val ready = compose.runOnIdle { model.yearReady(year, model.workouts.value, model.prs.value, model.settings.value, model.bodyweights.value, model.oneRm.value) }
        assertNotNull(ready)
        val rule = model.oneRm.value
        val bodyweights = model.bodyweights.value
        val direct = yearReview(model.workouts.value, year, { model.keptVolume(it) }, { e, s -> progressOf(s, rule, model.loadTypeOf(e), bodyweights::at) }, model.prs.value)
        assertEquals(direct!!.totals.workouts, ready!!.review!!.totals.workouts)
        assertEquals(direct.totals.volume, ready.review!!.totals.volume, 1e-9)
        // Back and in again: the same figures, kept.
        compose.runOnIdle { model.back(); model.warm(Screen.YearReview(year)) }
        assertSame(ready, compose.runOnIdle { model.yearReady(year, model.workouts.value, model.prs.value, model.settings.value, model.bodyweights.value, model.oneRm.value) })
    }

    @Test fun personalBestsAreReadyFromTheTouchAndFollowADelete() {
        launch()
        compose.runOnIdle { model.warm(Screen.PersonalBests) }
        var ready: BestsFigures? = null
        waitReal("the bests") { ready = compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) }; ready != null }
        assertEquals(setOf(bench, squat, row), ready!!.liftNames.toSet())
        assertTrue(ready!!.months.isNotEmpty())
        assertNotNull(ready!!.top)
        compose.runOnIdle { model.open(Screen.PersonalBests) }
        compose.waitForIdle()
        assertTrue(shows(bench))
        assertTrue(!shows("Log a set with weight and reps"))
        // A delete: the page follows, and the bests are worked out again for the new history.
        val last = model.workouts.value.last()
        compose.runOnIdle { model.deleteWorkout(last.date) }
        waitReal("the delete") { model.workouts.value.size == 9 && model.prs.value.size == 9 }
        waitReal("the bests again") {
            compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) } != null
        }
    }

    @Test fun trendsTakesTheModelsWeeklyTotals() {
        launch()
        waitReal("the weekly totals") { model.weekTotals.value.isNotEmpty() }
        assertEquals(weeklyTotals(model.workouts.value, model::loadOf), model.weekTotals.value)
        compose.runOnIdle { model.open(Screen.Trends) }
        compose.waitForIdle()
        assertTrue(shows("Workouts a week"))
        assertTrue(!shows("more weeks of workouts"))
    }


    @Test fun aFingerOnTheFigureStartsItsMusclesPageAndATapStillShowsItsTip() {
        launch()
        waitReal("the body figures") { model.muscleSetCounts.value.isNotEmpty() && model.muscleFigures.value != null }
        compose.runOnIdle { model.open(Screen.Body) }
        compose.waitForIdle()
        // The Body page's own figure (its description starts "Body figure:", the cards' "Body figure,").
        fun figure() = compose.onAllNodes(hasContentDescription("Body figure:", substring = true), useUnmergedTree = true).onFirst()
        fun started() = compose.runOnIdle { (model.pagesKept + model.pagesUnderWay).filter { it.startsWith("muscle:") || it.startsWith("head:") } }
        assertEquals(emptyList<String>(), started())
        // A finger down on the front view's side, under the chest, and held (not a tap yet): the serratus's page starts then.
        val at = { w: Float, h: Float -> androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.3f) }
        figure().performTouchInput { down(at(width.toFloat(), height.toFloat())) }
        compose.waitForIdle()
        assertEquals(listOf("muscle:SERRATUS:${model.muscleDays}"), started())
        figure().performTouchInput { cancel() }
        compose.waitForIdle()
        // Only a press: no page opened.
        assertEquals(listOf<Screen>(Screen.Body), model.stack.toList())
        // A tap there still shows the muscle's tip card (its sets), as before Round 51, and opens nothing.
        figure().performTouchInput { down(at(width.toFloat(), height.toFloat())); up() }
        compose.waitForIdle()
        assertEquals(listOf<Screen>(Screen.Body), model.stack.toList())
        assertTrue(shows("Serratus"))
    }

    @Test fun theSpeedCheckKeepsItsRunsAndReadsEachLineAgainstTheLast() {
        val earlier = "@2026-12-03T09:15\nClean 1.1.0, an invented phone\nStart-up: 1000 ms to the first full screen, when the app last started from scratch\nOpening this week: slowest frame 61 ms (the app's own part at most 20 ms), 1 of 30 frames late"
        launch(mapOf(SPEED_RUNS to earlier))
        compose.runOnIdle { model.tab = Tab.Profile; model.open(Screen.Settings) }
        compose.runOnIdle { model.checkSpeed() }
        waitReal("the check's lines", 180_000) { model.speedReport != null }
        val report = model.speedReport!!
        assertTrue(report, report.lines()[1] == "Last time is the check of 3 Dec, 09:15.")
        assertTrue(report, report.lines().any { it.startsWith("Start-up:") && it.endsWith("(last time 1000 ms)") })
        // Kept: this run first, then the one before.
        waitReal("the run stored") { speedRuns(model.options.value[SPEED_RUNS]).size == 2 }
        val runs = speedRuns(model.options.value[SPEED_RUNS])
        assertEquals(earlier, runs[1])
        assertEquals(report, againstLast(runs, 0))
    }

    @Test fun aLineIsReadAgainstTheSameStepOfTheRunBefore() {
        val older = "@2026-12-01T20:00\nhead\nStart-up: 1200 ms to the first full screen\nOpening Quads: slowest frame 90 ms (the app's own part at most 30 ms), 2 of 10 frames late"
        val newer = "@2026-12-02T20:00\nhead\nStart-up: 1100 ms to the first full screen\nOpening Quads: slowest frame 70 ms (the app's own part at most 20 ms), 1 of 10 frames late\nOpening Chest: no frames drawn"
        assertEquals(
            "head\nLast time is the check of 1 Dec, 20:00.\nStart-up: 1100 ms to the first full screen (last time 1200 ms)\n" +
                "Opening Quads: slowest frame 70 ms (the app's own part at most 20 ms), 1 of 10 frames late (last time 90 ms, 2 late)\nOpening Chest: no frames drawn",
            againstLast(listOf(newer, older), 0),
        )
        // The first run on a phone is shown as it is.
        assertEquals("head\nStart-up: 1200 ms to the first full screen\nOpening Quads: slowest frame 90 ms (the app's own part at most 30 ms), 2 of 10 frames late", againstLast(listOf(older), 0))
        // Stored runs are split where one ends and the next begins.
        assertEquals(listOf("a", "b"), speedRuns("a\n\u001E\nb"))
        assertEquals(emptyList<String>(), speedRuns(null))
    }
}
