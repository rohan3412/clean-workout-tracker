package clean.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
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
 * Round 55 (the user's asks, 2026-12-05): Home's date opens the calendar; a hold on a workout card's unit switches that exercise between kg
 * and lb, the typed weights with it; each workout has a gym, a main one by default, and a gym can be left out of the stats; the variation
 * list puts the one nearest the current exercise first. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round55FeaturesTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Six invented bench workouts over three weeks. */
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
            val rows = (0 until 6).map { w ->
                WorkoutRow((w + 1).toString(), date(20L - w * 3L), "Push", "3600", "Bench Press (Barbell)", "1", decimalText(60.0 + w * 2.5), "5", "", "", "", "", "")
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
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

    private fun go(action: () -> Unit) = compose.runOnIdle(action)

    @Test
    fun `a tap on Home's date opens the calendar at today`() {
        launch()
        compose.onNode(SemanticsMatcher("opens the calendar") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Open the calendar" }).performClick()
        waitReal("the calendar") { model.stack.lastOrNull() is Screen.Calendar }
        assertEquals(LocalDate.now().toString(), (model.stack.last() as Screen.Calendar).day)
    }

    @Test
    fun `switching an exercise's unit keeps the typed load, and Undo puts it back exactly`() {
        launch()
        go { model.startWorkout(); model.addExercise("Bench Press (Barbell)") }
        waitReal("the draft") { model.draft?.blocks?.size == 1 }
        go {
            val d = model.draft!!
            model.blockChanged(0, d.blocks[0], d.blocks[0].copy(items = listOf(DraftSet(weight = "100", reps = "5"), DraftSet(weight = "61.25", reps = "5"))))
        }
        fun weights() = model.draft!!.blocks[0].items.map { (it as DraftSet).weight }
        waitReal("the sets") { weights() == listOf("100", "61.25") }
        go { model.flipUnit("Bench Press (Barbell)") }
        waitReal("lb") { model.unitOf("Bench Press (Barbell)") == "lb" }
        assertEquals(listOf("220.5", "135"), weights())
        // Other exercises keep the profile's unit.
        assertEquals("kg", model.unitOf("Squat (Barbell)"))
        // Back to kg by another hold: the same numbers as typed.
        go { model.flipUnit("Bench Press (Barbell)") }
        waitReal("kg") { model.unitOf("Bench Press (Barbell)") == "kg" }
        assertEquals(listOf("100", "61.25"), weights())
    }

    @Test
    fun `flipping a weight's unit there and back gives a plate's weight again`() {
        for (kg in listOf(20.0, 61.25, 62.5, 100.0, 142.5, 200.0)) {
            val lb = flipWeight(kg, "kg", "lb")
            assertEquals("$kg kg", decimalText(kg).removeSuffix(".0"), flipWeight(lb.toDouble(), "lb", "kg"))
        }
        assertEquals("45", flipWeight(45.0, "lb", "lb"))
    }

    @Test
    fun `a gym left out of the stats takes its workouts out, and the main gym comes first`() {
        launch()
        val away = model.workouts.value[2].date
        go { model.setMainGym("Northside Gym") }
        waitReal("main gym") { model.mainGym.value == "Northside Gym" }
        go { model.setWorkoutGym(away, "Hotel Gym") }
        waitReal("the away gym") { model.workoutGyms.value[away] == "Hotel Gym" }
        // gymsInUse follows workoutGyms (which runs on Default since audit round 7), so it is waited for too.
        waitReal("in use") { "Hotel Gym" in model.gymsInUse.value }
        assertEquals("Northside Gym", model.gymsInUse.value.first())
        go { model.setGymLeftOut("Hotel Gym", true) }
        waitReal("left out") { model.workouts.value.size == 5 }
        assertTrue(model.workouts.value.none { it.date == away })
        go { model.setGymLeftOut("Hotel Gym", false) }
        waitReal("back in") { model.workouts.value.size == 6 }
        // An existing gym's spelling is kept.
        go { model.setWorkoutGym(away, "hotel gym") }
        waitReal("spelling") { model.workoutGyms.value[away] == "Hotel Gym" }
    }

    @Test
    fun `the variation nearest the current exercise comes first, then the most recent`() {
        val options = listOf("Shoulder Press (Band)", "Shoulder Press (Machine)", "Shoulder Press (Cable)", "Shoulder Press (Dumbbell)")
        val last = mapOf("Shoulder Press (Machine)" to "2025-03-01 10:00:00", "Shoulder Press (Band)" to "2025-01-01 10:00:00")
        val sorted = options.sortedWith(variationOrder("Cable Shoulder Press") { last[it] })
        assertEquals(listOf("Shoulder Press (Cable)", "Shoulder Press (Machine)", "Shoulder Press (Band)", "Shoulder Press (Dumbbell)"), sorted)
    }
}
