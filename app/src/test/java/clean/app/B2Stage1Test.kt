package clean.app

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.SetTarget
import clean.core.SetType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B2 stage 1 (audit 2026-12-16, workout logging): the logic under the screen. WO-8 un-ticking stops the rest it started, WO-9 a loaded lift with no
 * weight is not ticked, WO-10 (Q3) one Undo tap takes back one step in a workout, WO-3 the rest bar's Next line carries the planned weight and reps,
 * WO-19 the Finish dialog says how many sets and which, and what is left out, the absurd-weight net, and reps capped at four digits. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B2Stage1Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    private val bench = "Bench Press (Barbell)"
    private val lat = "Lat Pulldown (Cable)"

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle(ms: Long = 600) { compose.waitForIdle(); compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }

    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded }
    }

    private fun open(vararg blocks: DraftBlock) {
        launch()
        go { model.putDraft(Draft("Push", System.currentTimeMillis(), blocks.toList())); model.open(Screen.Active) }
        settle(300)
    }

    private fun sets(block: Int) = model.draft!!.blocks[block].items.filterIsInstance<DraftSet>()

    /** What the row's tick does to the draft, as the screen's tick does it (the model stamps the tick time). */
    private fun tick(block: Int, index: Int, done: Boolean) = go {
        val b = model.draft!!.blocks[block]
        model.blockChanged(block, b, b.copy(items = b.items.mapIndexed { i, it -> if (i == index) (it as DraftSet).copy(done = done, rest = if (done) it.rest else 0) else it }))
    }

    private fun has(text: String, substring: Boolean = false) = compose.onAllNodes(hasText(text, substring = substring), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun tapText(text: String) { compose.onAllNodes(hasText(text), useUnmergedTree = true).onFirst().performTouchInput { click(center) }; settle(300) }

    // ---- WO-8 ----

    @Test fun unTickingTheSetThatStartedTheRestStopsItAndTheSinceLastSetClock() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"), DraftSet(SetType.NORMAL, "60", "8"))))
        tick(0, 0, true)
        assertNotNull("the tick starts the rest", model.restEnd)
        assertNotNull(model.draft!!.lastDoneMillis)
        tick(0, 0, false)
        assertNull("un-ticking the set the rest belongs to stops it", model.restEnd)
        assertNull("and the since-last-set clock has nothing to count from", model.draft!!.lastDoneMillis)
        assertEquals("the set row is open again and its stamp is cleared", 0L, sets(0)[0].ticked)
    }

    @Test fun unTickingAnOlderSetLeavesTheRunningRestAlone() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"), DraftSet(SetType.NORMAL, "60", "8"), DraftSet(SetType.NORMAL, "60", "8"))))
        tick(0, 0, true)
        go { model.startRest(0) }
        tick(0, 1, true)
        val end = model.restEnd
        val since = model.draft!!.lastDoneMillis
        assertNotNull(end)
        tick(0, 0, false)
        assertEquals("the rest of the later tick runs on", end, model.restEnd)
        assertEquals(since, model.draft!!.lastDoneMillis)
    }

    // ---- WO-9 ----

    @Test fun aLoadedLiftWithRepsButNoWeightAndNoHintIsNotTickedAndSaysWhy() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "", "5"))))
        compose.onAllNodes(hasContentDescription("Set 1"), useUnmergedTree = true).onFirst().performClick()
        settle(300)
        assertFalse("not ticked", sets(0)[0].done)
        assertEquals("Enter the weight first", model.message)
        assertNull("no rest started", model.restEnd)
    }

    // ---- WO-10 (Q3) ----

    @Test fun inAWorkoutEachUndoTapTakesBackOnlyTheLastRemoval() {
        open(DraftBlock(bench, List(3) { DraftSet(SetType.NORMAL, "60", "8") }))
        // All in one go: the test clock runs the bar's 8 s between separate calls.
        go {
            fun remove() { val b = model.draft!!.blocks[0]; model.blockChanged(0, b, b.copy(items = b.items.dropLast(1))) }
            remove(); remove()
            assertEquals(1, sets(0).size)
            assertEquals("2 removed", model.undos?.text)
            model.takeBack()
            assertEquals("one tap, one removal", 2, sets(0).size)
            assertNotNull("the earlier removal can still be undone", model.undos)
            assertEquals("Set removed", model.undos?.text)
            model.takeBack()
            assertEquals(3, sets(0).size)
            assertNull(model.undos)
        }
    }

    // ---- the absurd-weight net ----

    @Test fun aSlipOfTheFingerOnAFirstTimeLiftIsSaidWithAnUndo() {
        open(DraftBlock("Zercher Squat (Barbell)", listOf(DraftSet(SetType.NORMAL, "100", "5"), DraftSet(SetType.NORMAL, "1000", "5"))))
        tick(0, 0, true)
        assertNull("an ordinary weight says nothing", model.undos)
        go {
            val b = model.draft!!.blocks[0]
            model.blockChanged(0, b, b.copy(items = b.items.mapIndexed { i, it -> if (i == 1) (it as DraftSet).copy(done = true) else it }))
            assertEquals("That weight looks very high", model.undos?.text)
            model.takeBack()
            assertFalse((sets(0)[1]).done)
        }
    }

    // ---- WO-3 ----

    @Test fun theRestBarsNextLineCarriesThePlannedWeightAndReps() {
        open(
            DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"))),
            DraftBlock(lat, listOf(DraftSet(), DraftSet()), targets = listOf(SetTarget(40.0, 5), SetTarget(40.0, 5))),
        )
        tick(0, 0, true)
        settle(400)
        assertTrue("the bar names the next exercise and set", has("Next: $lat · set 1", substring = true))
        assertTrue("and the plan for it", has("Next: $lat · set 1 · 40 × 5"))
    }

    // ---- WO-19 ----

    @Test fun theFinishDialogCountsTheSetsWithNumbersButNoTickAndNamesThem() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8", done = true, ticked = 1), DraftSet(SetType.NORMAL, "60", "8"), DraftSet(SetType.NORMAL, "60", "8"), DraftSet(), DraftSet())))
        tapText("Finish")
        assertTrue("how many", has("2 sets have numbers but no tick", substring = true))
        assertTrue("which", has("$bench set 2", substring = true))
        assertTrue("and what is left out", has("2 planned sets with no numbers will be left out", substring = true))
    }

    @Test fun finishingWithNothingTypedSaysHowManyPlannedSetsWereLeftOutInTheToast() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8", done = true, ticked = 1), DraftSet(), DraftSet())))
        tapText("Finish")
        settle(300)
        assertNull("no draft left, the workout is saved", model.draft)
        assertTrue("the toast says what was left out: ${model.message}", model.message.orEmpty().contains("2 planned sets left out"))
    }

    // ---- reps cap ----

    @Test fun repsTakeAtMostFourDigits() {
        open(DraftBlock(bench, listOf(DraftSet())))
        compose.onAllNodes(hasContentDescription("Set 1 weight", substring = true), useUnmergedTree = true).onFirst().performClick()
        settle()
        fun key(label: String) { compose.onAllNodes(hasText(label) and hasAnyAncestor(hasTestTag("number pad")), useUnmergedTree = true).onFirst().performClick(); settle(100) }
        key("Next")
        repeat(6) { key("1") }
        assertEquals("1111", sets(0)[0].reps)
    }
}
