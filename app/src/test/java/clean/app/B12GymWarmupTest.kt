package clean.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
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
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
 * B12 (MF-2 gym weights, MF-5 warm-up ladder): the two sheets in Settings > Workout > Auto-fill, and suggestions that follow what is saved.
 * Not run on a device.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B12GymWarmupTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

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

    private fun openWorkoutSettings() {
        launch()
        go { model.settingsPage = PAGE_WORKOUT; model.open(Screen.Settings) }
        settle()
    }

    private fun has(text: String, substring: Boolean = false) = compose.onAllNodes(hasText(text, substring = substring), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun tapText(text: String) {
        compose.onAllNodes(hasText(text), useUnmergedTree = true).onFirst().performScrollTo().performTouchInput { click(center) }; settle(300)
    }
    private fun type(tag: String, text: String) { compose.onNode(hasTestTag(tag)).performScrollTo().performTextReplacement(text); settle(200) }
    private fun optionsSet(vararg pairs: Pair<String, String?>) { go { for ((k, v) in pairs) model.setOption(k, v) }; settle(300) }

    @Test fun `nothing is set at first and suggestions are exactly as before`() {
        openWorkoutSettings()
        assertTrue(model.gymWeights("kg").isNone)
        assertNull(model.options.value["warmup.ladder"])
        assertEquals("31.25", model.suggestedEntry("Curl (Dumbbell)", 31.25, "kg"))
        assertEquals("77.3", model.suggestedEntry("Bench Press (Barbell)", 77.3, "kg"))
        assertTrue(has("Warm-up ladder")); assertTrue(has("Weights at your gym"))
    }

    @Test fun `the warm-up ladder is edited, saved as mine and reset`() {
        openWorkoutSettings()
        tapText("Warm-up ladder")
        assertTrue(has("On a 100 kg working weight: 40 × 8, 60 × 5, 80 × 2"))
        type("ladder percent 2", "90")
        assertTrue(has("40 × 8, 60 × 5, 90 × 2", substring = true))
        tapText("Save")
        assertEquals("40x8,60x5,90x2", model.options.value["warmup.ladder"])
        assertTrue("the page says it is mine", has("Mine"))
        tapText("Warm-up ladder")
        tapText("Reset to default")
        assertNull(model.options.value["warmup.ladder"])
        assertTrue(has("On a 100 kg working weight: 40 × 8, 60 × 5, 80 × 2"))
    }

    @Test fun `an unreadable step cannot be saved`() {
        openWorkoutSettings()
        tapText("Warm-up ladder")
        type("ladder percent 0", "")
        assertTrue(has("Percent 1 to 99, reps 1 to 50."))
        tapText("Save")
        assertNull(model.options.value["warmup.ladder"])
    }

    @Test fun `gym weights are saved, used for suggestions, and cleared`() {
        openWorkoutSettings()
        tapText("Weights at your gym")
        type("gym dumbbells", "2.5-20:2.5, 22.5, 25, 30")
        type("gym stack", "5")
        assertTrue(has("becomes", substring = true))
        tapText("Save")
        assertEquals("2.5,5,7.5,10,12.5,15,17.5,20,22.5,25,30", model.options.value["gym.db.kg"])
        assertEquals("5", model.options.value["gym.stack.kg"])
        assertEquals("30", model.suggestedEntry("Curl (Dumbbell)", 31.25, "kg"))
        assertEquals("55", model.suggestedEntry("Leg Press (Machine)", 57.4, "kg"))
        assertEquals("57.4", model.suggestedEntry("Bench Press (Barbell)", 57.4, "kg")) // the bar switch is off
        assertEquals("57.4", model.suggestedEntry("Push Up", 57.4, "kg"))
        tapText("Weights at your gym")
        tapText("Clear")
        assertNull(model.options.value["gym.db.kg"])
        assertEquals("31.25", model.suggestedEntry("Curl (Dumbbell)", 31.25, "kg"))
    }

    @Test fun `a barbell follows the plates only when switched on`() {
        launch()
        optionsSet("plates.kg" to "20|20:2,10:2,5:2,2.5:2,1.25:2")
        assertEquals("62", model.suggestedEntry("Bench Press (Barbell)", 62.0, "kg"))
        optionsSet("gym.bar.kg" to "on")
        assertEquals("62.5", model.suggestedEntry("Bench Press (Barbell)", 62.0, "kg"))
    }

    @Test fun `pounds keep their own set`() {
        launch()
        optionsSet("gym.db.lb" to "5,10,15,20")
        assertTrue(model.gymWeights("kg").isNone)
        assertEquals(listOf(5.0, 10.0, 15.0, 20.0), model.gymWeights("lb").dumbbells)
        // 8 kg is 17.6 lb, shown as 17.5; the lb rack has 15 and 20, halves go up, so 17.5 is 20.
        assertEquals("20", model.suggestedEntry("Curl (Dumbbell)", 8.0, "lb"))
    }
}
