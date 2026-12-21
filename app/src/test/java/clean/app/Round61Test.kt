package clean.app

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.shortNumber
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 61 (2026-12-20, from the inbox): the dock slides away while a page is scrolled down and returns on a scroll up, never during a running workout;
 * the weight page has a BMI line under its chart that opens the BMI page.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round61Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)

    private fun launch(heightCm: Double? = null) {
        DockProbe.hidden = false
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            for (key in listOf("dock.hide", "dock.left")) repo.dao.remove(key)
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            if (heightCm != null) repo.dao.setProfileHeight(id, heightCm)
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 4) {
                val date = LocalDate.now().minusDays(2L + (3 - w) * 4L).atTime(18, 0).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                for ((e, exercise) in listOf("Bench Press (Barbell)", "Squat (Barbell)", "Lat Pulldown (Cable)").withIndex()) {
                    for (s in 1..3) rows += WorkoutRow((w + 1).toString(), date, "Push", "3600", exercise, s.toString(), decimalText(50.0 + w * 2.5 + e * 10), (8 + s % 2).toString(), "", "", "", "", "")
                }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded }
        compose.waitUntil(10_000) { model.workouts.value.isNotEmpty() }
    }

    private fun swipeUpOnPage() {
        compose.onAllNodes(isRoot()).onFirst().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f, durationMillis = 300) }
        compose.waitForIdle()
    }
    private fun swipeDownOnPage() {
        compose.onAllNodes(isRoot()).onFirst().performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.8f, durationMillis = 300) }
        compose.waitForIdle()
    }
    private fun hidden() = compose.runOnIdle { DockProbe.hidden }

    @Test fun theDockHidesOnAScrollDownAndComesBackOnAScrollUp() {
        launch()
        go { model.tab = Tab.Exercises }
        compose.waitForIdle()
        // Unused built-in exercises are hidden, so the page is short; the hint under the list lists them all, which gives the page something to scroll.
        compose.onNode(androidx.compose.ui.test.hasText("list them all", substring = true)).performClick()
        compose.waitForIdle()
        // The list fills in a moment later: swipe only once there is something to scroll.
        val end = System.currentTimeMillis() + 10_000
        while (compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().none { (it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.maxValue?.invoke() ?: 0f) > 0f }) {
            check(System.currentTimeMillis() < end) { "the Exercises page never had anything to scroll" }; compose.waitForIdle(); Thread.sleep(40)
        }
        assertFalse("shown at rest", hidden())
        swipeUpOnPage()
        assertTrue("hidden after scrolling down the page", hidden())
        swipeDownOnPage()
        assertFalse("back after scrolling up", hidden())
        swipeUpOnPage()
        assertTrue(hidden())
        // Another tab is another page: the dock is there again.
        go { model.tab = Tab.Home }
        compose.waitForIdle()
        assertFalse("back when the page changes", hidden())
    }

    @Test fun theDockStaysDuringARunningWorkoutAndWhenTheSettingIsOff() {
        launch()
        go { model.tab = Tab.Exercises }
        go { model.putDraft(Draft("Workout", System.currentTimeMillis(), listOf(DraftBlock("A", listOf(DraftSet(clean.core.SetType.NORMAL, "60", "8")))))) }
        compose.waitForIdle()
        swipeUpOnPage()
        assertFalse("never hidden while a workout runs", hidden())
        go { model.putDraft(null) }
        go { model.setOption("dock.hide", "off") }
        compose.waitUntil(10_000) { model.options.value["dock.hide"] == "off" }
        compose.waitForIdle()
        swipeUpOnPage()
        assertFalse("never hidden with the setting off", hidden())
    }

    private fun weighIns(heightCm: Double?): Double {
        val format = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        // Sporadic readings, several minutes apart on some days: the last 30 of them.
        val readings = RealisticHistories.sporadicWeighIns(java.time.LocalDateTime.now().withSecond(0).withNano(0)).takeLast(30)
        runBlocking { for ((at, kg) in readings) assertTrue("weigh-in", model.addMeasurement("weight.csv", kg, at.format(format))) }
        // The model writes in the background: let the real clock run between looks (compose.waitUntil does not).
        val end = System.currentTimeMillis() + 10_000
        while (model.measurements.value.count { it.file == "weight.csv" } < 2) { check(System.currentTimeMillis() < end) { "the weigh-ins were not stored" }; compose.waitForIdle(); Thread.sleep(40) }
        return model.measurements.value.first { it.file == "weight.csv" }.value.toDouble()
    }

    private fun openWeightPage() {
        go { model.open(Screen.MeasurementDetail("weight.csv")) }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("weight:bmi"))
        compose.waitForIdle()
    }

    private fun bmiText(): String =
        compose.onNode(hasTestTag("weight:bmi")).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)!!.joinToString("") { it.text }

    @Test fun theWeightPageShowsTheBmiOfTheLatestWeighInAndItOpensTheBmiPage() {
        launch(heightCm = 180.0)
        val kg = weighIns(180.0)
        openWeightPage()
        val expected = shortNumber(roundHalfUp(bmi(kg, 180.0) * 10) / 10.0)
        val text = bmiText()
        assertTrue("BMI line was: $text", text.startsWith("BMI $expected · "))
        assertTrue(text, listOf("Underweight", "Healthy weight", "Overweight", "Obese").any { text.endsWith(it) })
        compose.onNode(hasTestTag("weight:bmi")).performClick()
        compose.waitForIdle()
        assertEquals(Screen.Bmi, model.stack.last())
    }

    @Test fun withoutAHeightTheWeightPageAsksForOneAndStillOpensTheBmiPage() {
        launch(heightCm = null)
        weighIns(null)
        openWeightPage()
        assertEquals(BMI_NEEDS_HEIGHT, bmiText())
        compose.onNode(hasTestTag("weight:bmi")).performClick()
        compose.waitForIdle()
        assertEquals(Screen.Bmi, model.stack.last())
        assertNotNull(model.stack.lastOrNull())
    }
}
