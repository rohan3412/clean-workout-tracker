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
import clean.core.compareWithLast
import clean.core.decimalText
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
 * Round 53 (2026-12-04, the user's picks): the workout's pill starts its exercises' history at the touch; a finished workout's "Compared with
 * last time" is worked out from the touch and kept; Trophies shows its bar alone until the streaks are there; Home draws its tiles a frame
 * after the rest. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round53Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val exercises = listOf("Squat (Barbell)", "Bench Press (Barbell)", "Bent Over Row (Barbell)")

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Eight invented workouts over four weeks, each with the three exercises, a little heavier each time. */
    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 8) for ((e, exercise) in exercises.withIndex()) for (s in 1..2) {
                rows += WorkoutRow((w + 1).toString(), date(30L - w * 3L), "Day", "3600", exercise, s.toString(), decimalText(100.0 - e * 20 + w * 2.5), "5", "", "", "", "", "")
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 8 }
        waitReal("the records") { model.prs.value.size == 8 }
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

    private fun stats(name: String) = compose.runOnIdle {
        model.cachedExerciseStats(name, model.workouts.value, model.loadTypeOf(name), model.bodyweights.value, model.oneRm.value)
    }

    @Test fun aFingerOnTheWorkoutsPillStartsItsExercisesHistory() {
        launch()
        compose.runOnIdle { model.startFrom(model.workouts.value.last()) }
        compose.waitForIdle()
        compose.runOnIdle { model.back() }
        compose.waitForIdle()
        // A finger down on the dock's pill, held (not a tap yet): every exercise's history is started off the main thread and kept.
        val pill = compose.onAllNodes(hasContentDescription("Back to workout", substring = true)).onFirst()
        pill.performTouchInput { down(center) }
        waitReal("the exercises' history") { exercises.all { stats(it) != null } }
        pill.performTouchInput { cancel() }
        compose.waitForIdle()
        // Only a press: the workout was not opened.
        assertTrue(model.stack.none { it == Screen.Active })
        // What the cards would have worked out themselves.
        for (name in exercises) assertEquals(model.sessionsIn(model.workouts.value, name).size, stats(name)!!.sessions.size)
    }

    @Test fun aWorkoutsComparisonIsWorkedOutFromTheTouchAndKept() {
        launch()
        val all = model.allWorkouts.value
        val last = all.last()
        compose.runOnIdle { model.warm(Screen.WorkoutDetail(last.date)) }
        waitReal("the touch's work") { compose.runOnIdle { compareKey(last.date) in model.pagesKept } }
        val kept = compose.runOnIdle { model.compareNow(last, all, model.settings.value, model.oneRm.value) }!!
        val direct = compareWithLast(last, { model.sessionsIn(all, it) }, model::loadTypeOf, model.oneRm.value)
        assertEquals(direct.compared, kept.compared)
        assertEquals(direct.improved, kept.improved)
        assertEquals(direct.rows.map { it.exercise to it.verdict }, kept.rows.map { it.exercise to it.verdict })
        // Each workout was heavier than the one before, so all three improved.
        assertEquals(3, kept.improved)
        compose.runOnIdle { model.open(Screen.WorkoutDetail(last.date)) }
        compose.waitForIdle()
        assertSame(kept, compose.runOnIdle { model.compareNow(last, all, model.settings.value, model.oneRm.value) })
    }

    @Test fun aWorkoutOpenedWithoutATouchStillShowsItsComparison() {
        launch()
        val all = model.allWorkouts.value
        val last = all.last()
        assertNull(compose.runOnIdle { model.pagesKept.firstOrNull { it == compareKey(last.date) } })
        compose.runOnIdle { model.open(Screen.WorkoutDetail(last.date)) }
        compose.waitForIdle()
        assertNotNull(compose.runOnIdle { model.compareNow(last, all, model.settings.value, model.oneRm.value) })
        assertTrue(shows("3 of 3 improved"))
    }

    @Test fun trophiesNeverSaysWorkingItOut() {
        launch()
        compose.runOnIdle { model.open(Screen.Trophies) }
        var sawWorking = false
        waitReal("the streak") {
            if (shows("Working it out")) sawWorking = true
            shows("Best streak") || shows("Weekly target")
        }
        assertTrue(!sawWorking)
    }

    @Test fun homeDrawsItsTilesAFrameAfterTheRest() {
        TopFirstProbe.homeTiles = -1
        launch()
        compose.waitForIdle()
        // The first frame with workouts went without the tiles; they are in the list now (the date, Up next, Activity, the tiles, the room for the bar).
        assertEquals(0, TopFirstProbe.homeTiles)
        assertEquals(5, compose.runOnIdle { model.tabLists.getValue(Tab.Home).layoutInfo.totalItemsCount })
        assertTrue(shows("Up next") || shows("Today"))
    }
}
