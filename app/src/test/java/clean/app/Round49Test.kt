package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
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
import clean.core.prsOf
import clean.core.time.*
import clean.core.volumeOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 49 (2026-12-04, the user's picks): after a change the records are judged again only for the exercises it touched, the totals add up
 * kept volumes, and the speed check in About and help puts everything back as it was. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round49Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private lateinit var repo: Repo
    private var profile = 0L
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val squat = "Squat (Barbell)"
    private val row = "Bent Over Row (Barbell)"

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Eight invented workouts: bench and squat each time, rows every other time, the weights rising and falling. */
    private fun launch() {
        runBlocking {
            repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 8) {
                val exercises = if (w % 2 == 0) listOf(bench, squat, row) else listOf(bench, squat)
                for ((e, exercise) in exercises.withIndex()) for (s in 1..2) {
                    rows += WorkoutRow((w + 1).toString(), date(40L - w * 4L), "Day", "3600", exercise, s.toString(), decimalText(50.0 + (w * 7 % 5) * 2.5 + e * 20), (6 + s).toString(), "", "", "", "", "")
                }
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

    private fun fullPass() = prsOf(model.workouts.value, model.oneRm.value, model::loadTypeOf, model.bodyweights.value::at)

    @Test fun aDeleteAndAnOldWorkoutAddedJudgeOnlyWhatChanged() {
        launch()
        val before = model.prsRedoneInPart
        // A workout in the middle deleted: the records after it are judged again, the same as a full pass.
        compose.runOnIdle { model.deleteWorkout(date(28)) }
        waitReal("the workout is gone") { model.workouts.value.size == 7 && model.prs.value.size == 7 }
        assertTrue("judged in part", model.prsRedoneInPart > before)
        assertEquals(fullPass(), model.prs.value)
        // An old workout added (an import, say) with a heavy row: only the row is judged again, and it is still what a full pass gives.
        val partBefore = model.prsRedoneInPart
        runBlocking { repo.dao.insertRows(listOf(RowEntity.of(profile, WorkoutRow("99", date(60), "Old", "3600", row, "1", "140", "5", "", "", "", "", "")))) }
        waitReal("the old workout is in") { model.workouts.value.size == 8 && model.prs.value.size == 8 }
        assertTrue(model.prsRedoneInPart > partBefore)
        assertEquals(fullPass(), model.prs.value)
    }

    @Test fun keptVolumesAreTheVolumesAfterAChange() {
        launch()
        waitReal("the figures") { model.workoutFigures.value.size == 8 }
        for (w in model.workouts.value) assertEquals(volumeOf(w, model::loadOf), model.keptVolume(w), 1e-9)
        compose.runOnIdle { model.deleteWorkout(date(32)) }
        waitReal("the figures again") { model.workouts.value.size == 7 && model.workoutFigures.value.size == 7 }
        for (w in model.workouts.value) assertEquals(volumeOf(w, model::loadOf), model.keptVolume(w), 1e-9)
    }

    @Test fun theSpeedCheckPutsEverythingBack() {
        launch()
        compose.runOnIdle {
            model.tab = Tab.Progress
            model.open(Screen.Settings)
        }
        compose.runOnIdle { model.checkSpeed() }
        waitReal("the check's lines", 180_000) { model.speedReport != null }
        val report = model.speedReport!!
        assertEquals(Tab.Progress, model.tab)
        assertEquals(listOf<Screen>(Screen.Settings), model.stack.toList())
        assertTrue(!model.speedChecking)
        assertTrue(report, report.lines().any { it.startsWith("Start-up:") })
        assertTrue(report, report.lines().any { it.startsWith("Opening $squat") || it.startsWith("Opening $bench") })
        assertTrue(report, report.lines().any { it.startsWith("A fling through the Library") })
        assertTrue(report, report.contains("Opening the workout: no workout running"))
    }

    @Test fun theLinesSayWhatTheyMeasured() {
        val frames = listOf(clean.app.platform.FrameTime(8.0, 3.0, false), clean.app.platform.FrameTime(40.0, 6.0, true), clean.app.platform.FrameTime(30.0, 12.0, true), clean.app.platform.FrameTime(12.0, 2.0, false))
        assertEquals("Opening x: slowest frame 40 ms (the app's own part at most 12 ms), 2 of 4 frames late", frameLine("Opening x", frames))
        assertEquals("Opening x: no frame times on this phone", frameLine("Opening x", null))
        assertEquals("Start-up: 812 ms to the first full screen, when the app last started from scratch", startupLine(812))
        assertTrue(startupLine(60_000).contains("not measured"))
        assertTrue(startupLine(null).contains("not measured"))
    }
}
