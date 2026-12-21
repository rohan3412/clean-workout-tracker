package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
 * B10 stage 7 (Rohan's Q17, KB-10): choosing another profile while a workout runs asks first. Switch and discard throws the workout away, Switch and
 * bring moves it (and its rest) to the other profile, Cancel changes nothing. The workout never stays behind under the old profile or ends on the wrong one.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class B10SwitchWorkoutTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var rohan = 0L
    private var sam = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun launch(samUnit: String = "kg") {
        CleanDb.close()
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            rohan = repo.createProfile("Rohan")
            sam = repo.createProfile("Sam")
            repo.dao.update(repo.dao.profilesNow().first { it.id == sam }.copy(unit = samUnit))
            repo.dao.put(Kv("active", rohan.toString()))
            for (id in listOf(rohan, sam)) repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded && model.profile.value?.id == rohan }
    }

    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(25); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }
    private fun kv(key: String) = runBlocking { CleanDb.open(ApplicationProvider.getApplicationContext()).dao().get(key) }

    private fun startPush() {
        compose.runOnUiThread { model.putDraft(Draft("Push", 1_000L, listOf(DraftBlock("Bench Press (Barbell)", listOf(DraftSet(weight = "60", reps = "8", done = true)))))) }
        until("the draft is stored") { kv("draft:$rohan") != null }
    }

    @Test fun withNoWorkoutRunningTheSwitchIsImmediate() {
        launch()
        compose.runOnUiThread { model.requestSwitch(sam) }
        until("Sam active") { model.profile.value?.id == sam }
        assertNull(model.switchAsk)
    }

    @Test fun withAWorkoutRunningTheSwitchAsksAndCancelChangesNothing() {
        launch()
        startPush()
        compose.runOnUiThread { model.requestSwitch(sam) }
        until("the question") { model.switchAsk != null }
        assertEquals("Rohan", model.switchAsk!!.from.name)
        assertEquals("Sam", model.switchAsk!!.to.name)
        assertNull("bringing is possible here", model.switchAsk!!.bringWhy)
        compose.onNodeWithTag("switch cancel").performClick()
        until("the question gone") { model.switchAsk == null }
        assertEquals(rohan, model.profile.value?.id)
        assertNotNull(model.draft)
        assertNotNull(kv("draft:$rohan"))
        assertNull(kv("draft:$sam"))
    }

    @Test fun switchAndDiscardThrowsTheWorkoutAwayAndShowsTheOtherProfile() {
        launch()
        startPush()
        compose.runOnUiThread { model.requestSwitch(sam) }
        until("the question") { model.switchAsk != null }
        compose.onNodeWithTag("switch discard").performClick()
        until("Sam active") { model.profile.value?.id == sam }
        until("no workout") { model.draft == null }
        until("nothing left under Rohan") { kv("draft:$rohan") == null }
        assertNull(kv("draft:$sam"))
    }

    @Test fun switchAndBringMovesTheWorkoutToTheOtherProfile() {
        launch()
        startPush()
        compose.runOnUiThread { model.requestSwitch(sam) }
        until("the question") { model.switchAsk != null }
        compose.onNodeWithTag("switch bring").performClick()
        until("Sam active") { model.profile.value?.id == sam }
        until("the workout is Sam's") { model.draft?.name == "Push" }
        until("it is stored under Sam") { kv("draft:$sam") != null }
        until("and no longer under Rohan") { kv("draft:$rohan") == null }
        assertEquals("60", (model.draft!!.blocks.single().items.single() as DraftSet).weight)
        assertEquals(1_000L, model.draft!!.startMillis)
    }

    @Test fun aWorkoutIsNotBroughtWhereWeightsMeanSomethingElse() {
        launch(samUnit = "lb")
        startPush()
        compose.runOnUiThread { model.requestSwitch(sam) }
        until("the question") { model.switchAsk != null }
        assertTrue(model.switchAsk!!.bringWhy!!.contains("lb"))
        compose.onNodeWithTag("switch discard").performClick()
        until("Sam active") { model.profile.value?.id == sam }
    }

    @Test fun aWorkoutIsNotBroughtOverTheOtherProfilesOwnWorkout() {
        launch()
        startPush()
        runBlocking { CleanDb.open(ApplicationProvider.getApplicationContext()).dao().put(Kv("draft:$sam", Draft("Legs", 5L).toJson())) }
        compose.runOnUiThread { model.requestSwitch(sam) }
        until("the question") { model.switchAsk != null }
        assertTrue(model.switchAsk!!.bringWhy!!.contains("already"))
        compose.onNodeWithTag("switch cancel").performClick()
        assertTrue("Sam's own workout is untouched", kv("draft:$sam")!!.contains("Legs"))
    }
}
