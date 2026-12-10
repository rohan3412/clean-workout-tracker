package clean.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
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
import clean.core.time.*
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
 * Audit round 8, "insights from what is already computed" (docs/audit-2026-12.md D-11, D-12, D-13), 2026-12-10: Personal bests does not rank unlike exercises (newest
 * record first, no place numbers), a stalled lift says so on its row and the row opens the exercise, and each Trends section leads with its figure while the
 * explanation is said once. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class AuditRound8InsightsTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val squat = "Squat (Barbell)"
    private val deadlift = "Deadlift (Barbell)"
    private val bench = "Bench Press (Barbell)"

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /**
     * Nine workouts three days apart. The squat rises every time (its best is the newest), the deadlift, the heaviest, peaks at the seventh and falls after
     * (two sessions: not a stall), the bench peaks at the third and then never beats it (a stall: the last five sessions set no new best).
     */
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
            for (w in 0 until 9) {
                val loads = listOf(
                    squat to 100.0 + w * 5,
                    deadlift to if (w <= 6) 150.0 + w * 5 else 170.0,
                    bench to if (w <= 2) 80.0 + w * 5 else 80.0,
                )
                for ((exercise, kg) in loads) for (s in 1..2) {
                    rows += WorkoutRow((w + 1).toString(), date(30L - w * 3L), "Day", "3600", exercise, s.toString(), decimalText(kg), "5", "", "", "", "", "")
                }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 9 }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun count(text: String, exact: Boolean = false) = compose.onAllNodesWithText(text, substring = !exact, useUnmergedTree = true).fetchSemanticsNodes().size
    private fun openPage(screen: Screen) { compose.runOnIdle { model.stack.clear(); model.open(screen) }; compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle() }
    private fun see(text: String) = waitReal("'$text' on the page") { compose.waitForIdle(); count(text) > 0 }

    @Test fun personalBestsDoesNotRankUnlikeExercisesAndNamesAStall() {
        launch()
        compose.runOnIdle { model.warm(Screen.PersonalBests) }
        waitReal("the bests") { compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) } != null }
        val figures = compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) }!!
        // Newest record first; the deadlift is the heaviest and is not first.
        assertEquals(listOf(squat, deadlift, bench), figures.liftNames)
        assertEquals(setOf(bench), figures.stalledNames)
        openPage(Screen.PersonalBests)
        see(bench)
        val shown = compose.onAllNodes(SemanticsMatcher("t") { it.config.contains(SemanticsProperties.Text) }, useUnmergedTree = true).fetchSemanticsNodes().flatMap { n -> n.config[SemanticsProperties.Text].map { it.text } }
        // The page below its "Best lifts" switch (the tab page under it is composed too): no place number among the rows.
        val rows = shown.dropWhile { it != "Best lifts" }
        assertTrue("the rows: $shown", rows.contains(squat) && rows.contains(bench))
        for (place in listOf("1", "2", "3")) assertTrue("a place number '$place' among $rows", place !in rows)
        assertEquals("one stalled lift, one quiet word", 1, count("No new best in 5 sessions"))
        // The stalled row opens the exercise, on its PRs tab.
        compose.onAllNodesWithText("No new best in 5 sessions", useUnmergedTree = true).onFirst().performClick()
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
        val top = model.stack.lastOrNull()
        assertTrue("$top", top is Screen.ExerciseDetail && top.name == bench && top.tab == 3)
    }

    @Test fun trendsLeadsEachSectionWithItsFigureAndSaysTheDashedWeekOnce() {
        launch()
        openPage(Screen.Trends)
        see("One point a week")
        assertEquals("the page's explanation, once", 1, count("Dashed: this week so far"))
        see("Last 4 weeks · average")
        assertEquals("the old plain rows are gone", 0, count("Average", exact = true))
        // Further down, past the first charts, the explanation is not said again under them.
        val lists = compose.onAllNodes(SemanticsMatcher("lazy list") { it.config.contains(SemanticsActions.ScrollToIndex) }, useUnmergedTree = true).fetchSemanticsNodes()
        compose.runOnIdle { for (list in lists) runCatching { list.config[SemanticsActions.ScrollToIndex].action!!.invoke(4) } }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(600); compose.waitForIdle()
        assertEquals("not under each chart", 0, count("Dashed: this week so far"))
        assertTrue("a headline further down", count("Last 4 weeks · average") > 0)
        val texts = compose.onAllNodes(SemanticsMatcher("t") { it.config.contains(SemanticsProperties.Text) }, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue(texts.isNotEmpty())
    }
}
