package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.WorkoutRow
import clean.core.readImportFile
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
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
 * B5 stage 1 (audit 2026-12-16), the parts that live in the app: KB-1 a stored date that is not a date never stops the app and an import leaves such
 * rows out with its reason, KB-5/IP-3 a Windows text file is previewed and says so, IP-8 the import is written by the model, so it does not depend on the page.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B5Stage1Test {
    @get:Rule val compose = createEmptyComposeRule()

    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""

    private fun strong(vararg dates: String): ByteArray {
        val rows = dates.mapIndexed { n, d -> "\"${n + 1}\";\"$d\";\"Push\";\"3600\";\"Bench Press (Barbell)\";\"1\";\"60.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" }
        return (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()
    }

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    private fun awaitTrue(condition: () -> Boolean) {
        val until = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < until) { "Condition still not satisfied after 10 s" }
            Thread.sleep(50)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) // moves the main clock on, so the 0.7 s of import steps passes
        }
    }

    @Test fun rowsWithAnUnreadableDateAreLeftOutOfAnImportWithTheReason() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Dates")
        val import = repo.previewWorkouts(id, strong("2025-04-30 18:00:00", "31/03/2025 18:00", "x", "0000-00-00 00:00:00", "2025-04-31 18:00:00"))
        assertEquals(2, import.workouts)
        assertEquals(mapOf("the date could not be read" to 3), import.skipped)
        repo.commit(id, import)
        assertEquals(listOf("2025-04-30 18:00:00", "2025-04-31 18:00:00"), repo.rows(id).map { it.date })
    }

    @Test fun aWindowsTextFileIsPreviewedAndSaysItWasReadThatWay() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Windows")
        val text = "Date,Exercise,Reps,Weight (kg)\n2025-03-02 18:04:11,\u00DCbung Kniebeuge,8,60\n"
        val bytes = ByteArray(text.length) { text[it].code.toByte() } // Latin-1 and Windows-1252 agree on U+00DC
        val import = repo.previewImport(id, readImportFile(bytes), lbs = false)
        assertEquals(1, import.workouts)
        assertEquals("\u00DCbung Kniebeuge", import.rows.single().exerciseName)
        assertNotNull(import.readAs)
        assertTrue(import.readAs!!.startsWith("Read as Windows text"))
        val utf8 = repo.previewImport(id, readImportFile(text.encodeToByteArray()), lbs = false)
        assertEquals(null, utf8.readAs)
    }

    @Test fun anAmbiguousFileCarriesItsQuestionIntoThePreview() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Ambiguous")
        val csv = "Date,Exercise,Reps\n03/04/2026,Squat,5\n05/06/2026,Squat,5\n"
        val day = repo.previewImport(id, readImportFile(csv.encodeToByteArray()), lbs = false)
        assertEquals(listOf("2026-04-03 00:00:00", "2026-06-05 00:00:00"), day.rows.map { it.date }.distinct())
        assertEquals("03/04/2026", day.dateAmbiguity?.sample)
        val month = repo.previewImport(id, readImportFile(csv.encodeToByteArray()), lbs = false, dateOrder = clean.core.DateOrder.MONTH_FIRST)
        assertEquals(listOf("2026-03-04 00:00:00", "2026-05-06 00:00:00"), month.rows.map { it.date }.distinct())
    }

    private fun launch(rows: List<WorkoutRow> = emptyList()): Triple<ActivityScenario<MainActivity>, AppModel, Long> {
        val id = runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
            id
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var model: AppModel
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded }
        return Triple(scenario, model, id)
    }

    private fun row(n: Int, date: String) = WorkoutRow("$n", date, "Push", "3600", "Bench Press (Barbell)", "1", "60.0", "8", "", "", "", "", "")

    @Test fun theAppOpensWithBadDatesAlreadyStoredByAnOlderVersion() {
        val stored = listOf(row(1, "2025-04-30 18:00:00"), row(2, "2025-04-31 18:00:00"), row(3, "31/03/2025 18:00"), row(4, "x"))
        val (_, model, _) = launch(stored)
        awaitTrue { model.workouts.value.size == 4 }
        for (w in model.workouts.value) assertTrue("day of '${w.date}' is '${w.day}'", runCatching { LocalDate.parse(w.day) }.isSuccess)
        assertEquals("2025-04-30", model.workouts.value.first { it.date == "2025-04-31 18:00:00" }.day)
    }

    @Test fun theImportIsWrittenByTheModelAndSaysSo() {
        val (_, model, id) = launch()
        val import = runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).previewWorkouts(id, strong("2025-04-30 18:00:00", "2025-05-02 18:00:00")) }
        var done = false
        model.importWorkouts(id, import) { done = true }
        awaitTrue { done }
        awaitTrue { model.importSheet is ImportSheet.Result }
        assertEquals(2, (model.importSheet as ImportSheet.Result).workouts)
        awaitTrue { model.workouts.value.size == 2 }
    }
}
