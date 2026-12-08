package clean.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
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

/**
 * Round 56 (the user's picks from the Round 55 ideas page): the calendar marks a workout away from the main gym; an exercise's page shows one gym's
 * bests; the finish summary names first times; holding a set's weight shows it in the other unit. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round56Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    // A machine and a free weight: both pages open on every gym (Round 57; Round 56 opened a machine's on its main gym).
    private val bench = "Chest Press (Machine)"
    private val curl = "Bicep Curl (Dumbbell)"

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** [count] bench workouts [gap] days apart, 60 kg and 2.5 kg more each time; the newest also has [newExercise] when given, and each one [every] (20 kg) when given. */
    private fun launch(count: Int, gap: Long, newExercise: String? = null, every: String? = null) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until count) {
                val at = date((count - 1 - w) * gap + 1)
                rows += WorkoutRow((w + 1).toString(), at, "Push", "3600", bench, "1", decimalText(60.0 + w * 2.5), "5", "", "", "", "", "")
                if (every != null) rows += WorkoutRow((w + 1).toString(), at, "Push", "3600", every, "2", "20", "10", "", "", "", "", "")
                if (w == count - 1 && newExercise != null) rows += WorkoutRow((w + 1).toString(), at, "Push", "3600", newExercise, "1", "20", "10", "", "", "", "", "")
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == count }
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
    private fun chosen(gym: String) = compose.onAllNodes(androidx.compose.ui.test.hasText(gym) and androidx.compose.ui.test.isSelected()).fetchSemanticsNodes().isNotEmpty()
    private fun tagCount(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size

    /** The third workout of six (65 kg) at an away gym; the rest at the main one, each written on it (Round 57: no gym means no gym). */
    private fun withAwayWorkout(): String {
        launch(6, 3)
        val away = model.workouts.value[2].date
        go { model.setMainGym("Northside Gym") }
        waitReal("main") { model.mainGym.value == "Northside Gym" }
        val home = model.workouts.value.map { it.date } - away
        go { model.setGymOf(home, "Northside Gym") }
        waitReal("the five at the main gym") { home.all { model.workoutGyms.value[it] == "Northside Gym" } }
        // Not something a test then takes back with its own Undo.
        go { model.dismissUndo() }
        go { model.setWorkoutGym(away, "Hotel Gym") }
        waitReal("away") { model.workoutGyms.value[away] == "Hotel Gym" }
        return away
    }

    @Test
    fun `the calendar marks the day of a workout away from the main gym`() {
        withAwayWorkout()
        go { model.open(Screen.Calendar(LocalDate.now().toString())) }
        waitReal("the dot") { tagCount("away gym") == 1 }
        // Back at the main gym: no dot.
        go { model.setWorkoutGym(model.workouts.value[2].date, "Northside Gym") }
        waitReal("no dot") { tagCount("away gym") == 0 }
    }

    @Test
    fun `an exercise's page shows one gym's bests from its gym chips`() {
        withAwayWorkout()
        go { model.open(Screen.ExerciseDetail(bench, tab = EXERCISE_TABS.indexOf("PRs"))) }
        // Every gym at first, the machine's too (Round 57).
        waitReal("every gym's records") { textCount("72.5") > 0 && textCount("Hotel Gym") > 0 && !chosen("Northside Gym") && !chosen("Hotel Gym") }
        compose.onAllNodesWithText("Hotel Gym", useUnmergedTree = true).onFirst().performClick()
        waitReal("the hotel's records") { textCount("72.5") == 0 && textCount("65") > 0 && chosen("Hotel Gym") }
        // The chip again: every gym.
        compose.onAllNodesWithText("Hotel Gym", useUnmergedTree = true).onFirst().performClick()
        waitReal("all gyms again") { textCount("72.5") > 0 && !chosen("Hotel Gym") && !chosen("Northside Gym") }
    }

    @Test
    fun `the exercise's page has no gym chips while it was done at one gym`() {
        launch(6, 3)
        go { model.setMainGym("Northside Gym") }
        waitReal("main") { model.mainGym.value == "Northside Gym" }
        go { model.open(Screen.ExerciseDetail(bench, tab = EXERCISE_TABS.indexOf("PRs"))) }
        waitReal("the records") { textCount("72.5") > 0 }
        assertEquals(0, textCount("Northside Gym"))
    }

    @Test
    fun `a free weight's page and a machine's both open on every gym`() {
        launch(6, 3, every = curl)
        go { model.setMainGym("Northside Gym") }
        waitReal("main") { model.mainGym.value == "Northside Gym" }
        go { model.setGymOf(model.workouts.value.map { it.date }, "Northside Gym") }
        waitReal("home") { model.workoutGyms.value.size == 6 }
        go { model.setWorkoutGym(model.workouts.value[2].date, "Hotel Gym") }
        waitReal("away") { model.workoutGyms.value.values.count { it == "Hotel Gym" } == 1 }
        go { model.open(Screen.ExerciseDetail(bench, tab = EXERCISE_TABS.indexOf("PRs"))) }
        waitReal("the machine on every gym") { textCount("Hotel Gym") > 0 }
        assertTrue(!chosen("Hotel Gym") && !chosen("Northside Gym"))
        // The dumbbells have the chips too, none chosen: every gym.
        go { model.open(Screen.ExerciseDetail(curl, tab = EXERCISE_TABS.indexOf("PRs"))) }
        waitReal("the dumbbells' page") { textCount("Bicep Curl") > 0 && textCount("Hotel Gym") > 0 }
        assertTrue(!chosen("Hotel Gym") && !chosen("Northside Gym"))
    }

    @Test
    fun `a gym left out of the stats keeps its free weights in them`() {
        launch(6, 3, newExercise = curl)
        val newest = model.workouts.value.last().date
        go { model.setMainGym("Northside Gym") }
        waitReal("main") { model.mainGym.value == "Northside Gym" }
        go { model.setWorkoutGym(newest, "Hotel Gym") }
        waitReal("away") { model.workoutGyms.value[newest] == "Hotel Gym" }
        go { model.setGymLeftOut("Hotel Gym", true) }
        waitReal("the machine left out, the dumbbells kept") { model.workouts.value.last().let { it.date == newest && it.blocks.map { b -> b.exercise } == listOf(curl) } }
        assertEquals(6, model.workouts.value.size)
        assertEquals(2, model.allWorkouts.value.last().blocks.size)
        // Round 57: the workouts without a gym of their own are at none, so leaving the main gym out takes none of them out.
        go { model.setGymLeftOut("Northside Gym", true) }
        waitReal("left out") { model.leftOutGyms.value.size == 2 }
        repeat(5) { compose.waitForIdle(); Thread.sleep(50) }
        assertEquals(6, model.workouts.value.size)
        // Put at the main gym, the machine-only ones drop out.
        go { model.setGymOf(model.workouts.value.map { it.date } - newest, "Northside Gym") }
        waitReal("only the hotel's dumbbells") { model.workouts.value.size == 1 }
    }

    @Test
    fun `a finished workout shows its own gym, and one with none says Add gym`() {
        withAwayWorkout()
        val first = model.workouts.value[0].date
        go { model.setWorkoutGym(first, "") }
        waitReal("taken off") { model.workoutGyms.value[first] == null }
        go { model.open(Screen.WorkoutDetail(first)) }
        waitReal("no gym of its own") { textCount("Add gym") > 0 }
        go { model.setWorkoutGym(first, "Northside Gym") }
        waitReal("its gym on the note line") { textCount("Northside Gym") > 0 && textCount("Add gym") == 0 }
    }

    @Test
    fun `gyms switched off hide every gym and leave nothing out of the stats, and come back as they were`() {
        val away = withAwayWorkout()
        go { model.setGymLeftOut("Hotel Gym", true) }
        waitReal("the hotel left out") { model.workouts.value.size == 5 }
        go { model.setOption(GYMS_KEY, "off") }
        waitReal("nothing left out") { model.workouts.value.size == 6 }
        go { model.open(Screen.WorkoutDetail(away)) }
        waitReal("the workout") { textCount("65 kg") > 0 }
        assertEquals(0, textCount("Hotel Gym"))
        go { model.open(Screen.Calendar(LocalDate.now().toString())) }
        compose.waitForIdle()
        assertEquals(0, tagCount("away gym"))
        go { model.setOption(GYMS_KEY, "on") }
        waitReal("left out again") { model.workouts.value.size == 5 }
        assertEquals("Hotel Gym", model.workoutGyms.value[away])
        // Back in the stats, the away workout's day has its dot again.
        go { model.setGymLeftOut("Hotel Gym", false) }
        waitReal("the dot again") { tagCount("away gym") == 1 }
    }

    @Test
    fun `the summary names first times once the lifter is seasoned`() {
        launch(13, 3, newExercise = "Incline Bench Press (Dumbbell)")
        val last = model.workouts.value.last().date
        waitReal("the records") { model.prs.value[last] != null }
        go { model.open(Screen.Summary(last)) }
        waitReal("first times") { textCount("First times") == 1 }
    }

    @Test
    fun `holding a set's weight shows it in the other unit`() {
        withAwayWorkout()
        val day = model.workouts.value[2].date
        go { model.open(Screen.WorkoutDetail(day)) }
        waitReal("the set") { textCount("65 kg × 5") > 0 }
        val at = compose.onAllNodesWithText("65 kg × 5", useUnmergedTree = true).onFirst().fetchSemanticsNode().boundsInRoot.center
        val root = compose.onAllNodes(isRoot()).onFirst()
        root.performTouchInput { down(at) }
        compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
        val peek = compose.onAllNodes(hasTestTag("unit peek"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.let(::texts).orEmpty()
        root.performTouchInput { up() }
        assertTrue("peek: $peek", peek.any { it == "65 kg = 143.5 lb" })
    }

    @Test
    fun `changing the main gym changes no past workout, and Undo puts it back`() {
        launch(6, 3)
        go { model.setMainGym("Northside Gym") }
        waitReal("main") { model.mainGym.value == "Northside Gym" }
        val away = model.workouts.value[2].date
        go { model.setWorkoutGym(away, "Hotel Gym") }
        waitReal("away") { model.workoutGyms.value[away] == "Hotel Gym" }
        go { model.setMainGym("City Gym") }
        waitReal("the new main gym") { model.mainGym.value == "City Gym" }
        repeat(5) { compose.waitForIdle(); Thread.sleep(50) }
        // Round 57: no gym means no gym; nothing is written onto the five without one (Round 56 wrote the old main gym on them).
        assertEquals(mapOf(away to "Hotel Gym"), model.workoutGyms.value)
        go { model.takeBack() }
        waitReal("undone") { model.mainGym.value == "Northside Gym" }
        assertEquals(mapOf(away to "Hotel Gym"), model.workoutGyms.value)
    }

    @Test
    fun `the gym of many workouts is set at once, spelt as in use, and Undo puts each back`() {
        withAwayWorkout()
        val before = model.workoutGyms.value
        val dates = model.workouts.value.take(4).map { it.date }
        go { model.setGymOf(dates, "hotel gym") }
        waitReal("four at the hotel") { dates.all { model.workoutGyms.value[it] == "Hotel Gym" } }
        go { model.takeBack() }
        waitReal("undone") { model.workoutGyms.value == before }
    }

    @Test
    fun `Settings' Gyms puts the newest workout at a gym chosen`() {
        withAwayWorkout()
        val newest = model.allWorkouts.value.last().date
        go { model.open(Screen.Settings) }
        waitReal("settings") { compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Search settings")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Search settings").performClick(); compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("gyms")
        waitReal("the result") { tagCount("result s-during") > 0 }
        compose.onAllNodes(hasTestTag("result s-during")).onFirst().performClick()
        waitReal("the row") { textCount("Your main gym, and where past workouts were") > 0 }
        // The row may be below the fold: brought into view first, then tapped.
        compose.onAllNodes(androidx.compose.ui.test.hasText("Your main gym, and where past workouts were", substring = true) and androidx.compose.ui.test.hasClickAction()).onFirst()
            .performScrollTo().performClick()
        waitReal("the sheet") { textCount("SET THE GYM OF PAST WORKOUTS") > 0 }
        assertTrue(textCount("5 workouts") > 0)
        compose.onAllNodesWithText("Hotel Gym", useUnmergedTree = true).fetchSemanticsNodes().size.let { assertTrue(it >= 2) }
        // The chip under "Set the gym of past workouts" (the last "Hotel Gym" on the sheet), then the button.
        compose.onAllNodesWithText("Hotel Gym", useUnmergedTree = true).let { it[it.fetchSemanticsNodes().size - 1] }.performClick()
        waitReal("the button") { textCount("Put 1 workout at Hotel Gym") > 0 }
        compose.onAllNodesWithText("Put 1 workout at Hotel Gym", useUnmergedTree = true).onFirst().performClick()
        waitReal("the newest at the hotel") { model.workoutGyms.value[newest] == "Hotel Gym" }
    }

    private fun texts(node: SemanticsNode): List<String> =
        (node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) + node.children.flatMap { texts(it) }
}
