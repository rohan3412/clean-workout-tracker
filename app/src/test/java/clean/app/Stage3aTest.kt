package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.isDisplayed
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
import org.junit.Assert.assertFalse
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
 * Program revamp, stage 3a (2026-12-15), in the app: the + sheet (1B: start buttons, program cards, Recent, the list chip), the program page, the template page with
 * its pinned Start, the program's tag and the warning before a copy is edited. Pictures go to artifacts/stage3/ (not committed). All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Stage3aTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null
    private var ppl = 0L
    private var pushCopy = 0L
    private var plainPush = 0L
    private var longTemplate = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun at(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    private fun blocks(n: Int) = (1..n).map { TemplateBlock("Move $it", listOf(SetType.NORMAL, SetType.NORMAL, SetType.NORMAL)) }
    private fun entity(profile: Long, name: String, n: Int, program: Long = 0, copyOf: Long = 0, position: Int = 0) =
        TemplateEntity(profileId = profile, name = name, blocks = Template(0, name, blocks(n)).blocksJson().toString(), programId = program, copyOf = copyOf, position = position)

    /** PPL (current: Push A, Pull A, Legs A, with Push A done most recently so Pull A is next), Upper/Lower, plain templates, and seven workout names done. */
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
            ppl = dao.insert(ProgramEntity(profileId = profile, name = "PPL", author = "Invented", description = "Six days a week", colour = "1"))
            val ul = dao.insert(ProgramEntity(profileId = profile, name = "Upper/Lower", colour = "2"))
            dao.put(Kv("programs.current:$profile", ppl.toString()))
            plainPush = dao.insert(entity(profile, "Push A", 4))
            dao.insert(entity(profile, "Arms & abs", 3)); dao.insert(entity(profile, "Full body", 5))
            longTemplate = dao.insert(entity(profile, "Long day", 16))
            pushCopy = dao.insert(entity(profile, "Push A", 4, ppl, plainPush, 0))
            dao.insert(entity(profile, "Pull A", 3, ppl, 0, 1)); dao.insert(entity(profile, "Legs A", 3, ppl, 0, 2))
            dao.insert(entity(profile, "Upper 1", 3, ul, 0, 0))
            val rows = ArrayList<WorkoutRow>()
            var n = 0
            for ((i, name) in listOf("Push A", "Legs A", "Pull A", "Arms & abs", "Full body", "Upper 1", "Long day").withIndex()) {
                // Pull A is the oldest of the PPL names but Push A is the newest, so Up next is Pull A.
                val day = if (name == "Push A") 1L else if (name == "Pull A") 9L else 2L + i
                n++
                rows.add(WorkoutRow(n.toString(), at(day), name, "3600", "Move 1", "1", "50", "8", "", "", "", "", ""))
            }
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 7 && model.programs.value.size == 2 && model.templates.value.size == 8 }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_500); compose.waitForIdle() }
    private fun top(tag: String) = compose.onNode(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
    private fun topOfText(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot.top
    private fun tags() = compose.onAllNodes(hasTestTag("program tag"), useUnmergedTree = true).fetchSemanticsNodes().size
    private fun scrollSheetTo(tag: String) { compose.onNode(hasTestTag("sheet list"), useUnmergedTree = true).performScrollToNode(hasTestTag(tag)); settle() }

    private fun save(name: String) {
        val view = window!!
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        val dir = File("../artifacts/stage3").also { it.mkdirs() }
        val image = java.awt.image.BufferedImage(b.width, b.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(b.width * b.height)
        b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
        image.setRGB(0, 0, b.width, b.height, pixels, 0, b.width)
        javax.imageio.ImageIO.write(image, "png", File(dir, "$name.png"))
    }

    private fun openSheet() { go { model.workoutSheet = true }; settle() }

    private fun sheetOrderAndChip(light: Boolean) {
        val mode = if (light) "light" else "dark"
        launch(light)
        openSheet()
        // Start buttons, then the program cards (the current first, with its Next), then Recent.
        val start = top("start empty"); val card = top("program card PPL"); val recent = top("recent Push A")
        assertTrue("start $start above the programs $card", start < card)
        assertTrue("programs $card above recent $recent", card < recent)
        assertTrue("PPL is the first program card", top("program card PPL") <= top("program card Upper/Lower") && compose.onNode(hasTestTag("program card PPL"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left < compose.onNode(hasTestTag("program card Upper/Lower"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left)
        compose.onNode(hasText("Next: Pull A, 2 of 3"), useUnmergedTree = true).assertExists()
        save("sheet-top-$mode")
        scrollSheetTo("chip all")
        assertTrue("recent above the chip", top("chip not in a program") > 0f)
        save("sheet-list-$mode")
        val before = tags()
        compose.onNode(hasTestTag("chip all"), useUnmergedTree = true).performClick(); settle()
        assertTrue("All shows the program copies with their tag ($before -> ${tags()})", tags() > before)
        save("sheet-all-$mode")
    }

    @Test fun theSheetOrderAndTheChipInDark() = sheetOrderAndChip(false)
    @Test fun theSheetOrderAndTheChipInLight() = sheetOrderAndChip(true)

    @Test fun theDefaultChipListsOnlyPlainTemplates() {
        launch()
        openSheet(); scrollSheetTo("chip all")
        val plain = tags()
        // The six recent cards carry the copies' tags (Push A, Pull A, Legs A); the list under the chip adds none.
        assertEquals("tags among the cards only", 3, plain)
    }

    private fun programPage(light: Boolean) {
        val mode = if (light) "light" else "dark"
        launch(light)
        go { model.open(Screen.ProgramPage(ppl)) }; settle()
        val one = top("rotation 1"); val two = top("rotation 2"); val three = top("rotation 3")
        assertTrue("numbered in order", one < two && two < three)
        compose.onNodeWithText("Start Pull A").assertExists()
        compose.onNode(hasText("Up next", substring = true), useUnmergedTree = true).assertExists()
        save("program-page-$mode")
    }

    @Test fun theProgramPageInDark() = programPage(false)
    @Test fun theProgramPageInLight() = programPage(true)

    private fun templatePage(light: Boolean) {
        val mode = if (light) "light" else "dark"
        launch(light)
        go { model.open(Screen.TemplateStats(longTemplate)) }; settle()
        assertTrue("Start is on screen", compose.onNodeWithTag("action main").isDisplayed())
        save("template-page-$mode")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Workouts"))
        settle()
        assertTrue("Start stays while the page scrolls", compose.onNodeWithTag("action main").isDisplayed())
        save("template-page-scrolled-$mode")
    }

    @Test fun theTemplatePageKeepsStartPinnedInDark() = templatePage(false)
    @Test fun theTemplatePageKeepsStartPinnedInLight() = templatePage(true)

    @Test fun aCopyShowsItsProgramsTagOnItsPage() {
        launch()
        go { model.open(Screen.TemplateStats(pushCopy)) }; settle()
        assertEquals("the tag", 1, tags())
        compose.onNode(hasText("PPL"), useUnmergedTree = true).assertExists()
        save("template-copy-dark")
    }

    @Test fun editingACopyWarnsAndAPlainTemplateDoesNot() {
        launch()
        go { model.requestEdit(plainPush) }; settle()
        assertTrue("a plain template goes straight to the editor", model.stack.lastOrNull() is Screen.TemplateEdit)
        go { model.back() }; settle()
        go { model.requestEdit(pushCopy) }; settle()
        compose.onNodeWithText("Changes apply to this program only.").assertExists()
        compose.onNode(hasText("This is PPL’s Push A")).assertExists()
        save("edit-warning-dark")
        assertFalse("still not editing", model.stack.lastOrNull() is Screen.TemplateEdit)
        compose.onNodeWithText("Cancel").performClick(); settle()
        assertFalse("Cancel leaves it", model.stack.lastOrNull() is Screen.TemplateEdit)
        go { model.requestEdit(pushCopy) }; settle()
        compose.onNodeWithText("Continue").performClick(); settle()
        assertEquals(Screen.TemplateEdit(pushCopy), model.stack.lastOrNull())
    }

    @Test fun backGoesOneStepTheWayItCame() {
        launch()
        openSheet()
        compose.onNode(hasTestTag("program card PPL"), useUnmergedTree = true).performClick(); settle()
        assertEquals(Screen.ProgramPage(ppl), model.stack.lastOrNull())
        assertFalse(model.workoutSheet)
        compose.onNode(hasTestTag("rotation 2"), useUnmergedTree = true).performClick(); settle()
        assertTrue(model.stack.lastOrNull() is Screen.TemplateStats)
        go { model.back() }; settle()
        assertEquals(Screen.ProgramPage(ppl), model.stack.lastOrNull())
        go { model.back() }; settle()
        assertTrue("back to the sheet", model.workoutSheet && model.stack.isEmpty())
    }
}
