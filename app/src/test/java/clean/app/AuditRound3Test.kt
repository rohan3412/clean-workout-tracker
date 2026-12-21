package clean.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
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
 * Audit round 3 (2026-12-09), "a safer workout flow": Finish can be undone for ten minutes (E-1), a tap on Previous keeps what was typed (E-2), Add exercise
 * from a card (E-3), the log key in the number pad (E-4), the summary's pinned Done (E-11). The next exercise's place (E-5) is in Round28Test. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class AuditRound3Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private lateinit var repo: Repo
    private var profile = 0L
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val squat = "Squat (Barbell)"

    /** Six invented "Push" workouts of bench and squat (three sets each) behind a fresh profile; [before] runs ahead of the app's start. */
    private fun launch(before: suspend (Repo, Long) -> Unit = { _, _ -> }) {
        runBlocking {
            repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Invented Lifter")
            profile = id
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 6) {
                val date = LocalDate.now().minusDays(30L - w * 4L).atTime(18, 0).format(STRONG_DATE_FORMAT)
                for ((e, exercise) in listOf(bench, squat).withIndex()) {
                    for (s in 1..3) rows += WorkoutRow((w + 1).toString(), date, "Push", "3600", exercise, s.toString(), decimalText(50.0 + w * 2.5 + e * 30), "8", "", "", "", "", "")
                }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
            before(repo, id)
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 6 }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun settle(ms: Long = 300) { compose.waitForIdle(); compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }
    private fun has(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /** An hour-old workout with one ticked bench set, one typed but not ticked, and an untouched squat card, as the screen would hold it. */
    private fun anHourIn() = Draft(
        "Push", System.currentTimeMillis() - 3_600_000,
        listOf(
            DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "100", "5", done = true, ticked = 5), DraftSet(SetType.NORMAL, "90", "6"), DraftSet())),
            DraftBlock(squat, listOf(DraftSet(), DraftSet())),
        ),
        lastDoneMillis = System.currentTimeMillis() - 60_000,
    )

    private fun finishIt(d: Draft = anHourIn()): String {
        compose.runOnIdle { model.putDraft(d) }
        settle()
        var date: String? = null
        compose.runOnIdle { date = model.finishWorkout() }
        waitReal("the workout is saved and held") { model.workouts.value.size == 7 && model.finished != null && model.draft == null }
        return date!!
    }

    // ---- E-1 ----

    @Test fun finishThenUndoWithinTenMinutesReopensTheWorkoutExactlyAsItWas() {
        launch()
        val d = anHourIn()
        val date = finishIt(d)
        assertTrue("the saved workout is offered back", model.canReopen(date))
        assertNotNull("kept on the phone, so a killed app still has it", runBlocking { repo.dao.get("draft:finished:$profile") })
        assertTrue(runBlocking { model.reopenFinished() })
        waitReal("the workout is in progress again") { model.draft != null && model.workouts.value.size == 6 }
        assertEquals("the same draft: its clock runs from the first start, the untouched sets are back", d, model.draft)
        assertNull(model.finished)
        assertNull("the stored offer goes with it", runBlocking { repo.dao.get("draft:finished:$profile") })
        // And it can be finished again.
        compose.runOnIdle { model.finishWorkout() }
        waitReal("saved again") { model.workouts.value.size == 7 && model.finished != null }
    }

    @Test fun afterTenMinutesTheUndoIsGone() {
        launch()
        val date = finishIt()
        val until = model.finished!!.until
        assertFalse("a tap a minute late does nothing", runBlocking { model.reopenFinished(now = until + 60_000) })
        assertNull(model.finished)
        assertFalse(model.canReopen(date))
        assertEquals("the workout stays saved", 7, model.workouts.value.size)
        waitReal("the stored offer is dropped") { runBlocking { repo.dao.get("draft:finished:$profile") } == null }
        assertEquals("ten minutes, not ten seconds", 10 * 60_000L, FINISH_UNDO_MILLIS)
    }

    @Test fun aWorkoutChangedSinceIsNotReplacedByTheOldDraft() {
        launch()
        val date = finishIt()
        compose.runOnIdle { model.setWorkoutNote(date, "Felt heavy") }
        waitReal("the note is saved") { model.allWorkouts.value.firstOrNull { it.date == date }?.notes == "Felt heavy" }
        assertFalse(runBlocking { model.reopenFinished() })
        assertNull(model.draft)
        assertEquals(7, model.workouts.value.size)
        assertNotNull("said why", model.message)
    }

    @Test fun anAppKilledWithinTenMinutesStillOffersIt() {
        val d = anHourIn()
        launch { repo, id ->
            repo.dao.put(Kv("draft:finished:$id", FinishedWorkout("2026-12-09 10:00:00", System.currentTimeMillis() + 5 * 60_000, d, 1).toJson()))
        }
        waitReal("read back at the start") { model.finished != null }
        assertEquals(d, model.finished!!.draft)
        assertTrue(model.finished!!.until > System.currentTimeMillis())
    }

    @Test fun anOfferThatRanOutWhileTheAppWasClosedIsDropped() {
        launch { repo, id ->
            repo.dao.put(Kv("draft:finished:$id", FinishedWorkout("2026-12-09 10:00:00", System.currentTimeMillis() - 1_000, anHourIn(), 1).toJson()))
        }
        waitReal("dropped") { runBlocking { repo.dao.get("draft:finished:$profile") } == null }
        assertNull(model.finished)
    }

    private fun tapUndoFinishAndExpectTheWorkoutBack(touch: Boolean = true) {
        val nodes = compose.onAllNodes(hasText("Undo finish") and androidx.compose.ui.test.hasClickAction())
        // Home's tile may sit below the first screen of the list, where no finger can reach it in a test: its button is then asked to click.
        if (touch) nodes.onFirst().performClick() else nodes.onFirst().performSemanticsAction(SemanticsActions.OnClick)
        settle(500)
        try { waitReal("reopened", 5_000) { model.draft != null } } catch (e: AssertionError) { throw AssertionError("not reopened: message=${model.message} finished=${model.finished != null} stack=${model.stack.toList()} workouts=${model.workouts.value.size}") }
        settle(600)
        assertEquals("the workout page is open again", Screen.Active, model.stack.lastOrNull())
        assertEquals(6, model.workouts.value.size)
    }

    @Test fun theSummaryOffersUndoFinishNextToAPinnedDone() {
        launch()
        val date = finishIt()
        compose.runOnIdle { model.stack.clear(); model.open(Screen.Summary(date)) }
        settle()
        assertTrue("Done is on the page without scrolling", has("Done"))
        assertTrue(has("Undo finish"))
        tapUndoFinishAndExpectTheWorkoutBack()
    }

    @Test fun homesLastWorkoutCardOffersItToo() {
        launch()
        finishIt()
        compose.runOnIdle { model.stack.clear() }
        settle()
        assertTrue(has("Undo finish"))
        tapUndoFinishAndExpectTheWorkoutBack(touch = false)
    }

    @Test fun withAnotherWorkoutRunningThereIsNoUndoFinish() {
        launch()
        val date = finishIt()
        compose.runOnIdle { model.putDraft(Draft("Pull", System.currentTimeMillis())) }
        assertFalse(model.canReopen(date))
        assertFalse(runBlocking { model.reopenFinished() })
        assertEquals(7, model.workouts.value.size)
    }

    // ---- E-2 ----

    private val copyLast = SemanticsMatcher("copies last time") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Copy last time" && !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled) }

    @Test fun aTapOnPreviousNeverTouchesATickedSetAndOffersBackWhatItReplaces() {
        launch()
        compose.runOnIdle { model.putDraft(anHourIn()); model.open(Screen.Active) }
        settle()
        // The ticked set's Previous is not a button: the two open bench sets have one, the squat card's two sets too.
        assertEquals(2 + 2, compose.onAllNodes(copyLast, useUnmergedTree = false).fetchSemanticsNodes().size)
        compose.onAllNodes(copyLast, useUnmergedTree = true).onFirst().performClick()
        settle()
        val sets = model.draft!!.blocks[0].items.filterIsInstance<DraftSet>()
        assertEquals("100", sets[0].weight); assertTrue(sets[0].done)
        assertEquals("the typed numbers were replaced by last time's", "62.5" to "8", sets[1].weight to sets[1].reps)
        assertEquals("Last time copied", model.undos?.text)
        compose.runOnIdle { model.takeBack() }
        val back = model.draft!!.blocks[0].items.filterIsInstance<DraftSet>()[1]
        assertEquals("what was typed is back", "90" to "6", back.weight to back.reps)
    }

    // ---- E-3 ----

    @Test fun addExerciseAfterACardGoesRightAfterItAndAfterItsWholeSuperset() {
        launch()
        compose.runOnIdle {
            model.putDraft(Draft("W", System.currentTimeMillis(), listOf(
                DraftBlock("A", listOf(DraftSet())), DraftBlock("B", listOf(DraftSet()), superset = "s1"), DraftBlock("C", listOf(DraftSet()), superset = "s1"), DraftBlock("D", listOf(DraftSet())),
            )))
            model.addExercise(bench, after = model.draft!!.blocks[0].id)
        }
        assertEquals(listOf("A", bench, "B", "C", "D"), model.draft!!.blocks.map { it.exercise })
        compose.runOnIdle { model.addExercise(squat, after = model.draft!!.blocks[2].id) }
        assertEquals("after the whole superset, which stays whole", listOf("A", bench, "B", "C", squat, "D"), model.draft!!.blocks.map { it.exercise })
    }

    // ---- E-4 ----

    @Test fun theLogKeyTicksTheSetThePadIsOnAndThePadGoesToTheNextSet() {
        launch()
        compose.runOnIdle { model.putDraft(Draft("Push", System.currentTimeMillis(), listOf(DraftBlock(bench, listOf(DraftSet(), DraftSet()))))); model.open(Screen.Active) }
        settle()
        compose.onAllNodes(hasContentDescription("Set 1 weight", substring = true), useUnmergedTree = true).onFirst().performClick()
        settle()
        fun padUp() = compose.onAllNodes(hasTestTag("number pad"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        assertTrue("the pad is up", padUp())
        // Typed through the pad's own keys: weight, Next, reps, then the log key.
        fun key(label: String) { compose.onAllNodes(hasText(label) and hasAnyAncestor(hasTestTag("number pad")), useUnmergedTree = true).onFirst().performClick(); settle(100) }
        key("6"); key("0"); key("Next"); key("8")
        assertFalse((model.draft!!.blocks[0].items[0] as DraftSet).done)
        compose.onAllNodes(hasContentDescription("Log this set"), useUnmergedTree = true).onFirst().performClick()
        settle()
        val first = model.draft!!.blocks[0].items[0] as DraftSet
        assertTrue("logged", first.done)
        assertEquals("60" to "8", first.weight to first.reps)
        assertNotNull("with the rest the tick starts", model.restEnd)
        // B2 WO-4 (Rohan's pick, 2026-12-16): the pad goes on to the next set's weight and stays up.
        assertTrue("the pad is still up", padUp())
        key("7"); key("0")
        assertEquals("on the next set's weight", "70", (model.draft!!.blocks[0].items[1] as DraftSet).weight)
        // On a set that is ticked the key does not un-tick it.
        compose.onAllNodes(hasContentDescription("Set 1 weight", substring = true), useUnmergedTree = true).onFirst().performClick()
        settle()
        compose.onAllNodes(hasContentDescription("Log this set"), useUnmergedTree = true).onFirst().performClick()
        settle()
        assertTrue((model.draft!!.blocks[0].items[0] as DraftSet).done)
    }
}
