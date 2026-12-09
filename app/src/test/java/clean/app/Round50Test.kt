package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.Muscle
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.muscleBreakdown
import clean.core.muscleSets
import clean.core.time.*
import clean.core.volumeOf
import clean.core.weekStart
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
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
 * Round 50 (2026-12-04, the user's picks): a muscle's, a week's and a month's page work out what they show off the main thread from the
 * touch and keep it; the Library's list is kept ready; the speed check tries each step three times. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round50Test {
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

    /** Ten invented workouts over five weeks: bench and squat each time, rows every other time. */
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
            for (w in 0 until 10) {
                val exercises = if (w % 2 == 0) listOf(bench, squat, row) else listOf(bench, squat)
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

    @Test fun aMusclePageWorkedOutAtTheTouchIsWhatItWorkedOutItself() {
        launch()
        val days = model.muscleDays
        compose.runOnIdle { model.warm(Screen.MuscleDetail(Muscle.CHEST)) }
        var kept: MuscleFigures? = null
        waitReal("the touch's work") { kept = compose.runOnIdle { model.muscleNow(Muscle.CHEST, days, model.workouts.value, model.settings.value) }; kept != null }
        val f = kept!!
        // The same as the page's own work before Round 50.
        val from = if (days == 0L) null else f.now.minusDays(days)
        val direct = muscleBreakdown(model.workouts.value, from, model::musclesOf, Muscle.CHEST)
        assertEquals(direct.workouts.map { it.date to it.counted }, f.parts.workouts.map { it.date to it.counted })
        assertEquals(direct.exercises.map { it.name to it.counted }, f.parts.exercises.map { it.name to it.counted })
        assertEquals(direct.workouts.sumOf { it.counted }, f.weekly.sumOf { it.second }, 1e-9)
        // Opening it takes what was kept, and the page shows it.
        compose.runOnIdle { model.open(Screen.MuscleDetail(Muscle.CHEST)) }
        compose.waitForIdle()
        assertSame(f, compose.runOnIdle { model.muscleNow(Muscle.CHEST, days, model.workouts.value, model.settings.value) })
        // The time frame chips are the page's first section, there only once its figures are.
        assertTrue(compose.onAllNodesWithText("90d").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun aWeekAndAMonthAreWhatTheyWereAndFollowAChange() {
        launch()
        val monday = weekStart(LocalDate.now().minusDays(9))
        val month = YearMonth.from(LocalDate.now().minusDays(9))
        compose.runOnIdle { model.warm(Screen.Week(monday.toString())); model.warm(Screen.Month(month.toString())) }
        var week: PeriodFigures? = null
        waitReal("the week") { week = compose.runOnIdle { model.weekNow(monday, model.workouts.value, model.settings.value, model.bodyweights.value, model.prs.value) }; week != null }
        val all = model.workouts.value
        val list = all.filter { it.day >= monday.toString() && it.day < monday.plusDays(7).toString() }
        val earlier = all.filter { it.day >= monday.minusWeeks(8).toString() && it.day < monday.toString() }
        assertTrue(list.isNotEmpty())
        assertEquals(list, week!!.list)
        assertEquals(earlier, week!!.earlier)
        assertEquals(list.sumOf { volumeOf(it, model::loadOf) }, week!!.volume, 1e-9)
        assertEquals(muscleSets(list, null, model::musclesOf), week!!.sets)
        assertEquals(prRows(list, model.prs.value).size, week!!.prs.size)
        val monthNow = compose.runOnIdle { model.monthNow(month, all, model.settings.value, model.bodyweights.value, model.prs.value) }
        assertNotNull(monthNow)
        assertEquals(all.filter { it.day.startsWith(month.toString()) }, monthNow!!.list)
        // Both pages open and show their workouts.
        compose.runOnIdle { model.open(Screen.Week(monday.toString())) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Sets per muscle").fetchSemanticsNodes().isNotEmpty())
        // A workout of the week deleted: the page follows it, and what was kept for the old history is gone.
        compose.runOnIdle { model.deleteWorkout(list.first().date) }
        waitReal("the delete") { model.workouts.value.size == 9 && model.prs.value.size == 9 }
        var after: PeriodFigures? = null
        waitReal("the week again") { after = compose.runOnIdle { model.weekNow(monday, model.workouts.value, model.settings.value, model.bodyweights.value, model.prs.value) }; after != null }
        assertEquals(list.size - 1, after!!.list.size)
    }

    @Test fun theLibraryIsKeptReadyAndFollowsAFavourite() {
        launch()
        waitReal("the Library made ahead") { model.libraryReady?.all?.size == allExercises(model.workouts.value, model.settings.value.keys).size }
        val ready = model.libraryReady!!
        assertEquals(allExercises(model.workouts.value, model.settings.value.keys), ready.all)
        assertTrue(ready.rows.none { it.key == "h:favourites" })
        compose.runOnIdle { model.putSetting(squat) { it.copy(favourite = true) } }
        waitReal("the favourite in the rows") { model.libraryReady?.rows?.any { it.key == "f:$squat" } == true }
        // The Library shows it.
        compose.runOnIdle { model.tab = Tab.Exercises }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Favourites").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun theSpeedCheckTriesEachStepAndPutsEverythingBack() {
        launch()
        compose.runOnIdle {
            model.tab = Tab.Profile
            model.open(Screen.Settings)
        }
        compose.runOnIdle { model.checkSpeed() }
        waitReal("the check's lines", 180_000) { model.speedReport != null }
        val report = model.speedReport!!
        assertEquals(Tab.Profile, model.tab)
        assertEquals(listOf<Screen>(Screen.Settings), model.stack.toList())
        for (start in listOf("Opening $bench", "Opening this week", "Switching to Progress", "A fling through the Library", "A fling through History")) {
            assertTrue("$start in\n$report", report.lines().any { it.startsWith(start) })
        }
        // The most trained muscle has its own line; several muscles tie in this history, and the tie goes to the first in the list.
        val counts = model.muscleSetCounts.value.filterValues { it > 0 }
        val top = counts.values.max()
        val first = counts.filterValues { it == top }.keys.minBy { it.ordinal }
        assertTrue("Opening ${first.label} in\n$report", report.lines().any { it.startsWith("Opening ${first.label}") })
        assertTrue(report, !report.contains("The check stopped"))
    }

    @Test fun theMiddleTryIsTheOneSaid() {
        fun t(total: Double, app: Double) = clean.app.platform.FrameTime(total, app, total > 16.7)
        val tries = listOf(listOf(t(8.0, 3.0), t(90.0, 20.0)), listOf(t(30.0, 12.0), t(12.0, 4.0)), listOf(t(180.0, 40.0)))
        assertEquals("Opening x: slowest frame 90 ms (the app's own part at most 20 ms), 1 of 2 frames late (middle of 3 tries, slowest frames 30 to 180 ms; 3 of 5 frames late in all)", triedLine("Opening x", tries))
        assertEquals("Opening x: no frames drawn", triedLine("Opening x", listOf(emptyList())))
        assertEquals(frameLine("Opening x", tries[0]), triedLine("Opening x", tries.take(1)))
    }
}
