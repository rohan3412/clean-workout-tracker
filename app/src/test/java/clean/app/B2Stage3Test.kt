package clean.app

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.getOrNull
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
 * B2 stage 3 (audit 2026-12-16, workout logging): the list. WO-1 the card at the top keeps its name and "set 3 of 5" pinned once its own name row has
 * scrolled away, WO-2 the list ends on Finish workout (Add exercise quiet, Cancel small and apart), WO-14 the exercise menu in groups, WO-N2 "+ set like this".
 * All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B2Stage3Test {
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

    private fun count(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size
    private fun top(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top

    // ---- WO-1 ----

    @Test fun onceTheCardsNameRowHasScrolledAwayItsNameAndPlaceStayPinned() {
        open(DraftBlock(bench, List(14) { DraftSet(SetType.NORMAL, "60", "8", done = it < 2, ticked = if (it < 2) it + 1L else 0L) }), DraftBlock(lat, listOf(DraftSet())))
        assertEquals("nothing pinned at the top of the list", 0, count("pinned exercise"))
        compose.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = bottom - 40f, endY = top + 40f, durationMillis = 300) }
        settle(300)
        assertEquals("the band shows", 1, count("pinned exercise"))
        val text = compose.onAllNodes(hasTestTag("pinned exercise"), useUnmergedTree = true).onFirst().fetchSemanticsNode().let { n -> n.children.joinToString(" | ") { c -> c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString { it.text }.orEmpty() } }
        assertTrue("it names the exercise and the next set: $text", text.contains(bench) && text.contains("set 3 of 14"))
    }

    // ---- WO-2 ----

    @Test fun theListEndsOnFinishWorkoutThenAddExerciseThenASmallCancel() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8", done = true, ticked = 1))))
        // Past the first five minutes, when Cancel moves from the top bar to the list end.
        go { model.putDraft(model.draft!!.copy(startMillis = System.currentTimeMillis() - 600_000)) }
        settle(300)
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Cancel workout"))
        settle(300)
        val finish = top("Finish workout"); val add = top("Add exercise"); val cancel = top("Cancel workout")
        assertTrue("all three show: $finish $add $cancel", finish != null && add != null && cancel != null)
        assertTrue("in that order, Cancel with air above it ($finish, $add, $cancel)", finish!! < add!! && add < cancel!! - 30f)
        assertTrue("the top bar's Finish is still there", has("Finish"))
        tapText("Finish workout")
        settle(300)
        assertNull("the workout was finished and saved", model.draft)
    }

    // ---- WO-14 ----

    @Test fun theExerciseMenuHasFourTilesAndThreeCaptionedGroups() {
        open(DraftBlock(bench, listOf(DraftSet())))
        compose.onAllNodes(hasContentDescription("Exercise options"), useUnmergedTree = true).onFirst().performClick(); settle(300)
        val tiles = listOf("Warm-up", "Auto-fill", "Note", "Rest").map { top(it) }
        assertTrue("four tiles: $tiles", tiles.all { it != null })
        // The captions are the app's small capitals (Caption).
        val order = top("ORDER"); val change = top("CHANGE"); val more = top("MORE");
        assertTrue("groups in order under the tiles: ${tiles.maxOf { it!! }} $order $change $more", order != null && change != null && more != null && tiles.maxOf { it!! } < order && order < change && change < more)
        assertTrue("Move up sits in Order and Replace in Change", top("Move up")!! in order!!..change!! && top("Replace exercise")!! in change!!..more!!)
        assertTrue("Progression sits in More", top("Progression")!! > more!!)
        tapText("Note")
        assertTrue("the Note tile adds a note above the sets", model.draft!!.blocks[0].items.first() is DraftNote)
    }

    // ---- WO-N2 ----

    @Test fun plusSetLikeThisCopiesTheSetUnderItWithoutTickingIt() {
        open(DraftBlock(bench, listOf(DraftSet(SetType.DROP, "50", "8", done = true, ticked = 1), DraftSet(SetType.NORMAL, "60", "5"))))
        compose.onAllNodes(hasContentDescription("Change type", substring = true), useUnmergedTree = true).onFirst().performClick(); settle(300)
        tapText("+ set like this")
        settle(300)
        val rows = model.draft!!.blocks[0].items.filterIsInstance<DraftSet>()
        assertEquals(3, rows.size)
        assertEquals("the copy sits right under the set", listOf("50", "50", "60"), rows.map { it.weight })
        assertEquals(SetType.DROP, rows[1].type)
        assertEquals("8", rows[1].reps)
        assertFalse("and is not ticked", rows[1].done)
    }
}
