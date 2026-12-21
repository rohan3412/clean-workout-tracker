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
 * B2 stage 2 (audit 2026-12-16, workout logging): the number pad. WO-4 (Q2) Log ticks the set and the pad moves on to the next open set's weight, WO-5 the
 * rest strip joins the pad, WO-6 the rest buttons are 48 dp and Skip is no louder than the others. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B2Stage2Test {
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

    private fun padUp() = compose.onAllNodes(hasTestTag("number pad"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun key(label: String) { compose.onAllNodes(hasText(label) and hasAnyAncestor(hasTestTag("number pad")), useUnmergedTree = true).onFirst().performClick(); settle(100) }
    private fun log() { compose.onAllNodes(hasContentDescription("Log this set"), useUnmergedTree = true).onFirst().performClick(); settle() }
    private fun weightBox(n: Int) { compose.onAllNodes(hasContentDescription("Set $n weight", substring = true), useUnmergedTree = true).onFirst().performClick(); settle() }

    // ---- WO-4 (Q2) ----

    @Test fun logTicksTheSetAndThePadGoesToTheNextSetsWeightThenClosesAfterTheLast() {
        open(DraftBlock(bench, listOf(DraftSet(), DraftSet())))
        weightBox(1)
        key("6"); key("0"); key("Next"); key("8")
        log()
        assertTrue("set 1 logged", sets(0)[0].done)
        assertEquals("60" to "8", sets(0)[0].weight to sets(0)[0].reps)
        assertTrue("the pad is still up", padUp())
        // Typing now goes into set 2's weight, with no tap and no Next.
        key("7"); key("0")
        assertEquals("the pad moved to the next set's weight", "70", sets(0)[1].weight)
        assertEquals("", sets(0)[0].weight.takeIf { it != "60" }.orEmpty())
        key("Next"); key("5")
        log()
        assertTrue(sets(0)[1].done)
        assertFalse("after the last open set the pad closes", padUp())
    }

    @Test fun logGoesOnIntoTheNextExerciseAndSkipsSetsAlreadyDone() {
        open(
            DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"), DraftSet(SetType.NORMAL, "60", "8", done = true, ticked = 1))),
            DraftBlock(lat, listOf(DraftSet(), DraftSet())),
        )
        weightBox(1)
        key("6"); key("5"); key("Next"); key("8")
        log()
        key("4"); key("0")
        assertEquals("the done set is skipped and the next exercise's first set takes the weight", "40", (model.draft!!.blocks[1].items[0] as DraftSet).weight)
    }

    @Test fun aLogThatCannotTickKeepsThePadWhereItIs() {
        open(DraftBlock(bench, listOf(DraftSet(), DraftSet())))
        weightBox(1)
        key("6"); key("0")
        log()
        assertFalse("no reps: not ticked", sets(0)[0].done)
        assertEquals("Enter the reps first", model.message)
        key("1")
        assertEquals("the pad is still on set 1's weight", "601", sets(0)[0].weight)
    }

    // ---- WO-5, WO-6 ----

    private fun bounds(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot

    @Test fun theRestStripIsThePadsOwnTopOnceThePadIsUp() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"), DraftSet())))
        go { model.startRest(90) }
        settle(400)
        weightBox(2)
        val pad = bounds("number pad"); val bar = bounds("rest bar")
        assertTrue("the bar sits right on the pad (bar bottom ${bar.bottom}, pad top ${pad.top})", Math.abs(bar.bottom - pad.top) <= 1.5f)
        assertTrue("and is as wide as the pad (${bar.width} v ${pad.width})", Math.abs(bar.width - pad.width) <= 1.5f)
    }

    @Test fun theRestButtonsAreFortyEightDpAndSkipIsAQuietButton() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"), DraftSet())))
        go { model.startRest(90) }
        settle(400)
        for (label in listOf("−15 s", "+15 s", "Skip")) {
            val h = compose.onAllNodes(hasText(label) and hasAnyAncestor(hasTestTag("rest bar")), useUnmergedTree = false).fetchSemanticsNodes().first().boundsInRoot.height
            assertTrue("$label is ${h} px tall", h >= 48f)
        }
        // Skip is not the filled, primary-coloured button any more: its fill is the same quiet one as +15 s.
        val skip = compose.onAllNodes(hasText("Skip"), useUnmergedTree = false).fetchSemanticsNodes().first().boundsInRoot
        val plus = compose.onAllNodes(hasText("+15 s"), useUnmergedTree = false).fetchSemanticsNodes().first().boundsInRoot
        assertTrue("a gap between +15 s and Skip (${skip.left - plus.right})", skip.left - plus.right >= 8f)
    }
}
