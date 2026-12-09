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
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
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
 * Round 54 (2026-12-05), the speed goal: a few seconds after start-up, while nothing else is being worked out, Personal bests and the
 * newest workout's Year in review are worked out off the main thread and kept, so their first visit finds them ready. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round54IdleTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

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
            for (w in 0 until 6) for (s in 1..2) {
                rows += WorkoutRow((w + 1).toString(), date(20L - w * 3L), "Day", "3600", "Squat (Barbell)", s.toString(), decimalText(100.0 + w * 2.5), "5", "", "", "", "", "")
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 6 }
        waitReal("the records") { model.prs.value.size == 6 }
    }

    private fun waitReal(what: String, ms: Long = 15_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    @Test fun personalBestsAndTheYearAreReadyWithoutAVisit() {
        launch()
        val year = model.workouts.value.last().day.take(4).toInt()
        // Started a few seconds after start-up (here at once, as the test's clock does not run on its own).
        compose.runOnIdle { model.warmWhenIdle(after = 0) }
        waitReal("the idle work") { compose.runOnIdle { BESTS_KEY in model.pagesKept && yearKey(year) in model.pagesKept } }
        // What the pages read in their first frame: there, without being worked out again.
        val bests = compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) }
        assertNotNull(bests)
        compose.runOnIdle { model.open(Screen.PersonalBests) }
        compose.waitForIdle()
        assertSame(bests, compose.runOnIdle { model.bestsReady(model.workouts.value, model.settings.value, model.bodyweights.value, model.oneRm.value, model.prs.value) })
        assertNotNull(compose.runOnIdle { model.yearReady(year, model.workouts.value, model.prs.value, model.settings.value, model.bodyweights.value, model.oneRm.value) })
        assertTrue(compose.runOnIdle { model.pagesUnderWay.isEmpty() })
    }
}
