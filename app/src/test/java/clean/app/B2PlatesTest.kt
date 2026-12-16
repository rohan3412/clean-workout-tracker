package clean.app

import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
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
import clean.core.standardKit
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
 * B2 stage 2 (audit 2026-12-16): the plates line over the number pad (WO-11, WO-N1) and the "uses a barbell" flag that replaces matching the name.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B2PlatesTest {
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

    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(50); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }
    private fun key(label: String) { compose.onAllNodes(hasText(label) and hasAnyAncestor(hasTestTag("number pad")), useUnmergedTree = true).onFirst().performClick(); settle(100) }
    private fun weightBox(n: Int) { compose.onAllNodes(hasContentDescription("Set $n weight", substring = true), useUnmergedTree = true).onFirst().performClick(); settle() }
    private fun line() = compose.onAllNodes(hasTestTag("plates line"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()
        ?.config?.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString { it.text }

    @Test fun theLineIsWordedAsInTheMockup() {
        assertEquals("Barbell: 60 kg = bar 20 + 20 per side", plateLine(60.0, "kg", standardKit("kg")))
        assertEquals("Barbell: 102.5 kg = bar 20 + 25, 15, 1.25 per side", plateLine(102.5, "kg", standardKit("kg")))
        assertEquals("Barbell: 20 kg = bar 20", plateLine(20.0, "kg", standardKit("kg")))
        assertEquals("Barbell: less than the 20 kg bar", plateLine(10.0, "kg", standardKit("kg")))
    }

    @Test fun theFlagWinsOverTheName() {
        assertTrue(usesBarbell(-1, "Bench Press (Barbell)"))
        assertFalse(usesBarbell(-1, "Squat"))
        assertTrue(usesBarbell(1, "Squat"))
        assertFalse(usesBarbell(0, "Bench Press (Barbell)"))
    }

    @Test fun aBarbellLiftShowsWhatGoesOnTheBarWhileTheWeightIsTyped() {
        open(DraftBlock(bench, listOf(DraftSet())))
        weightBox(1)
        key("6"); key("0")
        assertEquals("Barbell: 60 kg = bar 20 + 20 per side", line())
    }

    @Test fun anExerciseMarkedAsBarbellGetsTheLineAndOneMarkedNotDoesNot() {
        open(DraftBlock("Squat", listOf(DraftSet())))
        weightBox(1)
        key("6"); key("0")
        assertNull("no flag, no brackets: no line", line())
        compose.onAllNodes(hasContentDescription("Exercise options"), useUnmergedTree = true).onFirst().performClick(); settle(300)
        tapText("Uses a barbell")
        settle(600)
        assertEquals(1, runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.settingsNow(model.activeId.value!!) }.first { it.name == "Squat" }.barbell)
        until("the model has the switch") { model.usesBarbell("Squat") }
        weightBox(1)
        assertEquals("Barbell: 60 kg = bar 20 + 20 per side", line())
    }

    @Test fun theFlagSwitchedOffBeatsABarbellName() {
        open(DraftBlock("Row (Barbell)", listOf(DraftSet())))
        go { model.putSetting("Row (Barbell)") { it.copy(barbell = 0) } }
        until("the model has the switch") { !model.usesBarbell("Row (Barbell)") }
        weightBox(1)
        key("6"); key("0")
        assertNull("the flag off beats the name", line())
    }
}
