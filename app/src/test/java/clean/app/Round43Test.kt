package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 43 (2026-12-02, the intro): the welcome is nine steps, one to a page: the questions (the body figure among them), a starter routine, the history, and a last page for
 * the three things that need a permission. A routine picked is added once, and the welcome ends on "Start training".
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round43Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var profileId = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    /** A new, empty profile that has never been welcomed. */
    private fun launchNew() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            for (key in listOf("rest.background", "health.steps", TOUR_SEEN)) repo.dao.remove(key)
            val id = repo.createProfile("Test")
            profileId = id
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.welcoming }
    }

    /** Waits in real time, idling the screen between looks, for what goes through the database and back by the main looper (the test clock does not wait for it). */
    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(50); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }

    private fun page(title: String) = compose.waitUntil(5_000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }

    private fun next(title: String) {
        compose.onNodeWithText("Next").performClick()
        page(title)
    }

    @Test fun theWelcomeIsNineStepsAndEndsOnStartTrainingWithTheRoutineAdded() {
        launchNew()
        page("What should we call you?")
        next("Kilograms or pounds?")
        next("How tall are you?")
        next("What do you weigh?")
        next("Which body figure?")
        compose.onNodeWithTag("figure female").performClick()
        next("How many days a week do you want to train?")
        next("Start from a routine?")
        compose.onNodeWithTag("pack upper-lower").performClick()
        next("Bring your history?")
        compose.onNodeWithText("Start fresh").performClick()
        page("Ready when you are")
        compose.onNodeWithTag("ready alerts").assertExists()
        compose.onNodeWithTag("ready backup").assertExists()
        // Nothing is switched on by being shown.
        assertFalse(model.options.value["rest.background"] == "on")
        assertTrue(model.options.value[AutoBackupKeys.FOLDER].isNullOrEmpty())
        // The routine is added when its page is left; nothing is added before.
        try { compose.waitUntil(5_000) { model.templates.value.map { it.name }.toSet() == setOf("Upper", "Lower") } } catch (e: Throwable) { throw AssertionError("templates were ${model.templates.value.map { it.name }}, message ${model.message}", e) }
        // The figure was asked and answered: it is the profile's own, kept under figure:<profile>.
        compose.waitUntil(5_000) { model.options.value["figure:$profileId"] == "female" }
        compose.onNodeWithText("Start training").performClick()
        compose.waitUntil(5_000) { !model.welcoming }
        compose.waitUntil(5_000) { runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.get("welcome:$profileId") } != null }

        // Right after the welcome the tour is offered. Taking it lights the tabs, then the plus, then four parts of a practice workout; the last one starts a workout.
        until("the offer") { model.tourOffer }
        page("Want a quick tour?")
        compose.onNodeWithTag("tour show").performClick()
        page("Four tabs")
        compose.waitUntil(5_000) { model.tourTargets.containsKey(clean.core.TourTarget.TABS) && model.tourTargets.containsKey(clean.core.TourTarget.PLUS) }
        for (title in listOf("Start a workout here", "Type the weight and reps", "Tick the set", "The rest timer starts itself", "Finish and see your records")) {
            compose.onNodeWithTag("tour next").performClick()
            page(title)
        }
        compose.onNodeWithTag("tour start").performClick()
        compose.waitUntil(5_000) { model.tourStep == null && model.workoutSheet }
        until("tour seen") { model.options.value[TOUR_SEEN] == "yes" }
    }

    @Test fun notNowPutsTheOfferAwayForGoodAndSettingsCanStartTheTourAgain() {
        launchNew()
        compose.runOnIdle { model.finishWelcome() }
        until("the offer") { model.tourOffer }
        page("Want a quick tour?")
        compose.onNodeWithTag("tour not now").performClick()
        until("the offer put away") { !model.tourOffer && model.options.value[TOUR_SEEN] == "yes" }
        assertTrue(model.tourStep == null)
        // The tour is also in Settings, About and help: it starts from the first step with nothing else open.
        compose.runOnIdle { model.startTour() }
        page("Four tabs")
        compose.onNodeWithTag("tour skip").performClick()
        compose.waitUntil(5_000) { model.tourStep == null }
    }

    @Test fun passingTheRoutineAddsNothingAndSkipEndsTheWelcomeAtOnce() {
        launchNew()
        page("What should we call you?")
        next("Kilograms or pounds?")
        next("How tall are you?")
        next("What do you weigh?")
        next("Which body figure?")
        compose.onNodeWithText("Not now").performClick()
        page("How many days a week do you want to train?")
        next("Start from a routine?")
        compose.onNodeWithText("I'll make my own").performClick()
        page("Bring your history?")
        assertTrue(model.templates.value.isEmpty())
        compose.onNodeWithText("Skip").performClick()
        compose.waitUntil(5_000) { !model.welcoming }
        assertTrue(model.templates.value.isEmpty())
        // Nothing was assumed about the figure: with no answer the profile has none stored.
        assertTrue(model.options.value["figure:$profileId"] == null)
    }
}
