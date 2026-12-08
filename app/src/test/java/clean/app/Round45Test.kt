package clean.app

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.TOUR_STEPS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * Round 45 (2026-12-03): the welcome's routine is said on its own page, never by a notice over the next heading; the tour shows a practice workout grown out of the
 * plus, lights a part of the screen on every step with its card clear of it, and leaves nothing behind (no workout, draft, rest, template or setting but `tour.seen`)
 * however it ends. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round45Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var profileId = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    /** A new, empty profile that has never been welcomed. */
    private fun launchNew() {
        runBlocking {
            val repo = repo()
            for (key in listOf("rest.background", "health.steps", TOUR_SEEN)) repo.dao.remove(key)
            val id = repo.createProfile("Invented Lifter")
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

    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(50); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }

    private fun page(title: String) = compose.waitUntil(5_000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }

    private fun next(title: String) {
        compose.onNodeWithText("Next").performClick()
        page(title)
    }

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).getBoundsInRoot().let { b ->
        with(compose.onRoot().fetchSemanticsNode().layoutInfo.density) { Rect(b.left.toPx(), b.top.toPx(), b.right.toPx(), b.bottom.toPx()) }
    }

    private fun overlaps(a: Rect, b: Rect) = a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

    /** Everything the profile has stored that a workout could leave: its rows, a draft and its rest, its templates, and the settings (drafts left out). */
    private fun trace(): List<Any?> = runBlocking {
        val dao = repo().dao
        listOf(
            dao.rowCount(profileId), dao.get("draft:$profileId"), dao.get("draft:rest:$profileId"),
            dao.kv().first().filter { it.key != TOUR_SEEN }.map { it.key to it.value }.sortedBy { it.first },
        )
    }

    /** Ends the welcome and takes the offered tour to its first step. */
    private fun intoTheTour() {
        launchNew()
        compose.runOnIdle { model.finishWelcome() }
        until("the offer") { model.tourOffer }
        page("Want a quick tour?")
        compose.onNodeWithText("Six short steps", substring = true).assertExists()
        compose.onNodeWithTag("tour show").performClick()
        page(TOUR_STEPS[0].title)
    }

    /** On the step on show: its part is lit and on the screen, and the card is clear of it. */
    private fun checkStep(step: Int) {
        val target = TOUR_STEPS[step].target
        page(TOUR_STEPS[step].title)
        compose.waitUntil(5_000) { model.tourTargets[target]?.let { it.width > 0f && it.height > 0f } == true }
        compose.waitForIdle()
        val lit = model.tourTargets.getValue(target)
        val screen = compose.onRoot().fetchSemanticsNode().size.toSize()
        assertTrue("$target is on the screen: $lit in $screen", lit.left >= 0f && lit.top >= 0f && lit.right <= screen.width + 0.5f && lit.bottom <= screen.height + 0.5f)
        val card = bounds("tour card")
        assertFalse("the card ($card) covers $target ($lit)", overlaps(card, lit))
        assertEquals(TOUR_STEPS[step].onWorkout, compose.onAllNodesWithTag("tour workout").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun theRoutineIsSaidOnTheNextPageAndNoNoticeCoversAHeading() {
        launchNew()
        page("What should we call you?")
        next("Kilograms or pounds?")
        next("How tall are you?")
        next("What do you weigh?")
        next("Which body figure?")
        next("How many days a week do you want to train?")
        next("Start from a routine?")
        compose.onNodeWithTag("pack upper-lower").performClick()
        next("Bring your history?")
        // Said under the heading of the page that follows, and not by the app's notice.
        compose.onNodeWithTag("welcome note").assertExists()
        compose.onNodeWithText("Added Upper / Lower to your templates.").assertExists()
        assertNull(model.notice)
        until("the routine added") { model.templates.value.map { it.name }.toSet() == setOf("Upper", "Lower") }
        // Anything else the welcome has to say is in the page's flow, clear of the heading.
        compose.runOnIdle { model.message = "An invented notice" }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("An invented notice").fetchSemanticsNodes().isNotEmpty() }
        assertFalse(overlaps(bounds("welcome notice"), bounds("welcome heading")))
    }

    @Test fun theTourWalksThroughAPracticeWorkoutAndLeavesNothingWhenFinished() {
        intoTheTour()
        val before = trace()
        checkStep(0)
        for (step in 1..TOUR_STEPS.lastIndex) {
            compose.onNodeWithTag("tour next").performClick()
            checkStep(step)
            if (step == clean.core.TOUR_REST_STEP) {
                // The practice set is ticked and its rest is up, on the workout's own rest bar; the app's rest never started.
                compose.onNodeWithTag("rest bar").assertExists()
                assertNull(model.restEnd)
            }
            // Nothing is a workout: no draft, nothing open.
            assertNull(model.draft)
            assertTrue(model.stack.isEmpty())
        }
        compose.onNodeWithTag("tour start").performClick()
        compose.waitUntil(5_000) { model.tourStep == null && model.workoutSheet }
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("tour").fetchSemanticsNodes().isEmpty() }
        until("tour seen") { model.options.value[TOUR_SEEN] == "yes" }
        assertNull(model.draft)
        assertTrue(model.workouts.value.isEmpty())
        assertTrue(model.templates.value.isEmpty())
        assertEquals(before, trace())
    }

    @Test fun skipOnTheWorkoutAndBackToHomeLeaveNothing() {
        intoTheTour()
        val before = trace()
        compose.onNodeWithTag("tour next").performClick()
        compose.onNodeWithTag("tour next").performClick()
        checkStep(2)
        // Back from the workout's first step shrinks it back into the plus: Home again, the plus lit.
        compose.onNodeWithTag("tour back").performClick()
        checkStep(1)
        assertTrue(compose.onAllNodesWithTag("tour workout").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("tour back").performClick()
        checkStep(0)
        assertEquals(before, trace())
        // Forward again to the ticked set, and Skip from there.
        repeat(clean.core.TOUR_REST_STEP) { compose.onNodeWithTag("tour next").performClick() }
        checkStep(clean.core.TOUR_REST_STEP)
        compose.onNodeWithTag("tour skip").performClick()
        compose.waitUntil(5_000) { model.tourStep == null }
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("tour").fetchSemanticsNodes().isEmpty() }
        assertFalse(model.workoutSheet)
        assertNull(model.draft)
        assertNull(model.restEnd)
        assertTrue(model.workouts.value.isEmpty())
        assertEquals(before, trace())
    }

    @Test fun withAWorkoutRunningThePlusStepNamesTheRunningWorkout() {
        launchNew()
        compose.runOnIdle { model.finishWelcome() }
        until("the offer") { model.tourOffer }
        compose.runOnIdle { model.declineTour(); model.startWorkout() }
        until("a draft") { model.draft != null }
        compose.runOnIdle { model.startTour() }
        checkStep(0)
        compose.onNodeWithTag("tour next").performClick()
        checkStep(1)
        compose.onNodeWithText(clean.core.TOUR_PLUS_RUNNING_TEXT).assertExists()
        assertTrue(compose.onAllNodesWithText(TOUR_STEPS[1].text).fetchSemanticsNodes().isEmpty())
        // The running workout is left as it was when the tour ends.
        compose.onNodeWithTag("tour skip").performClick()
        compose.waitUntil(5_000) { model.tourStep == null }
        assertEquals("Workout", model.draft?.name)
    }

    @Config(qualifiers = "w320dp-h568dp-mdpi")
    @Test fun onASmallScreenEveryLitPartIsWhollyOnTheScreenAndClearOfTheCard() {
        intoTheTour()
        checkStep(0)
        for (step in 1..TOUR_STEPS.lastIndex) {
            compose.onNodeWithTag("tour next").performClick()
            checkStep(step)
        }
        // Back on the first step leaves the tour, as before.
        repeat(TOUR_STEPS.lastIndex) { compose.onNodeWithTag("tour back").performClick() }
        checkStep(0)
        compose.runOnIdle { model.tourMove(-1) }
        assertEquals(0, model.tourStep)
    }
}
