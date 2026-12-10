package clean.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.SetType
import clean.core.rowsFor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Round 59: the rest follows a later change to the card of the set ticked last, counted from the tick; holding a name reorders a corrected workout and a template; Explore, the month calendar and the gym chips. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round59Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel

    private fun go(action: () -> Unit) = compose.runOnIdle(action)

    private fun open(vararg sets: DraftSet, history: List<clean.core.WorkoutRow> = emptyList()) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            if (history.isNotEmpty()) repo.dao.insertRows(history.map { RowEntity.of(id, it) })
        }
        ActivityScenario.launch(MainActivity::class.java).onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded }
        go { model.putDraft(Draft("Workout", System.currentTimeMillis(), listOf(DraftBlock("A", sets.toList())))) }
    }

    private fun change(edit: (List<DraftItem>) -> List<DraftItem>) = go {
        val b = model.draft!!.blocks[0]
        model.blockChanged(0, b, b.copy(items = edit(b.items)))
    }
    private fun set(i: Int, edit: (DraftSet) -> DraftSet) = change { items -> items.mapIndexed { k, s -> if (k == i) edit(s as DraftSet) else s } }
    /** Ticks set [i], then says ten seconds have passed since. */
    private fun tickTenSecondsAgo(i: Int) {
        set(i) { it.copy(done = true) }
        go { model.putDraft(model.draft!!.copy(lastDoneMillis = System.currentTimeMillis() - 10_000)) }
    }
    private fun left() = model.restEnd?.let { ((it - System.currentTimeMillis() + 500) / 1000).toInt() }
    private fun normal() = DraftSet(SetType.NORMAL, "60", "8")
    private fun drop() = DraftSet(SetType.DROP, "40", "8")
    private fun full() = model.restFor("A")

    @Test fun removingTheDropSetAfterATickStartsWhatIsLeftOfTheRest() {
        open(normal(), drop())
        tickTenSecondsAgo(0)
        assertNull(model.restEnd)
        change { it.take(1) }
        assertEquals(full() - 10, left())
    }

    @Test fun makingTheNextSetADropSetStopsTheRestAndMakingItNormalBringsItBack() {
        open(normal(), normal())
        tickTenSecondsAgo(0)
        assertNotNull(model.restEnd)
        set(1) { it.copy(type = SetType.DROP) }
        assertNull(model.restEnd)
        set(1) { it.copy(type = SetType.NORMAL) }
        assertEquals(full() - 10, left())
    }

    @Test fun addingADropSetStopsTheRestAndMarkingTheTickedSetAsAWarmUpDoesToo() {
        open(normal())
        tickTenSecondsAgo(0)
        change { it + drop() }
        assertNull(model.restEnd)
        change { it.take(1) }
        assertEquals(full() - 10, left())
        set(0) { it.copy(type = SetType.WARMUP) }
        assertNull(model.restEnd)
    }

    @Test fun aChangeThatDoesNotChangeTheRestLeavesASkippedRestSkipped() {
        open(normal(), normal())
        tickTenSecondsAgo(0)
        go { model.startRest(0) }
        set(1) { it.copy(weight = "65") }
        change { it + normal() }
        assertNull(model.restEnd)
    }

    @Test fun aFinishedWorkoutBeingCorrectedIsReorderedByHoldingAName() {
        val names = listOf("Bench Press (Barbell)", "Lat Pulldown (Cable)", "Squat (Barbell)")
        open(normal(), history = rowsFor(1, "2025-01-01 10:00:00", "Old", 3600, names.map { NewBlock(it, listOf(NewSet(SetType.NORMAL, 40.0, 5))) }))
        compose.waitUntil(10_000) { model.workouts.value.isNotEmpty() }
        go { model.editWorkout(model.workouts.value.first()) }
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("correct options")).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000); compose.waitForIdle()
        val visible = compose.onAllNodes(hasText(names[0]), useUnmergedTree = true).fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.width > 0f }
        compose.onAllNodes(hasText(names[0]), useUnmergedTree = true)[visible].performTouchInput {
            down(center)
            advanceEventTime(1000)
            repeat(20) { moveBy(Offset(0f, 12f)) }
            up()
        }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000); compose.waitForIdle()
        assertEquals(names.drop(1) + names[0], model.correction!!.blocks.map { it.exercise })
    }

    @Test fun exploreCountsTheWorkoutsAndNarrowsByDates() {
        open(normal(), history = rowsFor(1, "2020-01-01 10:00:00", "Long ago", 3600, listOf(NewBlock("Squat (Barbell)", listOf(NewSet(SetType.NORMAL, 100.0, 5))))))
        compose.waitUntil(10_000) { model.workouts.value.isNotEmpty() }
        go { model.open(Screen.Explore) }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000); compose.waitForIdle()
        fun shows(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().any { it.boundsInRoot.width > 0f }
        assert(shows("500${clean.core.NBSP}kg")) { "the one workout's volume" }
        compose.onAllNodes(hasText("30 days"), useUnmergedTree = true)[0].performClick()
        compose.waitForIdle()
        assert(shows("0${clean.core.NBSP}kg")) { "nothing in the last 30 days" }
    }

    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000); compose.waitForIdle() }
    /** A save goes through the main looper and the database's own threads: both are given time. */
    private fun until(done: () -> Boolean) = compose.waitUntil(10_000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); done() }
    private fun shown(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.width > 0f }

    @Test fun aTemplateIsReorderedByHoldingAName() {
        val names = listOf("Bench Press (Barbell)", "Lat Pulldown (Cable)", "Squat (Barbell)")
        open(normal())
        go { model.save(Template(0, "Push", names.map { clean.core.TemplateBlock(it, listOf(SetType.NORMAL)) }, "")) }
        until { model.templates.value.isNotEmpty() }
        go { model.open(Screen.TemplateEdit(model.templates.value.first().id)) }
        settle()
        compose.onAllNodes(hasText(names[0]), useUnmergedTree = true)[shown(names[0])].performTouchInput {
            down(center)
            advanceEventTime(1000)
            repeat(20) { moveBy(Offset(0f, 12f)) }
            up()
        }
        settle()
        val order = names.drop(1) + names[0]
        assertEquals(order, order.sortedBy { compose.onAllNodes(hasText(it), useUnmergedTree = true)[shown(it)].fetchSemanticsNode().positionInRoot.y })
        compose.onAllNodes(hasText("Save"), useUnmergedTree = true)[shown("Save")].performClick()
        until { model.templates.value.first().blocks.map { it.exercise } == order }
    }

    private val today = java.time.LocalDate.now()
    private fun workout(number: Int, at: String, name: String, exercise: String) =
        rowsFor(number, "$today $at", name, 3600, listOf(NewBlock(exercise, listOf(NewSet(SetType.NORMAL, 100.0, 5)))))

    @Test fun theMonthCalendarStopsAtTodayAndMarksIt() {
        open(normal(), history = workout(1, "00:00:00", "Early", "Squat (Barbell)"))
        compose.waitUntil(10_000) { model.workouts.value.isNotEmpty() }
        go { model.open(Screen.Month(today.toString().take(7))) }
        settle()
        assertEquals(1, compose.onAllNodes(hasTestTag("today"), useUnmergedTree = true).fetchSemanticsNodes().size)
        val tomorrow = today.plusDays(1)
        val day = kotlinx.datetime.LocalDate(tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth)
        assertEquals(0, compose.onAllNodes(hasContentDescription(prettyDay(day), substring = true), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test fun aGymChipNarrowsTheStatisticsPages() {
        open(normal(), history = workout(1, "00:00:00", "Home day", "Squat (Barbell)") + workout(2, "00:00:01", "Away day", "Deadlift (Barbell)"))
        compose.waitUntil(10_000) { model.workouts.value.size == 2 }
        go { model.setWorkoutGym(model.workouts.value[0].date, "Home Gym"); model.setWorkoutGym(model.workouts.value[1].date, "Hotel Gym") }
        until { model.gymsInUse.value.size == 2 }
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        for (screen in listOf(
            Screen.Trends, Screen.YearReview(today.year), Screen.MuscleDetail(clean.core.Muscle.entries.first()), Screen.HeadDetail(clean.core.Head.entries.first()),
            Screen.Week(monday.toString()), Screen.Month(today.toString().take(7)), Screen.PersonalBests,
        )) {
            go { model.open(screen) }
            settle()
            val chip = shown("Hotel Gym")
            assert(chip >= 0) { "no gym chips on $screen" }
            compose.onAllNodes(hasText("Hotel Gym"), useUnmergedTree = true)[chip].performClick()
            settle()
            if (screen == Screen.PersonalBests) {
                assert(shown("Deadlift (Barbell)") >= 0) { "the hotel's lift" }
                assert(shown("Squat (Barbell)") < 0) { "the other gym's lift is still there" }
            }
            go { model.back() }
            settle()
        }
    }

    private fun restorePrefs() = ApplicationProvider.getApplicationContext<android.content.Context>().getSharedPreferences("restore", android.content.Context.MODE_PRIVATE)
    private fun there(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun afterARestoreWhatThePhoneStillNeedsIsAskedForAndCanBeSkipped() {
        restorePrefs().edit().putBoolean("check", true).commit()
        open(normal())
        go { model.setOption(AutoBackupKeys.FOLDER, "content://clean.test/tree/gone"); model.setOption("photos.lock", "on") }
        // The page reads the options again as they change; opened afresh it lists what is missing with them.
        until { model.options.value["photos.lock"] == "on" }
        go { model.closeRestoreCheck() }
        settle()
        restorePrefs().edit().putBoolean("check", true).commit()
        ActivityScenario.launch(MainActivity::class.java).onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        until { model.loaded }
        compose.waitUntil(10_000) { there("restore FOLDER") }
        assert(there("restore NOTIFICATIONS")) { "notifications are not allowed yet" }
        assert(!there("restore HEALTH")) { "Health Connect was never switched on" }
        compose.onAllNodes(hasText("Skip for now"), useUnmergedTree = true)[0].performClick()
        settle()
        assert(!model.restoreCheck && !restorePrefs().getBoolean("check", true)) { "the page stays closed" }
    }

    @Test fun theBackupFolderCanBeChosenOnTheChecklist() {
        restorePrefs().edit().putBoolean("check", true).commit()
        open(normal())
        go { model.setOption(AutoBackupKeys.FOLDER, "content://clean.test/tree/gone"); model.setOption(AutoBackupKeys.FREQ, "daily") }
        until { model.options.value[AutoBackupKeys.FREQ] == "daily" }
        go { model.closeRestoreCheck() }
        settle()
        restorePrefs().edit().putBoolean("check", true).commit()
        lateinit var activity: MainActivity
        ActivityScenario.launch(MainActivity::class.java).onActivity { activity = it; model = ViewModelProvider(it)[AppModel::class.java] }
        until { model.loaded }
        compose.waitUntil(10_000) { there("restore FOLDER") }
        compose.onAllNodes(hasContentDescription("Choose: Backup folder"), useUnmergedTree = true)[0].performClick()
        settle()
        val asked = org.robolectric.Shadows.shadowOf(activity).nextStartedActivityForResult
        assertNotNull("the folder picker is asked for", asked)
        val tree = android.net.Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ABackups")
        go { org.robolectric.Shadows.shadowOf(activity).receiveResult(asked.intent, android.app.Activity.RESULT_OK, android.content.Intent().setData(tree).addFlags(3 or 64)) }
        until { model.options.value[AutoBackupKeys.FOLDER] == tree.toString() }
        settle()
    }
}
