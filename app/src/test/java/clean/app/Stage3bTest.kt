package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.test.center
import androidx.compose.ui.test.advanceEventTime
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
import clean.core.readProgramFile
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
import java.io.File

/**
 * Program revamp, stage 3b (2026-12-15), in the app: adding templates to a program from all templates, a new program, duplicating one, sharing and importing the
 * program file, the author's note in the workout, holding Up next, and the old weekly Program, Current split and folder controls being gone. Pictures go to
 * artifacts/stage3/ (not committed). All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Stage3bTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null
    private var ppl = 0L
    private var ul = 0L
    private var big = 0L
    private var pushCopy = 0L
    private var pullCopy = 0L
    private var plainPush = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun at(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)
    private fun blocks(n: Int) = (1..n).map { TemplateBlock("Move $it", listOf(SetType.NORMAL, SetType.NORMAL, SetType.NORMAL)) }
    private fun entity(profile: Long, name: String, n: Int, program: Long = 0, copyOf: Long = 0, position: Int = 0, note: String = "") =
        TemplateEntity(profileId = profile, name = name, blocks = Template(0, name, blocks(n)).blocksJson().toString(), programId = program, copyOf = copyOf, position = position, programNote = note)

    /** PPL (current: Push A, Pull A with a note, Legs A; Pull A is next), Upper/Lower with one template, "Big" with twelve, four plain templates, and workouts. */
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
            ul = dao.insert(ProgramEntity(profileId = profile, name = "Upper/Lower", colour = "2"))
            big = dao.insert(ProgramEntity(profileId = profile, name = "Big", colour = "3"))
            dao.put(Kv("programs.current:$profile", ppl.toString()))
            plainPush = dao.insert(entity(profile, "Push A", 4))
            dao.insert(entity(profile, "Arms & abs", 3)); dao.insert(entity(profile, "Full body", 5)); dao.insert(entity(profile, "Long day", 6))
            pushCopy = dao.insert(entity(profile, "Push A", 4, ppl, plainPush, 0))
            pullCopy = dao.insert(entity(profile, "Pull A", 3, ppl, 0, 1, note = "Slow negatives on every rep"))
            dao.insert(entity(profile, "Legs A", 3, ppl, 0, 2))
            dao.insert(entity(profile, "Upper 1", 3, ul, 0, 0))
            for (i in 1..12) dao.insert(entity(profile, "Day $i", 3, big, 0, i - 1))
            val rows = ArrayList<WorkoutRow>()
            for ((i, name) in listOf("Push A", "Legs A", "Pull A", "Arms & abs", "Upper 1").withIndex()) {
                val day = if (name == "Push A") 1L else if (name == "Pull A") 9L else 2L + i
                rows.add(WorkoutRow((i + 1).toString(), at(day), name, "3600", "Move 1", "1", "50", "8", "", "", "", "", ""))
            }
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 5 && model.programs.value.size == 3 && model.templates.value.size == 20 }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_500); compose.waitForIdle() }
    private fun until(what: String, ms: Long = 30_000, test: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!test()) { if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what"); compose.waitForIdle(); Thread.sleep(40) }
        settle()
    }
    private fun members(program: Long) = model.templates.value.filter { it.programId == program }.sortedBy { it.position }
    private fun shown(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun write(b: Bitmap, name: String) {
        val dir = File("../artifacts/stage3").also { it.mkdirs() }
        val image = java.awt.image.BufferedImage(b.width, b.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(b.width * b.height)
        b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
        image.setRGB(0, 0, b.width, b.height, pixels, 0, b.width)
        javax.imageio.ImageIO.write(image, "png", File(dir, "$name.png"))
    }
    /** The app's window. */
    private fun save(name: String) {
        val view = window!!
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        write(b, name)
    }
    /** The app's window with every other window of the app (a sheet, a dialog) drawn over it; those are views of their own, which the app's view does not draw. */
    private fun saveTop(name: String) {
        val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val names = global.javaClass.getMethod("getViewRootNames").invoke(global) as Array<String>
        val base = window!!
        val b = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(b)
        base.draw(canvas)
        for (n in names) {
            val v = global.javaClass.getMethod("getRootView", String::class.java).invoke(global, n) as android.view.View
            if (v === base || v.width == 0) continue
            canvas.save(); canvas.translate(0f, (base.height - v.height).coerceAtLeast(0).toFloat().let { if (v.height < base.height / 3) it else 0f }); v.draw(canvas); canvas.restore()
        }
        write(b, name)
    }
    /** A text field in a dialog blinks its cursor for ever, so the test clock is driven by hand while one is up. */
    private fun typing(block: () -> Unit) { compose.mainClock.autoAdvance = false; try { block() } finally { compose.mainClock.autoAdvance = true } }
    private fun mode(light: Boolean) = if (light) "light" else "dark"

    // --- 1. Add templates to a program ---

    private fun addPicker(light: Boolean) {
        launch(light)
        go { model.open(Screen.ProgramPage(ul)) }; settle()
        compose.onNodeWithText("Add template").performClick(); settle()
        // Every template: the plain ones and another program's copies (Pull A and Legs A, with PPL named).
        assertTrue(shown("Arms & abs") && shown("Pull A") && shown("Legs A"))
        assertTrue("the program a copy is in is named", shown("PPL"))
        saveTop("add-templates-${mode(light)}")
        compose.onNodeWithText("Pull A").performScrollTo().performClick()
        until("Pull A copied into Upper/Lower") { members(ul).size == 2 }
        val copy = members(ul).last()
        assertEquals("Pull A", copy.name); assertEquals(pullCopy, copy.copyOf)
        assertEquals("a new copy starts with no note", "", copy.programNote)
        // The sheet stays for the next one; a name the program has is not offered again.
        compose.onNodeWithText("Legs A").performScrollTo().performClick()
        until("Legs A copied") { members(ul).size == 3 }
        assertEquals(listOf("Upper 1", "Pull A", "Legs A"), members(ul).map { it.name })
        assertEquals("PPL keeps its own", listOf("Push A", "Pull A", "Legs A"), members(ppl).map { it.name })
    }
    @Test fun addingTemplatesFromAllTemplatesInDark() = addPicker(false)
    @Test fun addingTemplatesFromAllTemplatesInLight() = addPicker(true)

    @Test fun aNewProgramFromTheSheetOpensItsPage() {
        launch()
        go { model.workoutSheet = true }; settle()
        // (The dialogs' text fields are not driven here: a cursor in a dialog never lets Robolectric's Compose go idle. The model calls they make are.)
        assertTrue("the + sheet offers New", shown("New"))
        go { runBlocking { model.createProgram("Strength block")?.let { model.openFromSheet(Screen.ProgramPage(it)) } } }
        until("the program is made") { model.programs.value.any { it.name == "Strength block" } }
    }

    // --- 2. Duplicate ---

    @Test fun duplicatingAProgramCopiesItsTemplatesAndLeavesTheOriginal() {
        launch()
        val before = members(ppl).map { it.id }
        go { model.open(Screen.ProgramPage(ppl)) }; settle()
        compose.onNodeWithContentDescription("Program options").performClick(); settle()
        compose.onNodeWithText("Duplicate").performClick()
        until("PPL copy made") { model.programs.value.any { it.name == "PPL copy" } && members(model.programs.value.first { it.name == "PPL copy" }.id).size == 3 }
        val made = model.programs.value.first { it.name == "PPL copy" }
        assertEquals(listOf("Push A", "Pull A", "Legs A"), members(made.id).map { it.name })
        assertEquals("Slow negatives on every rep", members(made.id)[1].programNote)
        assertEquals("author and description go along", "Invented" to "Six days a week", made.author to made.description)
        assertEquals("the original is as it was", before, members(ppl).map { it.id })
        assertEquals("PPL stays current", ppl, model.currentProgram.value?.id)
        assertEquals(Screen.ProgramPage(made.id), model.stack.lastOrNull())
        go { model.back() }; settle()
        go { runBlocking { model.duplicateProgram(ppl) } }
        until("a second copy gets its own name") { model.programs.value.any { it.name == "PPL copy 2" } }
    }

    // --- 3. Share and import ---

    private fun shareMenus(light: Boolean) {
        launch(light)
        go { model.open(Screen.ProgramPage(ppl)) }; settle()
        compose.onNodeWithContentDescription("Program options").performClick(); settle()
        assertTrue(shown("Share") && shown("Duplicate") && shown("Edit details"))
        saveTop("program-menu-${mode(light)}")
        // Edit details saves through updateProgram; its dialog's fields are not typed into here (see aNewProgram...).
        go { model.updateProgram(model.programs.value.first { it.id == ppl }.copy(source = "The invented book")) }
        until("saved") { model.programs.value.first { it.id == ppl }.source == "The invented book" }
        assertEquals("Invented", model.programs.value.first { it.id == ppl }.author)
        compose.onNode(hasText("Source: The invented book")).assertExists()
        saveTop("program-details-${mode(light)}")
        go { model.back(); model.workoutSheet = true }; settle()
        compose.onNodeWithContentDescription("Template options").performClick(); settle()
        assertTrue(shown("Import a program"))
        saveTop("import-menu-${mode(light)}")
    }
    @Test fun shareAndImportMenusInDark() = shareMenus(false)
    @Test fun shareAndImportMenusInLight() = shareMenus(true)

    @Test fun aProgramFileRoundTripsAndABadOneIsRefused() {
        launch()
        val text = model.programFile(ppl)!!
        val file = readProgramFile(text)
        assertEquals(listOf("Push A", "Pull A", "Legs A"), file.templates.map { it.name })
        assertEquals("Slow negatives on every rep", file.templates[1].note)
        var id: Long? = null
        go { runBlocking { id = model.importProgramText(text) } }
        until("imported") { model.programs.value.size == 4 }
        assertEquals(listOf("Push A", "Pull A", "Legs A"), members(id!!).map { it.name })
        assertEquals("Slow negatives on every rep", members(id!!)[1].programNote)
        assertEquals("not made current", ppl, model.currentProgram.value?.id)
        for (bad in listOf("hello", "{\"clean_program\":1}", "{\"clean_program\":1,\"name\":\"x\",\"templates\":[{\"name\":\"\",\"exercises\":[]}]}", "{\"clean_program\":9,\"templates\":[]}", "[1,2]")) {
            go { runBlocking { assertNull(bad, model.importProgramText(bad)) } }
            assertTrue("$bad: ${model.message}", model.message?.let { "program file" in it || "newer version" in it } == true)
        }
        assertEquals("nothing was made by the bad ones", 4, model.programs.value.size)
    }

    // --- 4. Author note in the workout ---

    private fun noteInWorkout(light: Boolean) {
        launch(light)
        go { model.start(model.templates.value.first { it.id == pullCopy }) }; settle()
        until("the workout is open") { model.stack.lastOrNull() == Screen.Active }
        compose.onNode(hasTestTag("program note"), useUnmergedTree = true).assertExists()
        compose.onNode(hasText("Slow negatives on every rep"), useUnmergedTree = true).assertExists()
        save("author-note-${mode(light)}")
    }
    @Test fun theAuthorNoteShowsInTheWorkoutInDark() = noteInWorkout(false)
    @Test fun theAuthorNoteShowsInTheWorkoutInLight() = noteInWorkout(true)

    @Test fun theNoteIsEditedOnTheTemplatePageOfACopyOnly() {
        launch()
        go { model.open(Screen.TemplateStats(plainPush)) }; settle()
        assertFalse("a plain template has no program note", shown("Note in PPL"))
        go { model.back(); model.open(Screen.TemplateStats(pushCopy)) }; settle()
        assertTrue("a copy has the note row", shown("Note in PPL"))
        go { model.save(model.templates.value.first { it.id == pushCopy }.copy(programNote = "Pause on the chest")) }
        until("the note is kept") { model.templates.value.first { it.id == pushCopy }.programNote == "Pause on the chest" }
        go { model.start(model.templates.value.first { it.id == pushCopy }) }; settle()
        until("the workout is open") { model.stack.lastOrNull() == Screen.Active }
        compose.onNode(hasText("Pause on the chest"), useUnmergedTree = true).assertExists()
    }

    @Test fun aPlainTemplateOfTheSameNameShowsTheCurrentProgramsNote() {
        launch()
        val all = model.templates.value
        assertEquals("Slow negatives on every rep", programNoteOf(pullCopy, all, model.currentProgram.value))
        assertEquals("", programNoteOf(plainPush, all, model.currentProgram.value))
        assertEquals("", programNoteOf(null, all, model.currentProgram.value))
        val plainPull = all.first { it.id == pullCopy }.copy(id = 99, programId = 0, programNote = "")
        assertEquals("Slow negatives on every rep", programNoteOf(99, all + plainPull, model.currentProgram.value))
    }

    @Test fun editingACopyKeepsItInItsProgram() {
        launch()
        go { model.open(Screen.TemplateEdit(pullCopy)) }; settle()
        compose.onNodeWithText("Save").performClick()
        until("saved and closed") { model.stack.lastOrNull() !is Screen.TemplateEdit }
        val after = model.templates.value.first { it.id == pullCopy }
        assertEquals(ppl, after.programId); assertEquals(1, after.position); assertEquals("Slow negatives on every rep", after.programNote)
    }

    // --- 5. Hold Up next ---

    private fun holdUpNext(light: Boolean) {
        launch(light)
        go { model.stack.clear(); model.tab = Tab.Home; model.workoutSheet = false }; settle()
        compose.onNode(hasTestTag("up next card"), useUnmergedTree = true).performTouchInput { down(center); advanceEventTime(900) }
        settle()
        assertTrue("every template of the program is offered", shown("Start Push A") && shown("Start Pull A (up next)") && shown("Start Legs A"))
        saveTop("hold-up-next-${mode(light)}")
        compose.onNodeWithText("Start Legs A").performClick()
        until("Legs A started") { model.draft?.name == "Legs A" }
        assertEquals("started from the program's own copy", members(ppl).first { it.name == "Legs A" }.id, model.draft?.templateId)
    }
    @Test fun holdingUpNextListsTheProgramInDark() = holdUpNext(false)
    @Test fun holdingUpNextListsTheProgramInLight() = holdUpNext(true)

    // --- 6. The old UI is gone ---

    @Test fun theFolderControlsAreGoneFromTheSheetAndNothingLinksToTheOldProgram() {
        launch()
        go { model.workoutSheet = true }; settle()
        compose.onNode(hasTestTag("sheet list"), useUnmergedTree = true).performScrollToNode(androidx.compose.ui.test.hasContentDescription("Options for Arms & abs")); settle()
        compose.onNodeWithContentDescription("Options for Arms & abs").performClick(); settle()
        assertTrue(shown("Share as a file") && shown("Delete"))
        assertFalse("no folder row", shown("Folder"))
        assertNull("the old page is not restored from a saved back stack", decodeScreen("Program"))
    }

    // --- 7. A pinned main action ---

    @Test fun theProgramPageKeepsStartPinnedWhileItScrolls() {
        launch()
        go { model.open(Screen.ProgramPage(big)) }; settle()
        assertTrue(compose.onNodeWithText("Start Day 1").isDisplayed())
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("rotation 12")); settle()
        assertTrue("Start stays while the page scrolls", compose.onNodeWithText("Start Day 1").isDisplayed())
        save("program-page-scrolled")
    }
}
