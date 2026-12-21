package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.SetType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Audit round 7, G (speed): the root and the dock's pill stay still while digits are typed and while a rest counts down. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class AuditRound7SpeedTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel

    private fun go(action: () -> Unit) = compose.runOnIdle(action)

    private fun open(history: List<clean.core.WorkoutRow> = emptyList()) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            if (history.isNotEmpty()) repo.dao.insertRows(history.map { clean.app.data.RowEntity.of(id, it) })
        }
        ActivityScenario.launch(MainActivity::class.java).onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded }
    }

    private fun startWorkout() {
        go { model.putDraft(Draft("Workout", System.currentTimeMillis(), listOf(DraftBlock("A", listOf(DraftSet(SetType.NORMAL, "", ""), DraftSet(SetType.NORMAL, "", "")))))) }
        compose.waitForIdle()
    }

    @Test
    fun typingFiveDigitsDoesNotComposeTheRootOrThePillAgain() {
        open(); startWorkout()
        compose.mainClock.advanceTimeBy(1500); compose.waitForIdle()
        val app = Recomposed.app; val pill = Recomposed.pill
        var typed = ""
        repeat(5) { d ->
            typed += (d + 1)
            go { val b = model.draft!!.blocks[0]; model.blockChanged(0, b, b.copy(items = listOf(b.items[0] as DraftSet).map { it.copy(weight = typed) } + b.items.drop(1))) }
            compose.waitForIdle()
        }
        println("G3 typing: app ${Recomposed.app - app}, pill ${Recomposed.pill - pill}")
        assertTrue("root composed again ${Recomposed.app - app} times", Recomposed.app - app <= 0)
        assertTrue("pill composed again ${Recomposed.pill - pill} times", Recomposed.pill - pill <= 0)
    }

    @Test
    fun aRestCountingDownDoesNotComposeTheRootOrThePillEachSecond() {
        open(); startWorkout()
        go { model.startRest(60) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1500); compose.waitForIdle()
        val app = Recomposed.app; val pill = Recomposed.pill
        compose.mainClock.advanceTimeBy(5200); compose.waitForIdle()
        println("G3 rest 5 s: app ${Recomposed.app - app}, pill ${Recomposed.pill - pill}")
        assertTrue("root composed again ${Recomposed.app - app} times", Recomposed.app - app <= 0)
        assertTrue("pill composed again ${Recomposed.pill - pill} times", Recomposed.pill - pill <= 0)
    }

    @Test
    fun aRoutineWithSixHundredWorkoutsComposesOnlyAScreenfulOfRows() {
        val history = (0 until 600).flatMap { n ->
            clean.core.rowsFor(n + 1, java.time.LocalDate.of(2022, 1, 3).plusDays(n * 2L).toString() + " 10:00:00", "Push", 3600, listOf(clean.core.NewBlock("Bench Press (Barbell)", List(3) { clean.core.NewSet(SetType.NORMAL, 60.0, 5) })))
        }
        open(history)
        compose.waitUntil(20_000) { model.workouts.value.size == 600 }
        go { model.open(Screen.Routine("Push")) }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1500); compose.waitForIdle()
        // The Workouts section is the fifth item of the page; scroll it into view.
        compose.onAllNodes(androidx.compose.ui.test.hasScrollAction()).let { it[it.fetchSemanticsNodes().lastIndex] }.performScrollToIndex(4)
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(500); compose.waitForIdle()
        // B11: the Activity charts under the page (Home and Progress) offer one button per week, 24 of them; they are not the routine's rows.
        val rows = compose.onAllNodes(androidx.compose.ui.test.hasClickAction() and !androidx.compose.ui.test.hasContentDescription("Week of ", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size
        println("R10 clickable nodes with 600 workouts: $rows")
        assertTrue("$rows clickable nodes composed", rows < 80)
    }

    @Test
    fun eachHistoryListKeepsItsOwnIndexAndPagesLeavingTheStackAreForgotten() {
        val history = (0 until 5).flatMap { n ->
            clean.core.rowsFor(n + 1, "2024-01-0${n + 1} 10:00:00", "Push", 3600, listOf(clean.core.NewBlock("Bench Press (Barbell)", listOf(clean.core.NewSet(SetType.NORMAL, 60.0, 5)))))
        }
        open(history)
        compose.waitUntil(20_000) { model.workouts.value.size == 5 && model.allWorkouts.value.size == 5 }
        // G-7: two different lists (as when a tag is left out), asked alternately, are indexed once each.
        val one = model.allWorkouts.value
        val two = one.toList()
        val a = model.sessionsIn(one, "Bench Press (Barbell)")
        val b = model.sessionsIn(two, "Bench Press (Barbell)")
        org.junit.Assert.assertSame(a, model.sessionsIn(one, "Bench Press (Barbell)"))
        org.junit.Assert.assertSame(b, model.sessionsIn(two, "Bench Press (Barbell)"))
        org.junit.Assert.assertSame(model.blocksIn(one, "Bench Press (Barbell)"), model.blocksIn(one, "Bench Press (Barbell)"))
        // G-16: the table of pages whose rows settle in follows the stack.
        go { model.open(Screen.Month("2024-01")); model.open(Screen.Routine("Push")) }
        compose.waitForIdle()
        assertTrue(model.settles.keys.containsAll(model.stack.map { it.toString() }))
        go { model.stack.clear() }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(Motion.CARD_TO_PAGE + 1000L); compose.waitForIdle()
        assertTrue("settles left: ${model.settles.keys}", model.settles.isEmpty())
    }
}
