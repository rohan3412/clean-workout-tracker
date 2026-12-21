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
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.Side
import clean.core.rowsFor
import clean.core.shapesOf
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B3 UX-25 (Rohan, 2026-12-17): on the PRs tab the hero already says the estimated 1RM, so the "Est. 1RM" tile of the records grid is shown
 * only for a lift with sides (where it carries the left and right figures); for any other lift it would repeat the hero. All data invented.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class B3PrsTileTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val raise = "Lateral Raise (Dumbbell)"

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
            val rows = ArrayList<clean.core.WorkoutRow>()
            for (w in 0 until 4) {
                val at = LocalDate.now().minusDays(2L + w * 3).atTime(18, 0).format(STRONG_DATE_FORMAT)
                val blocks = listOf(
                    NewBlock(bench, List(3) { NewSet(SetType.NORMAL, 60.0 + w * 2.5, 8) }),
                    NewBlock(raise, List(4) { NewSet(SetType.NORMAL, 10.0 + w, 12) }, paired = true, shapes = shapesOf(listOf(Side.LEFT, Side.RIGHT, Side.LEFT, Side.RIGHT))),
                )
                rows += rowsFor(w + 1, at, "Day", 3600, blocks)
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        val until = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < until && !(model.loaded && model.workouts.value.size >= 4)) { compose.waitForIdle(); Thread.sleep(50) }
        check(model.loaded && model.workouts.value.size >= 4) { "loaded=${model.loaded} workouts=${model.workouts.value.size}" }
        compose.waitUntil(60_000) { model.consistency.value != null }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(2_000); compose.waitForIdle()
    }

    private fun countOnPrsTab(exercise: String): Int {
        compose.runOnIdle { model.stack.clear(); model.open(Screen.ExerciseDetail(exercise, tab = 3)) }
        repeat(100) { if (compose.onAllNodesWithText("Heaviest weight", ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) return@repeat; compose.waitForIdle(); Thread.sleep(100) }
        repeat(10) { compose.waitForIdle(); Thread.sleep(100) }
        // The records grid is there (its other tiles say so), then count the Est. 1RM words: the hero's caption, and the tile's label if the tile is drawn.
        check(compose.onAllNodesWithText("Heaviest weight", ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() || compose.onAllNodesWithText("Most reps", ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) { "no records grid; stack=${model.stack.toList()}; texts: " + compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("t") { it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Text) }, useUnmergedTree = true).fetchSemanticsNodes().flatMap { n -> n.config[androidx.compose.ui.semantics.SemanticsProperties.Text].map { it.text } }.distinct().takeLast(60) }
        return compose.onAllNodesWithText("Est. 1RM", ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().size
    }

    @Test fun theEstimatedOneRmTileIsOnlyForALiftWithSides() {
        launch()
        // B12: the "Best by year" section has an Est. 1RM row of its own on every lift, so each count is one more than the hero and the tile.
        assertEquals("a lift without sides: the hero's Est. 1RM and the year row only", 2, countOnPrsTab(bench))
        assertEquals("a lift with sides: the hero, the year row and the tile that carries left and right", 3, countOnPrsTab(raise))
    }
}
