package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * B1 stage 5 (audit 2026-12-16): AI-3 the iPhone is offered a Strong CSV or a backup zip and routes it to import, UX-8 "Up next, last done ...",
 * UX-36 "Last done Tue 13 Oct" keeps its capitals, UX-15 the Home weight line uses the real minus.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B1ShareAndWordsTest {
    @get:Rule val compose = createEmptyComposeRule()

    // --- AI-3 ---

    @Test fun `the iPhone declares CSV and zip files as ones Clean can open`() {
        val plist = File("../iosApp/Clean/Info.plist").readText()
        assertTrue("no CSV type in Info.plist", "public.comma-separated-values-text" in plist)
        assertTrue("no zip type in Info.plist", "public.zip-archive" in plist)
        assertTrue("the templates type went", "public.json" in plist)
    }

    @Test fun `only a json file is a templates file, a csv or a zip is history to import`() {
        assertTrue(isTemplatesFile("/tmp/picked/clean_templates_2026-12-01.json"))
        assertTrue(isTemplatesFile("/tmp/picked/Templates.JSON"))
        assertFalse(isTemplatesFile("/tmp/picked/strong_workouts.csv"))
        assertFalse(isTemplatesFile("/tmp/picked/Clean backup 2026-12-01.zip"))
        assertFalse(isTemplatesFile(null))
    }

    private fun open(): Pair<ActivityScenario<MainActivity>, AppModel> {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var model: AppModel
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded }
        return scenario to model
    }

    @Test fun `a shared CSV opens Settings' import and a shared templates file opens the Workout sheet`() {
        val (scenario, model) = open()
        // Looked at in the same step as the call, before the Settings page that takes the file has been drawn.
        compose.runOnIdle {
            model.receiveSharedFile("/tmp/picked/strong_workouts.csv", isTemplatesFile("/tmp/picked/strong_workouts.csv"))
            assertEquals(Screen.Settings, model.stack.last())
            assertEquals(PAGE_TRANSFER, model.settingsPage)
            assertEquals("/tmp/picked/strong_workouts.csv", model.sharedImport)
            assertNull(model.sharedFile)
        }
        compose.runOnIdle {
            model.receiveSharedFile("/tmp/picked/templates.json", isTemplatesFile("/tmp/picked/templates.json"))
            assertTrue(model.workoutSheet)
            assertEquals("/tmp/picked/templates.json", model.sharedFile)
        }
        scenario.close()
    }

    // --- UX-8, UX-36 ---

    private val today = LocalDate(2026, 12, 16)

    private fun day(d: LocalDate) = prettyDay(d)

    @Test fun `the template after the last one done says when it was last done`() {
        assertEquals("Up next, last done ${day(LocalDate(2026, 10, 26))}", rotationLine(true, "2026-10-26 18:00:00", today))
        assertEquals("Up next, last done 3 days ago", rotationLine(true, "2026-12-13 18:00:00", today))
        assertEquals("Up next, last done yesterday", rotationLine(true, "2026-12-15 18:00:00", today))
        assertEquals("Up next, not done yet", rotationLine(true, null, today))
        assertEquals(day(LocalDate(2026, 10, 26)), rotationLine(false, "2026-10-26 18:00:00", today))
    }

    @Test fun `the last done line keeps the weekday and the month capitalised`() {
        assertEquals("Last done ${day(LocalDate(2026, 10, 13))}", lastDoneLine("2026-10-13 18:00:00", today))
        assertEquals("Last done today", lastDoneLine("2026-12-16 07:00:00", today))
        assertEquals("Last done yesterday", lastDoneLine("2026-12-15 07:00:00", today))
        assertEquals("Last done 12 days ago", lastDoneLine("2026-12-04 07:00:00", today))
    }

    // --- UX-15 ---

    @Test fun `the Home weight line writes a loss with the real minus`() {
        if (!Formats.ready) Formats.platform = AndroidPlatform(ApplicationProvider.getApplicationContext())
        assertEquals("−0.9 vs a month ago (16 Nov)", homeWeightLine(-0.9, "kg", LocalDate(2026, 11, 16), today, false))
        assertEquals("+0.4 vs a month ago (16 Nov)", homeWeightLine(0.4, "kg", LocalDate(2026, 11, 16), today, false))
        assertEquals("no change vs a month ago (16 Nov)", homeWeightLine(0.0, "kg", LocalDate(2026, 11, 16), today, false))
    }
}
