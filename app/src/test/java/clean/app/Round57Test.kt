package clean.app

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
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
 * Round 57 (the user's asks): a new workout's gym is asked for or is the main gym, and is in sight during and after it; an exercise's variations are
 * chips on its page and stay out of the Library's A to Z; a search on History is still there after a workout opened from it is closed. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round57Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val plain = "Lat Pulldown (Cable)"
    private val wide = "Lat Pulldown (Cable) (Wide Grip)"
    private val stacked = "Lat Pulldown (Cable) (Neutral Grip) (Shoulder Width)"

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Three pulldown workouts: plain, wide grip, then the stacked one, three days apart. */
    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = listOf(plain, wide, stacked).mapIndexed { i, name ->
                WorkoutRow((i + 1).toString(), date(10L - i * 3), "Pull", "3600", name, "1", "50", "10", "", "", "", "", "")
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 3 }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun textCount(text: String) = compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().size
    private fun chosen(text: String) = compose.onAllNodes(hasText(text) and isSelected()).fetchSemanticsNodes().isNotEmpty()

    /** A workout with one done set, finished; its date. */
    private fun finishOne(): String {
        go { model.putDraft(model.draft!!.copy(blocks = listOf(DraftBlock(plain, listOf(DraftSet(SetType.NORMAL, "50", "10", done = true)))))) }
        repeat(10) { compose.waitForIdle(); Thread.sleep(50) }
        var date: String? = null
        go { date = model.finishWorkout() }
        return date!!
    }

    private fun mainGym() {
        go { model.setMainGym("Northside Gym") }
        waitReal("main") { model.mainGym.value == "Northside Gym" }
    }

    @Test
    fun `using the main gym, a new workout shows it and is saved at it`() {
        launch()
        mainGym()
        go { model.startWorkout() }
        waitReal("the main gym on the note line") { textCount("Northside Gym") > 0 }
        val date = finishOne()
        waitReal("saved at the main gym") { model.workoutGyms.value[date] == "Northside Gym" }
    }

    @Test
    fun `asking every time, a new workout says Add gym and is saved at no gym unless one is picked`() {
        launch()
        mainGym()
        go { model.setGymAsk(true) }
        waitReal("asking") { model.gymAsk.value }
        go { model.startWorkout() }
        waitReal("Add gym in sight") { textCount("Add gym") > 0 }
        assertEquals(0, textCount("Northside Gym"))
        val date = finishOne()
        repeat(10) { compose.waitForIdle(); Thread.sleep(50) }
        assertNull(model.workoutGyms.value[date])
        // After it: the summary says Add gym too, and a gym picked there is the workout's.
        go { model.open(Screen.Summary(date)) }
        waitReal("Add gym on the summary") { textCount("Add gym") > 0 }
        go { model.setWorkoutGym(date, "Hotel Gym") }
        waitReal("its gym on the summary") { textCount("Hotel Gym") > 0 }
    }

    @Test
    fun `asking every time, a gym picked during the workout is the one saved`() {
        launch()
        mainGym()
        go { model.setGymAsk(true) }
        waitReal("asking") { model.gymAsk.value }
        go { model.startWorkout() }
        waitReal("the workout") { model.draft != null }
        go { model.putDraft(model.draft!!.copy(gym = "Northside Gym")) }
        waitReal("the gym in sight") { textCount("Northside Gym") > 0 && textCount("Add gym") == 0 }
        val date = finishOne()
        waitReal("saved") { model.workoutGyms.value[date] == "Northside Gym" }
    }

    @Test
    fun `an exercise's variations are chips that move the page along, and Back goes where it went`() {
        launch()
        go { model.open(Screen.History) }
        waitReal("history") { textCount("Pull") > 0 }
        go { model.open(Screen.ExerciseDetail(wide)) }
        waitReal("the chips") { textCount("Standard") > 0 && textCount("Neutral Grip · Shoulder Width") > 0 && chosen("Wide Grip") }
        assertEquals(listOf(plain, stacked, wide), model.familyOf(wide))
        compose.onAllNodes(hasTestTag("variation chip") and hasText("All")).onFirst().performClick()
        waitReal("All of them") { model.stack.lastOrNull() == Screen.Family(plain) && textCount("Variations done") > 0 }
        compose.onAllNodes(hasTestTag("variation chip") and hasText("Standard")).onFirst().performClick()
        waitReal("the standard one") { (model.stack.lastOrNull() as? Screen.ExerciseDetail)?.name == plain }
        // Moved along, not deeper: one Back is History.
        go { model.back() }
        waitReal("back on History") { model.stack.lastOrNull() == Screen.History }
    }

    @Test
    fun `the Library's A to Z lists the parent once, with its variations in Recent and search`() {
        launch()
        waitReal("the library") { model.libraryReady != null }
        val keys = model.libraryReady!!.rows.map { it.key }
        assertTrue(keys.toString(), "a:$plain" in keys)
        assertTrue(keys.toString(), "a:$wide" !in keys && "a:$stacked" !in keys)
        assertTrue(keys.toString(), "r:$wide" in keys && "r:$stacked" in keys)
        val parent = model.libraryReady!!.rows.first { it.key == "a:$plain" }
        assertTrue(parent.variations >= 2)
    }

    @Test
    fun `Back from a page opened from a Library search closes the page and keeps the search`() {
        launch()
        go { model.tab = Tab.Exercises }
        waitReal("the library") { compose.onAllNodes(hasContentDescription("Search exercises")).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasContentDescription("Search exercises")).onFirst().performClick()
        waitReal("the field") { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("pulldown")
        waitReal("typed") { compose.onAllNodes(hasSetTextAction() and hasText("pulldown", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        go { model.open(Screen.ExerciseDetail(wide)) }
        waitReal("the page") { model.stack.lastOrNull() is Screen.ExerciseDetail }
        // The phone's Back, once (a frame after the page opened, as a finger is: the field under the page has been told it is not in front, `FrontBackHandler`).
        compose.waitForIdle()
        launched!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitReal("the page closed") { model.stack.isEmpty() }
        waitReal("the search kept") { compose.onAllNodes(hasSetTextAction() and hasText("pulldown", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `a search on History is still there after a workout opened from it is closed`() {
        launch()
        go { model.open(Screen.History) }
        waitReal("history") { compose.onAllNodes(hasContentDescription("Search history")).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasContentDescription("Search history")).onFirst().performClick()
        waitReal("the field") { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Shoulder")
        waitReal("typed") { compose.onAllNodes(hasSetTextAction() and hasText("Shoulder", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        go { model.open(Screen.WorkoutDetail(model.workouts.value.last().date)) }
        waitReal("the workout") { model.stack.lastOrNull() is Screen.WorkoutDetail }
        go { model.back() }
        waitReal("the search kept") { compose.onAllNodes(hasSetTextAction() and hasText("Shoulder", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }
}
