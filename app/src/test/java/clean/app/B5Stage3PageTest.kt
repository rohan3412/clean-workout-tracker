package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasTestTag
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.ImportStep
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.CsvFormatException
import clean.core.WorkoutRow
import clean.core.plainImportError
import clean.core.readImportFile
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * B5 stage 3 through the screen: the progress sheet, the result card with Undo, the plain error sheet with Details, Settings' "Last import" row with its
 * confirm, no second import while one runs, and the check page's small fixes. Pictures: `build/screens/import-*.png` (Dark and Light).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class B5Stage3PageTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var window: android.view.View? = null
    private var launched: ActivityScenario<MainActivity>? = null
    private var profileId = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    /** Rohan has two sessions; the file is a Hevy export of five more, one of them at the very start of a stored one. */
    private val hevy = """
title,start_time,end_time,description,exercise_title,superset_id,exercise_notes,set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe
Push,"4 Mar 2025, 18:12","4 Mar 2025, 19:10",,Bench Press (Barbell),,,1,normal,60,8,,,
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Bench Press (Barbell),,,0,warmup,40,10,,,
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Bench Press (Barbell),,,1,normal,60,8,,,
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Cable Fly,,,0,normal,15,12,,,
Pull,"2 Feb 2026, 18:00","2 Feb 2026, 19:05",,Barbell Row,,,1,normal,55,8,,,
Pull,"2 Feb 2026, 18:00","2 Feb 2026, 19:05",,Lat Pulldown (Cable),,,1,normal,45,12,,,
Legs,"9 Mar 2026, 07:10","9 Mar 2026, 08:15",,Squat (Barbell),,,1,normal,100,5,,,
Legs,"9 Mar 2026, 07:10","9 Mar 2026, 08:15",,Squat (Barbell),,,2,normal,100,5,,,
Push,"16 Mar 2026, 18:00","16 Mar 2026, 19:00",,Bench Press (Barbell),,,1,normal,62.5,6,,,
Pull,"23 Mar 2026, 18:05","23 Mar 2026, 19:00",,Barbell Row,,,1,normal,57.5,8,,,
""".trimStart()

    private fun launch() {
        runBlocking {
            val repo = repo()
            profileId = repo.createProfile("Rohan")
            repo.dao.put(Kv("active", profileId.toString()))
            repo.dao.put(Kv("welcome:$profileId", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val stored = listOf(
                WorkoutRow("1", "2025-03-04 18:12:00", "Push", "3600", "Bench Press (Barbell)", "1", "60.0", "8", "", "", "", "", ""),
                WorkoutRow("2", "2026-02-20 18:00:00", "Pull", "3600", "Barbell Row", "1", "50.0", "10", "", "", "", "", ""),
            )
            repo.dao.insertRows(stored.map { RowEntity.of(profileId, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 2 }
    }

    private fun settle() {
        val end = System.currentTimeMillis() + 1_500
        while (System.currentTimeMillis() < end) { compose.waitForIdle(); Thread.sleep(50) }
    }

    private fun waitReal(what: String, ms: Long = 15_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle(); Thread.sleep(50)
        }
    }

    /** The window and every dialog window over it (the sheets), drawn into one picture. */
    private fun shot(name: String) {
        settle()
        val view = window!!
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        view.draw(canvas)
        val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val roots = global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<android.view.View>
        for (root in roots) if (root !== view && root.width > 0) root.draw(canvas)
        val out = File("build/screens").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun theme(dark: Boolean) {
        compose.runOnIdle { model.setOption(clean.core.LOOK_THEME_KEY, if (dark) "dark" else "light") }
        repeat(200) { if (model.look.value.dark == dark) return@repeat; Thread.sleep(50); compose.waitForIdle() }
    }

    private fun tag(t: String) = compose.onNodeWithTag(t, useUnmergedTree = true)
    private fun tap(t: String) = tag(t).performSemanticsAction(SemanticsActions.OnClick)
    private fun exists(t: String) = compose.onAllNodes(hasTestTag(t), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun textOf(t: String) = tag(t).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("") { it.text }

    private fun openCheck(fileName: String? = null) {
        val check = runBlocking { ImportCheck.open(repo(), readImportFile(hevy.encodeToByteArray()), model.profile.value!!, {}, fileName) }
        compose.runOnIdle { model.importCheck = check }
        settle()
    }

    /** Taps Import on the check page and waits for the result card. */
    private fun importAll(): ImportSheet.Result {
        openCheck()
        tap("import button")
        waitReal("result") { model.importSheet is ImportSheet.Result }
        settle()
        return model.importSheet as ImportSheet.Result
    }

    private fun openSettingsImport() {
        compose.runOnIdle { model.importSheet = null; model.stack.clear() }
        settle()
        compose.runOnIdle { model.settingsPage = PAGE_TRANSFER; model.open(Screen.Settings) }
        settle()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToKey("s-import")
        settle()
    }

    @Test fun theProgressSheetShowsTheStepAndCancelOnlyBeforeSaving() {
        launch()
        for (dark in listOf(true, false)) {
            theme(dark)
            val suffix = if (dark) "" else "-light"
            compose.runOnIdle { model.importSheet = ImportSheet.Progress("Reading the file", ImportStep.READING) { model.importSheet = null }.also { it.fraction = 0.15f } }
            settle()
            assertTrue(exists("import cancel"))
            assertEquals("Reading file", textOf("import step"))
            shot("import-reading$suffix")
            compose.runOnIdle { model.importSheet = ImportSheet.Progress("Adding 1,240 workouts", ImportStep.SAVING, null).also { it.fraction = 0.55f } }
            settle()
            assertFalse("no Cancel once saving has begun", exists("import cancel"))
            assertEquals("Saving workouts", textOf("import step"))
            shot("import-progress$suffix")
        }
    }

    @Test fun importingShowsTheResultWithTheCountsAndTheCardIsTheOnlyMessage() {
        launch()
        val r = importAll()
        assertEquals(5, r.workouts)
        assertEquals(1, r.alreadyHere)
        assertEquals(9, r.sets)
        assertEquals("Added 5 workouts to Rohan", textOf("import result title"))
        assertTrue(textOf("import result counts").contains("9 sets"))
        assertTrue(textOf("import result counts").contains("1 already here"))
        assertEquals(7, model.workouts.value.size)
        for (dark in listOf(true, false)) { theme(dark); shot(if (dark) "import-result" else "import-result-light") }
    }

    @Test fun undoOnTheCardTakesTheImportBackOut() {
        launch()
        importAll()
        tap("import undo")
        waitReal("undone") { model.workouts.value.size == 2 && model.importSheet == null }
        assertEquals("Removed 5 workouts", model.message)
        assertEquals(listOf("2025-03-04 18:12:00", "2026-02-20 18:00:00"), runBlocking { repo().rows(profileId) }.map { it.date }.distinct())
    }

    @Test fun settingsOffersRemoveAfterwardsAndAsksWithCountsAndKeepsTheEdited() {
        launch()
        importAll()
        // A workout logged by hand afterwards, and one imported workout changed since.
        runBlocking {
            val r = repo()
            r.dao.insertRows(listOf(WorkoutRow("9", "2026-04-02 19:00:00", "Push", "3000", "Bench Press (Barbell)", "1", "65.0", "5", "", "", "", "", "")).map { RowEntity.of(profileId, it) })
            val legs = r.dao.rowsOn(profileId, "2026-03-09 07:10:00")
            r.dao.updateRows(listOf(legs[0].copy(reps = "6")))
        }
        for (dark in listOf(true, false)) {
            theme(dark)
            openSettingsImport()
            assertTrue(exists("last import"))
            shot(if (dark) "import-settings-row" else "import-settings-row-light")
            tap("last import")
            waitReal("the ask") { exists("last import kept") }
            assertEquals("1 you changed since stay as they are.", textOf("last import kept"))
            shot(if (dark) "import-remove-confirm" else "import-remove-confirm-light")
            if (!dark) tap("last import remove") else compose.runOnIdle { launched!!.onActivity { it.onBackPressedDispatcher.onBackPressed() } }
            settle()
        }
        waitReal("removed") { model.message?.startsWith("Removed") == true }
        assertEquals("Removed 4 workouts; kept 1 you changed since", model.message)
        val left = runBlocking { repo().rows(profileId) }.map { it.date }.distinct()
        assertEquals(listOf("2025-03-04 18:12:00", "2026-02-20 18:00:00", "2026-03-09 07:10:00", "2026-04-02 19:00:00"), left)
        openSettingsImport()
        assertFalse("the row goes once removed", exists("last import"))
    }

    @Test fun theErrorSheetSaysItPlainlyAndKeepsTheTechnicalTextUnderDetails() {
        launch()
        for (dark in listOf(true, false)) {
            theme(dark)
            val suffix = if (dark) "" else "-light"
            var again = false
            compose.runOnIdle { model.importSheet = ImportSheet.Failed(plainImportError(CsvFormatException("Record 3: unterminated field")), { again = true }) }
            settle()
            assertEquals("Clean could not read this file", textOf("import error title"))
            assertEquals("The file stops in the middle of a row, so part of it is missing.", textOf("import error cause"))
            assertFalse("Details start closed", exists("import details"))
            shot("import-error$suffix")
            tap("import details toggle")
            settle()
            assertEquals("Record 3: unterminated field", textOf("import details"))
            assertTrue(exists("import copy"))
            shot("import-error-details$suffix")
            tap("import pick another")
            settle()
            assertTrue(again)
            assertNull(model.importSheet)
        }
    }

    @Test fun aSecondImportIsRefusedWhileOneRuns() {
        launch()
        compose.runOnIdle { model.importSheet = ImportSheet.Progress("Adding 5 workouts", ImportStep.SAVING, null) }
        val check = runBlocking { ImportCheck.open(repo(), readImportFile(hevy.encodeToByteArray()), model.profile.value!!, {}) }
        runBlocking { model.importWorkouts(profileId, check.base).join() }
        assertEquals("An import is already running", model.message)
        assertEquals(2, runBlocking { repo().rows(profileId) }.map { it.date }.distinct().size)
    }

    @Test fun theCheckPageSaysOneIsAlreadyHereInTheSingularAndShowsTheFilesName() {
        launch()
        openCheck(fileName = "hevy workouts.csv")
        assertEquals("1 is already here and stays as it is", textOf("import already"))
        assertEquals("Hevy export · hevy workouts.csv · 1 KB", textOf("import source"))
        compose.runOnIdle { model.importCheck = null }
        settle()
        // Two stored sessions that the file also holds: the plural.
        runBlocking { repo().dao.insertRows(listOf(WorkoutRow("3", "2026-03-16 18:00:00", "Push", "3600", "Bench Press (Barbell)", "1", "62.5", "6", "", "", "", "", "")).map { RowEntity.of(profileId, it) }) }
        openCheck()
        assertEquals("2 are already here and stay as they are", textOf("import already"))
    }
}
