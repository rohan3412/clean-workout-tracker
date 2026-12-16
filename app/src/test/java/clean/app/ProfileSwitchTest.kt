package clean.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.WorkoutRow
import kotlinx.coroutines.runBlocking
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
import java.time.LocalDate

/**
 * Rohan (2026-12-15): "switching profiles is buggy". Switch profile opened the edit dialog, whose first field was the current profile's
 * name, so typing a new profile's name there renamed his own; a profile made with a name was then asked its name again by the welcome.
 * Now Switch profile lists the profiles and makes a new one there and then; nothing in it renames a profile.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ProfileSwitchTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var rohan = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    /** Rohan's profile: irregular workouts over months (the comeback history), welcomed long ago. */
    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            rohan = repo.createProfile("Rohan")
            repo.dao.put(Kv("active", rohan.toString()))
            repo.dao.put(Kv("welcome:$rohan", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            val rows = RealisticHistories.comeback(LocalDate.now()).withIndex().flatMap { (n, d) ->
                val date = d.first.atTime(18, 0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                (1..3).map { s -> WorkoutRow((n + 1).toString(), date, "Pull", "3600", "Lat Pulldown (Machine)", s.toString(), d.second.toString(), "8", "", "", "", "", "") }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(rohan, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded && model.workouts.value.isNotEmpty() }
        compose.runOnIdle { model.tab = Tab.Profile }
        compose.waitForIdle()
    }

    /** Real time for the database, and the test clock moved on by hand between looks (a text field blinks its cursor for ever, so the screen is never idle while one shows). */
    private fun until(what: String, ok: () -> Boolean) {
        compose.mainClock.autoAdvance = false
        repeat(200) { if (ok()) return; compose.mainClock.advanceTimeBy(100); Thread.sleep(20); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }
    private fun shows(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun names() = runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.profilesNow().map { it.name } }
    private fun rows(id: Long) = runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.rowCount(id) }

    private fun openSwitch() {
        // The row is the page's last item but one; the list builds rows only as they come into view.
        compose.runOnUiThread { runBlocking { model.tabLists.getValue(Tab.Profile).scrollToItem(7) } }
        until("Switch profile shown") { shows("Switch profile") }
        // The row sits under the dock at the end of the list, so its click is called rather than tapped through the dock.
        compose.onNodeWithText("Switch profile").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        until("the profiles listed") { shows("New profile") }
    }

    @Test fun switchProfileHasNoFieldThatRenamesTheCurrentProfile() {
        launch()
        openSwitch()
        assertEquals("text fields before New profile is tapped", 0, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
    }

    @Test fun aNewProfileIsMadeThereAndThenAndSwitchingBackKeepsBothIntact() {
        launch()
        val before = rows(rohan)
        openSwitch()
        // Typing in a dialog's field never lets Robolectric's screen go idle (its cursor), so the name is given the way Create gives it.
        compose.runOnUiThread { model.profileSwitch = false; model.createProfile("Alex") }
        until("Alex active") { model.profile.value?.name == "Alex" }
        until("welcome for Alex") { model.welcoming }
        // The name was just given: the welcome starts at the next question.
        until("the welcome's units question") { shows("Kilograms or pounds?") || shows("What should we call you?") }
        assertTrue("asked the name again", compose.onAllNodesWithText("What should we call you?").fetchSemanticsNodes().isEmpty())
        compose.runOnUiThread { model.finishWelcome() }
        until("welcome over") { !model.welcoming }
        compose.runOnUiThread { model.tab = Tab.Profile }
        openSwitch()
        compose.onAllNodesWithText("Rohan").onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        until("Rohan active") { model.profile.value?.id == rohan }
        assertEquals(setOf("Rohan", "Alex"), names().toSet())
        assertEquals("Rohan's workouts", before, rows(rohan))
    }

    /** Rohan (2026-12-15): the push, pull and legs chip had % on its first share only, did not say what it was of, and opened the Body page, which does not show it. */
    @Test fun theSplitChipShowsEveryShareWithItsPercentAndOpensItsOwnPage() {
        launch()
        compose.runOnUiThread { runBlocking { model.tabLists.getValue(Tab.Profile).scrollToItem(5) } }
        until("the split chip") { shows("Pull 100") }
        val line = compose.onAllNodesWithText("Last 4 weeks", substring = true).fetchSemanticsNodes()
        assertEquals("the chip says what its figures are of", 1, line.size)
        val words = line[0].config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(" ")
        assertTrue("every share has its %: $words", Regex("push 0\\W%").containsMatchIn(words) && Regex("legs 0\\W%").containsMatchIn(words))
        compose.onAllNodesWithText("Last 4 weeks", substring = true).onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        until("its page") { model.stack.lastOrNull() == Screen.TrainingSplit }
        until("the page's figures") { shows("What counted as pull") }
    }
}
