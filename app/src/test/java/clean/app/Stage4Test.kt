package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.ProgramEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.ERA_BEGINNING
import clean.core.EraEntry
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.TemplateBlock
import clean.core.WorkoutRow
import clean.core.encodeEras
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
import java.io.File

/**
 * Program revamp, stage 4 (2026-12-15), in the app: the two score rings and their reasons on the program page, the 4-week check-in card on Home (once, dismissible,
 * remembered), the program stripe on History cards, and the Trophies page without the old weekly plan. Pictures go to artifacts/stage4/ (not committed). All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Stage4Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null
    private var profile = 0L
    private var ppl = 0L
    private var fresh = 0L
    private lateinit var dao: clean.app.data.CleanDao

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun at(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)
    private fun entity(name: String, exercises: List<String>, program: Long, position: Int) =
        TemplateEntity(profileId = profile, name = name, blocks = Template(0, name, exercises.map { TemplateBlock(it, listOf(SetType.NORMAL, SetType.NORMAL, SetType.NORMAL)) }).blocksJson().toString(), programId = program, position = position)

    /** PPL is current and has been trained for 33 days, three a week in order; "Fresh" has templates and no workout; "Arms & abs" is a plain template done before the era. */
    private fun launch(light: Boolean = false, dismissed: Boolean = false) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>()))
            profile = repo.createProfile("Invented Lifter")
            dao = repo.dao
            dao.put(Kv("active", profile.toString()))
            dao.put(Kv("welcome:$profile", "done"))
            dao.put(Kv("glass.reduce", "on"))
            dao.put(Kv("whatsnew.seen", "1.1.0"))
            dao.put(Kv("ui.motion", "off"))
            dao.put(Kv(TOUR_SEEN, "yes"))
            dao.put(Kv(clean.core.LOOK_THEME_KEY, if (light) "light" else "dark"))
            dao.put(Kv(clean.core.LOOK_DONE_KEY, "1"))
            dao.put(Kv(clean.core.LOOK_ACCENT_KEY, "Cobalt"))
            dao.put(Kv(clean.core.LOOK_V2_KEY, "1"))
            ppl = dao.insert(ProgramEntity(profileId = profile, name = "PPL", colour = "1"))
            fresh = dao.insert(ProgramEntity(profileId = profile, name = "Fresh", colour = "2"))
            dao.put(Kv("programs.current:$profile", ppl.toString()))
            dao.put(Kv("program.eras:$profile", encodeEras(listOf(EraEntry(ERA_BEGINNING, "PPL", listOf("Push A", "Pull A", "Legs A"), ppl)))))
            if (dismissed) dao.put(Kv("checkin:$profile:$ppl", "1"))
            dao.insert(entity("Arms & abs", listOf("Bicep Curl"), 0, 0))
            dao.insert(entity("Push A", listOf("Bench Press", "Overhead Press", "Triceps Pushdown"), ppl, 0))
            dao.insert(entity("Pull A", listOf("Barbell Row", "Lat Pulldown", "Bicep Curl"), ppl, 1))
            dao.insert(entity("Legs A", listOf("Squat", "Romanian Deadlift", "Calf Raise"), ppl, 2))
            dao.insert(entity("Upper 1", listOf("Bench Press", "Barbell Row"), fresh, 0))
            dao.insert(entity("Lower 1", listOf("Squat", "Romanian Deadlift"), fresh, 1))
            val names = listOf("Push A" to "Bench Press", "Pull A" to "Barbell Row", "Legs A" to "Squat")
            val days = listOf(33L, 31, 29, 26, 24, 22, 19, 17, 15, 12, 10, 8, 5, 3, 1)
            val rows = ArrayList<WorkoutRow>()
            for ((i, d) in days.withIndex()) {
                val (name, exercise) = names[i % 3]
                rows.add(WorkoutRow((i + 1).toString(), at(d), name, "3600", exercise, "1", (50 + i).toString(), "5", "", "", "", "", ""))
            }
            rows.add(WorkoutRow("99", at(40), "Arms & abs", "1800", "Bicep Curl", "1", "15", "10", "", "", "", "", ""))
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 16 && model.programs.value.size == 2 && model.templates.value.size == 6 }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_500); compose.waitForIdle() }
    private fun until(what: String, ms: Long = 30_000, test: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!test()) { if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what"); compose.waitForIdle(); Thread.sleep(40) }
        settle()
    }
    private fun shown(text: String) = compose.onAllNodes(hasText(text, ignoreCase = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun tagged(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size
    private fun mode(light: Boolean) = if (light) "light" else "dark"
    private fun save(name: String) {
        val view = window!!
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        val dir = File("../artifacts/stage4").also { it.mkdirs() }
        val image = java.awt.image.BufferedImage(b.width, b.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(b.width * b.height)
        b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
        image.setRGB(0, 0, b.width, b.height, pixels, 0, b.width)
        javax.imageio.ImageIO.write(image, "png", File(dir, "$name.png"))
    }
    private fun scrollTo(text: String) { compose.onNode(hasScrollAction()).performScrollToNode(hasText(text)); settle() }

    // --- Rings and reasons ---

    private fun programPage(light: Boolean) {
        launch(light)
        go { model.open(Screen.ProgramPage(ppl)) }; settle()
        // Both rings carry their number out of 100; before a tap neither shows reasons.
        val rings = compose.onAllNodes(hasTestTag("ring Consistency"), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(1, rings.size)
        assertTrue(shown("Tap a ring for the reasons."))
        compose.onNode(hasTestTag("ring Consistency"), useUnmergedTree = true).performClick(); settle()
        assertEquals(1, tagged("reasons Consistency"))
        assertTrue(shown("Followed the order 13 of 14 times") || shown("Followed the order 14 of 14 times"))
        assertTrue("a reason names the sessions", compose.onAllNodes(hasText("sessions", substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        save("program-consistency-${mode(light)}")
        compose.onNode(hasTestTag("ring Balance"), useUnmergedTree = true).performClick(); settle()
        assertEquals("one set of reasons at a time", 0, tagged("reasons Consistency"))
        assertEquals(1, tagged("reasons Balance"))
        assertTrue(shown("Push and pull are about even") || compose.onAllNodes(hasText("below", substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        save("program-balance-${mode(light)}")
        // A second tap on the same ring hides its reasons again.
        compose.onNode(hasTestTag("ring Balance"), useUnmergedTree = true).performClick(); settle()
        assertEquals(0, tagged("reasons Balance"))
        // The stats sections follow.
        scrollTo("Since it began"); assertTrue(shown("Workouts done"))
        assertTrue(shown("15"))
        scrollTo("Progress")
        assertTrue("a lift with its trend", shown("Bench Press"))
        save("program-stats-${mode(light)}")
        scrollTo("Sets per muscle per week")
        save("program-muscles-${mode(light)}")
        scrollTo("Check-in")
        assertEquals(1, tagged("program check-in"))
        save("program-checkin-${mode(light)}")
    }
    @Test fun programPageRingsInDark() = programPage(false)
    @Test fun programPageRingsInLight() = programPage(true)

    @Test fun aProgramNotTrainedYetHasNoConsistencyButABalanceFromItsTemplates() {
        launch()
        val report = programReport(model, model.programs.value.first { it.id == fresh }, model.templates.value, model.workouts.value, model.allEras.value, model.programs.value, model.oneRm.value, model.bodyweights.value, model.today)
        assertNull(report.consistency.score)
        assertEquals(listOf("Not trained yet"), report.consistency.reasons)
        assertTrue("balance reads the templates", report.balance.score != null && report.weekly.isNotEmpty())
        go { model.open(Screen.ProgramPage(fresh)) }; settle()
        assertEquals(1, tagged("ring Balance"))
        assertTrue(shown("–"))
        scrollTo("Sets per muscle per week")
        assertTrue(shown("From the templates, one go round the rotation a week."))
    }

    @Test fun theTemplatePageShowsItsOwnTimeAndProgress() {
        launch()
        go { model.open(Screen.TemplateStats(model.templates.value.first { it.programId == ppl && it.name == "Push A" }.id)) }; settle()
        scrollTo("Since PPL began")
        assertEquals(1, tagged("template progress"))
        assertTrue(shown("Bench Press"))
        save("template-progress-dark")
    }

    // --- The check-in card ---

    private fun checkIn(light: Boolean) {
        launch(light)
        go { model.stack.clear(); model.tab = Tab.Home }; settle()
        val due = model.checkInDue.value
        assertEquals("PPL", due?.program?.name); assertEquals(1, due?.number)
        assertEquals(1, tagged("check-in card"))
        for (t in listOf("4-week check-in", "Strength gained", "Best lift", "Keep going", "Open program")) assertTrue("shows $t", shown(t))
        save("home-checkin-${mode(light)}")
        compose.onNodeWithText("Keep going").performClick(); settle()
        until("dismissed") { model.checkInDue.value == null }
        assertEquals(0, tagged("check-in card"))
        // Remembered: the dismissal is stored, so a later start shows nothing until the next one is due.
        assertEquals("1", runBlocking { dao.get("checkin:$profile:$ppl") })
    }
    @Test fun checkInCardShowsOnceAndIsDismissedInDark() = checkIn(false)
    @Test fun checkInCardShowsOnceAndIsDismissedInLight() = checkIn(true)

    @Test fun aDismissedCheckInIsNotShownAgain() {
        launch(dismissed = true)
        go { model.stack.clear(); model.tab = Tab.Home }; settle()
        assertNull(model.checkInDue.value)
        assertEquals(0, tagged("check-in card"))
    }

    @Test fun openProgramFromTheCardGoesToItsPageAndCountsAsSeen() {
        launch()
        go { model.stack.clear(); model.tab = Tab.Home }; settle()
        compose.onNodeWithText("Open program").performClick(); settle()
        assertEquals(Screen.ProgramPage(ppl), model.stack.lastOrNull())
        until("seen") { model.checkInDue.value == null }
    }

    // --- The History stripe ---

    private fun stripe(light: Boolean) {
        launch(light)
        // The 15 workouts of PPL's era are its; the one before it, from a plain template, is nobody's.
        until("the era is read") { model.workoutPrograms.value.size == 15 }
        assertTrue(model.workoutPrograms.value.values.all { it == ppl })
        go { model.openHistory() }; settle()
        assertTrue("PPL workouts carry a stripe", tagged("program stripe") >= 3)
        save("history-stripe-${mode(light)}")
        // The plain template's workout, further down, has none: the stripes are fewer than the cards.
        scrollTo("Arms & abs")
        assertTrue(shown("Arms & abs"))
        save("history-plain-${mode(light)}")
    }
    @Test fun historyStripeInDark() = stripe(false)
    @Test fun historyStripeInLight() = stripe(true)

    // --- Trophies ---

    @Test fun trophiesNoLongerHasTheWeeklyPlan() {
        launch()
        go { model.open(Screen.Trophies) }; settle()
        for (t in listOf("Streak", "Program", "PPL")) assertTrue("shows $t", shown(t))
        assertTrue(!shown("This week on program"))
        save("trophies-dark")
    }
}
