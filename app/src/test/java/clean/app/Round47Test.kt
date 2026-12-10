package clean.app

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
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
import clean.core.SetType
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
 * Round 47 (2026-12-04, the user's picks): the time left beside the workout's clock, sets spoken as they are shown, a set's PR badges on one line,
 * and "Show PRs during a workout" in Settings. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round47Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    /** Four invented "Push" workouts of an hour, nine sets each (400 s a set), behind a fresh profile. */
    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 4) {
                val date = LocalDate.now().minusDays(2L + (3 - w) * 4L).atTime(18, 0).format(STRONG_DATE_FORMAT)
                for ((e, exercise) in listOf("Bench Press (Barbell)", "Squat (Barbell)", "Lat Pulldown (Cable)").withIndex()) {
                    for (s in 1..3) rows += WorkoutRow((w + 1).toString(), date, "Push", "3600", exercise, s.toString(), decimalText(50.0 + w * 2.5 + e * 10), "8", "", "", "", "", "")
                }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 4 }
    }

    /** A "Push" workout of two warm-ups and two working sets of bench, the first working set ticked far above its best. */
    private fun startPush() {
        compose.runOnIdle {
            model.putDraft(
                Draft(
                    "Push", System.currentTimeMillis(),
                    listOf(DraftBlock("Bench Press (Barbell)", listOf(
                        DraftSet(SetType.WARMUP, "20", "10"), DraftSet(SetType.WARMUP, "40", "5"),
                        DraftSet(SetType.NORMAL, "120", "8", done = true), DraftSet(SetType.NORMAL),
                    ))),
                ),
            )
            model.open(Screen.Active)
        }
        compose.waitUntil(5_000) { has("Bench Press (Barbell)") }
    }

    private fun has(text: String, substring: Boolean = false) = compose.onAllNodes(hasText(text, substring = substring), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun described(text: String) = compose.onAllNodes(hasContentDescription(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes()

    @Test fun theClockSaysAboutHowLongIsLeft() {
        launch()
        startPush()
        // Three sets to do at this workout's own 400 s a set: 20 minutes.
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("time left"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(has("about 20${clean.core.NBSP}min left", substring = true))
    }

    @Test fun setsAreSpokenAsTheyAreShown() {
        launch()
        startPush()
        assertTrue(described("Warm-up 1 weight").isNotEmpty())
        assertTrue(described("Warm-up 2 weight").isNotEmpty())
        assertTrue(described("Set 1 weight").isNotEmpty())
        assertTrue(described("Set 2 weight").isNotEmpty())
        // Working set 1 used to be read as the third set.
        assertTrue(described("Set 3 weight").isEmpty())
        assertTrue(described("Set 4 weight").isEmpty())
    }

    @Test fun aSetsBadgesStayOnOneLineAndTheSettingHidesThem() {
        launch()
        startPush()
        compose.waitUntil(5_000) { described(", new PR").isNotEmpty() }
        val badges = described(", new PR")
        assertTrue("several records: ${badges.size}", badges.size >= 2)
        // One line: every badge has the same top.
        assertEquals(1, badges.map { it.boundsInRoot.top.toInt() }.toSet().size)
        // Settings, In a workout: off, no badge shows during the workout.
        compose.runOnIdle { model.setOption("workout.prs", "off") }
        compose.waitUntil(5_000) { described(", new PR").isEmpty() }
        compose.runOnIdle { model.setOption("workout.prs", "on") }
        compose.waitUntil(5_000) { described(", new PR").isNotEmpty() }
    }

    @Test fun severalRecordsTakeTheShortWordsAndStayOnOneLine() {
        launch()
        // 120 × 12 against a best of 57.5 × 8: at least estimated 1RM, weight and set volume.
        compose.runOnIdle {
            model.putDraft(Draft("Push", System.currentTimeMillis(), listOf(DraftBlock("Bench Press (Barbell)", listOf(DraftSet(SetType.NORMAL, "120", "12", done = true), DraftSet(SetType.NORMAL))))))
            model.open(Screen.Active)
        }
        // A second set not ticked yet, so the card is not shrunk as finished.
        compose.waitUntil(5_000) { described(", new PR").size >= 3 }
        val badges = described(", new PR")
        assertEquals(1, badges.map { it.boundsInRoot.top.toInt() }.toSet().size)
        // The full words would not fit beside the set at 400 dp: the short ones are shown, and a screen reader still hears the full names.
        assertTrue(has("Wt"))
        assertTrue(has("Vol"))
        assertTrue(described("Weight, new PR").isNotEmpty())
        assertTrue(described("Set vol., new PR").isNotEmpty())
    }
}
