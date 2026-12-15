package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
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
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.TemplateBlock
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
import java.io.File

/**
 * Program revamp, stage 5 (2026-12-15): the breadcrumb. The trail's rules on their own (hidden below three pages, the tab first, the middle cut to "…"), then in the app:
 * hidden at two pages, shown at three, a tap jumps back and pops what is above, opening a page that is already in the stack goes back to it. Pictures go to
 * artifacts/stage5/ (not committed). All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Stage5Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null
    private var ppl = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    // --- The rules, without the app ---

    private fun parts(vararg labels: String) = labels.mapIndexed { i, l -> TrailPart(l, i - 1) }

    @Test fun theTrailIsEmptyBelowThreePagesAndStartsWithTheTab() {
        val title = { s: Screen -> s.toString() }
        assertTrue(trailOf(Tab.Home, listOf(Screen.Settings), title = title).isEmpty())
        assertTrue(trailOf(Tab.Home, listOf(Screen.Settings, Screen.Trends), title = title).isEmpty())
        val three = trailOf(Tab.Progress, listOf(Screen.Settings, Screen.Trends, Screen.History)) { (it as? Screen.Trends)?.let { "Trends" } ?: if (it == Screen.History) "History" else "Settings" }
        assertEquals(listOf("Progress", "Settings", "Trends", "History"), three.map { it.label })
        assertEquals(listOf(-1, 0, 1, 2), three.map { it.index })
    }

    @Test fun aLongTrailKeepsTheTabAndTheCurrentPageAndCutsTheMiddle() {
        val all = parts("Home", "Push A", "Bench Press (Barbell)", "Overhead Press", "Weekly volume", "History")
        assertEquals("fits whole", all, fitTrail(all, 200))
        val cut = fitTrail(all, 40)
        assertEquals("Home", cut.first()!!.label)
        assertNull("the cut", cut[1])
        assertEquals("History", cut.last()!!.label)
        assertTrue("shorter than the whole", cut.size < all.size)
        // As little as fits: the tab, the cut and the page.
        assertEquals(listOf("Home", null, "History"), fitTrail(all, 5).map { it?.label })
    }

    // --- In the app ---

    private fun at(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    private fun launch(light: Boolean = false) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>()))
            val profile = repo.createProfile("Invented Lifter")
            val dao = repo.dao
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
            dao.put(Kv("programs.current:$profile", ppl.toString()))
            val blocks = Template(0, "Push A", listOf(TemplateBlock("Bench Press", listOf(SetType.NORMAL, SetType.NORMAL)))).blocksJson().toString()
            dao.insert(TemplateEntity(profileId = profile, name = "Push A", blocks = blocks, programId = ppl, position = 0))
            val rows = (0 until 4).map { i -> WorkoutRow((i + 1).toString(), at(3L + i * 3), "Push A", "3600", "Bench Press", "1", (60 + i).toString(), "5", "", "", "", "", "") }
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 4 && model.programs.value.size == 1 }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_500); compose.waitForIdle() }
    private fun tagged(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size
    private fun save(name: String) {
        val view = window!!
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        val dir = File("../artifacts/stage5").also { it.mkdirs() }
        val image = java.awt.image.BufferedImage(b.width, b.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(b.width * b.height)
        b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
        image.setRGB(0, 0, b.width, b.height, pixels, 0, b.width)
        javax.imageio.ImageIO.write(image, "png", File(dir, "$name.png"))
    }

    private fun chain() {
        go { model.open(Screen.ProgramPage(ppl)); model.open(Screen.ExerciseDetail("Bench Press")) }; settle()
    }

    @Test fun hiddenAtTwoPagesShownAtThree() {
        launch()
        chain()
        assertEquals(2, model.stack.size)
        assertEquals("no trail at two pages", 0, tagged("breadcrumb"))
        go { model.open(Screen.History) }; settle()
        assertEquals(1, tagged("breadcrumb"))
        assertEquals(listOf("Home", "PPL", "Bench Press", "History"), model.trailFor(model.stack.last())!!.parts.map { it.label })
        go { model.back() }; settle()
        assertEquals("gone again at two", 0, tagged("breadcrumb"))
    }

    @Test fun tappingAPartJumpsBackAndPopsEverythingAbove() {
        launch()
        chain(); go { model.open(Screen.History) }; settle()
        compose.onNode(hasTestTag("crumb:0"), useUnmergedTree = true).performClick(); settle()
        assertEquals(listOf<Screen>(Screen.ProgramPage(ppl)), model.stack.toList())
        // Back from there still goes one step: to the tab.
        go { model.back() }; settle()
        assertTrue(model.stack.isEmpty())
        // The tab itself pops all.
        chain(); go { model.open(Screen.History) }; settle()
        compose.onNode(hasTestTag("crumb:-1"), useUnmergedTree = true).performClick(); settle()
        assertTrue(model.stack.isEmpty())
    }

    @Test fun backStillGoesOneStepAtATime() {
        launch()
        chain(); go { model.open(Screen.History) }; settle()
        go { model.back() }; settle()
        assertEquals(listOf(Screen.ProgramPage(ppl), Screen.ExerciseDetail("Bench Press")), model.stack.toList())
    }

    @Test fun openingAPageAlreadyInTheStackCollapsesTheLoop() {
        launch()
        chain(); go { model.open(Screen.History) }; settle()
        go { model.open(Screen.ExerciseDetail("Bench Press")) }; settle()
        assertEquals("back to the earlier visit", listOf(Screen.ProgramPage(ppl), Screen.ExerciseDetail("Bench Press")), model.stack.toList())
        // Other arguments are another page: it stacks.
        go { model.open(Screen.ExerciseDetail("Squat")) }; settle()
        assertEquals(3, model.stack.size)
        // The workout and editors are never collapsed (their state is the page).
        assertTrue(!Screen.Active.loopsBack() && !Screen.TemplateEdit(1).loopsBack() && !Screen.Correct.loopsBack())
    }

    @Test fun aLongStackKeepsTheTrailOnOneLineWithADots() {
        launch()
        go {
            model.open(Screen.ProgramPage(ppl)); model.open(Screen.ExerciseDetail("Bench Press")); model.open(Screen.History)
            model.open(Screen.Trends); model.open(Screen.PersonalBests); model.open(Screen.Trophies)
        }; settle()
        val parts = model.trailFor(model.stack.last())!!.parts
        assertEquals(7, parts.size)
        assertEquals("the trail is cut to what fits a line", 1, tagged("crumb:here"))
        assertTrue("the middle is cut", compose.onAllNodes(androidx.compose.ui.test.hasText("…"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertEquals("the tab stays tappable", 1, tagged("crumb:-1"))
        save("trail-long-dark")
    }

    private fun pictures(light: Boolean) {
        launch(light)
        chain(); go { model.open(Screen.History) }; settle()
        save("trail-${if (light) "light" else "dark"}")
    }
    @Test fun trailInDark() = pictures(false)
    @Test fun trailInLight() = pictures(true)
}
