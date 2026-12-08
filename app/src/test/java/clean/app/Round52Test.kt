package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
 * Round 52 (2026-12-04, the user's picks): Personal bests and the running workout draw their top in the first frame and the rest in the
 * next; the speed check opens Personal bests, Year in review and Trends. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round52Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { compose.mainClock.autoAdvance = true }; runCatching { launched?.close() }; launched = null }

    // Six exercises, heaviest first, so the best lifts list them in this order.
    private val exercises = listOf("Deadlift (Barbell)", "Squat (Barbell)", "Bench Press (Barbell)", "Bent Over Row (Barbell)", "Overhead Press (Barbell)", "Bicep Curl (Barbell)")

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Eight invented workouts over four weeks, each with all six exercises. */
    private fun launch(motion: Boolean = false) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", if (motion) "on" else "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 8) for ((e, exercise) in exercises.withIndex()) for (s in 1..2) {
                rows += WorkoutRow((w + 1).toString(), date(30L - w * 3L), "Day", "3600", exercise, s.toString(), decimalText(150.0 - e * 20 + w * 2.5), "5", "", "", "", "", "")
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

    private fun shows(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun personalBestsDrawsItsFirstThreeLiftsThenTheRest() {
        launch()
        compose.runOnIdle { model.warm(Screen.PersonalBests) }
        waitReal("the bests") { compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) } != null }
        val figures = compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) }!!
        assertEquals(exercises, figures.liftNames)
        // Each day's workout is found for a row's hold peek without looking through the history as the row is drawn.
        assertEquals(model.workouts.value.associateBy { it.date }.keys, figures.byDate.keys)
        for (w in model.workouts.value) assertEquals(w, figures.byDate[w.date])
        TopFirstProbe.bests = -1
        compose.runOnIdle { model.open(Screen.PersonalBests) }
        compose.waitForIdle()
        // The first frame drew the first three lifts; then came the rest.
        assertEquals(BESTS_FIRST, TopFirstProbe.bests)
        assertTrue(exercises.all { shows(it) })
    }

    @Test fun theWorkoutDrawsItsFirstExerciseThenTheOthers() {
        launch()
        // Home names none of the exercises, so whatever names them is the workout's page.
        assertTrue(exercises.none { shows(it) })
        TopFirstProbe.cards = -1
        compose.runOnIdle { model.startFrom(model.workouts.value.last()) }
        compose.waitForIdle()
        // The first frame drew the first exercise's card; then came the others.
        assertEquals(1, TopFirstProbe.cards)
        assertTrue(shows(exercises[0]) && shows(exercises[1]))
        assertEquals(Screen.Active, model.stack.lastOrNull())
    }

    @Test fun aCardComingIntoHistoryRedrawsNoOtherCardsWords() {
        launch(motion = true)
        compose.runOnIdle { model.open(Screen.History) }
        compose.waitForIdle()
        fun onScreen() = compose.runOnIdle { MorphProbe.texts.keys.filter { it.startsWith("page:history:") }.toSet() }
        val before = onScreen()
        assertTrue(before.isNotEmpty())
        MorphProbe.composed.clear()
        MorphProbe.counting = true
        try {
            // A slow drag up, not a fling: a card or two come in at the bottom, the others stay.
            compose.onAllNodes(androidx.compose.ui.test.isRoot()).onFirst().performTouchInput {
                swipeUp(startY = height * 0.75f, endY = height * 0.35f, durationMillis = 600)
            }
            compose.waitForIdle()
        } finally { MorphProbe.counting = false }
        val after = onScreen()
        val came = after - before
        val stayed = before intersect after
        assertTrue("no card came in", came.isNotEmpty())
        assertTrue("no card stayed", stayed.isNotEmpty())
        // The words that came in were composed; those already there were not composed again.
        assertTrue(came.all { (MorphProbe.composed[it] ?: 0) > 0 })
        val redrawn = stayed.filter { (MorphProbe.composed[it] ?: 0) > 0 }
        assertEquals(emptyList<String>(), redrawn)
    }

    @Test fun theSpeedCheckOpensTheNewPages() {
        launch()
        compose.runOnIdle { model.tab = Tab.Profile; model.open(Screen.Settings) }
        compose.runOnIdle { model.checkSpeed() }
        waitReal("the check's lines", 240_000) { model.speedReport != null }
        val report = model.speedReport!!
        for (step in listOf("Opening Personal bests:", "Opening Year in review:", "Opening Trends:")) {
            assertTrue(report, report.lines().any { it.startsWith(step) && !it.contains("not checked") })
        }
        // Everything put back as it was.
        assertEquals(listOf<Screen>(Screen.Settings), model.stack.toList())
        assertEquals(Tab.Profile, model.tab)
    }
}
