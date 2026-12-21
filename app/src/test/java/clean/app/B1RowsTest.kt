package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Profile
import clean.app.data.Repo
import clean.app.data.open
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.SetType
import clean.core.lbToKg
import kotlinx.coroutines.runBlocking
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
 * B1 stage 1 (audit 2026-12-16): KB-2 a correction never moves a workout onto another workout's start, KB-14 a pound box nobody edited
 * saves the stored kilograms, KB-13 undoing an old rename also reaches the rows a later rewrite gave new ids.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B1RowsTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val first = "2026-09-24 18:00:00"
    private val second = "2026-10-01 18:00:00"
    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""

    private fun row(n: Int, date: String, set: Int, kg: String, reps: String = "5") =
        "\"$n\";\"$date\";\"Push\";\"3600\";\"Bench Press (Barbell)\";\"$set\";\"$kg\";\"$reps\";\"\";\"\";\"\";\"\";\"\""

    private fun csv(vararg rows: String) = (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    private fun open(unit: String, vararg rows: String): Pair<ActivityScenario<MainActivity>, AppModel> {
        runBlocking {
            val repo = repo()
            val id = repo.createProfile("Test")
            repo.dao.update(Profile(id, "Test", unit, 178.0))
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.commit(id, repo.previewWorkouts(id, csv(*rows)))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var model: AppModel
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded && model.workouts.value.isNotEmpty() }
        return scenario to model
    }

    private fun awaitTrue(condition: () -> Boolean) {
        val until = System.currentTimeMillis() + 30_000
        while (!condition()) {
            check(System.currentTimeMillis() < until) { "Condition still not satisfied after 30 s" }
            Thread.sleep(50)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        }
    }

    // --- KB-2 ---

    @Test fun `a correction cannot move a workout onto the start of another`() {
        val (scenario, model) = open("kg", row(1, first, 1, "80.0"), row(2, second, 1, "60.0"), row(2, second, 2, "60.0"))
        compose.runOnIdle {
            model.editWorkout(model.workouts.value.first { it.date == second })
            model.putCorrection(model.correction!!.copy(pastDate = first))
            assertFalse(model.saveCorrection())
            assertEquals("A workout already starts at that time", model.message)
            // The page keeps what was typed, so the time can be changed and saved again.
            assertNotNull(model.correction)
        }
        compose.waitForIdle()
        assertEquals(listOf(first, second), model.workouts.value.map { it.date }.sorted())
        assertEquals(2, model.workouts.value.first { it.date == second }.blocks.single().sets.size)
        scenario.close()
    }

    @Test fun `the database refuses a correction onto another workout's start`() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Rows")
        repo.commit(id, repo.previewWorkouts(id, csv(row(1, first, 1, "80.0"), row(2, second, 1, "60.0"), row(2, second, 2, "60.0"))))
        repo.correctWorkout(id, second, first, "Push", 3600, listOf(NewBlock("Bench Press (Barbell)", listOf(NewSet(SetType.NORMAL, 70.0, 5)))), "")
        val rows = repo.dao.rowsNow(id)
        assertEquals(listOf(first, second, second), rows.map { it.date })
        assertEquals(listOf("80.0", "60.0", "60.0"), rows.map { it.weightKg })
    }

    // --- KB-14 ---

    @Test fun `a pound box nobody edited saves the stored kilograms, and an edited one saves what was typed`() {
        // 136.25 lb stored as 61.8029 kg shows as 136.5 in the box; saving it unchanged must not turn it into 61.9164.
        val (scenario, model) = open("lb", row(1, first, 1, "61.8029"), row(1, first, 2, "100.0"))
        assertEquals("136.5", entryWeight(61.8029, "lb"))
        compose.runOnIdle {
            model.editWorkout(model.workouts.value.single())
            model.putCorrection(model.correction!!.copy(name = "Push again"))
            assertTrue(model.saveCorrection())
        }
        awaitTrue { model.workouts.value.any { it.name == "Push again" } }
        assertEquals(listOf(61.8029, 100.0), model.workouts.value.single().blocks.single().sets.map { it.weight })

        compose.runOnIdle {
            model.editWorkout(model.workouts.value.single())
            val d = model.correction!!
            model.putCorrection(d.copy(blocks = d.blocks.map { b -> b.copy(items = b.items.mapIndexed { i, it -> if (i == 0) (it as DraftSet).copy(weight = "140") else it }) }, name = "Push once more"))
            assertTrue(model.saveCorrection())
        }
        awaitTrue { model.workouts.value.any { it.name == "Push once more" } }
        assertEquals(listOf(lbToKg(140.0), 100.0), model.workouts.value.single().blocks.single().sets.map { it.weight })
        scenario.close()
    }

    // --- KB-13 ---

    @Test fun `undoing a rename also reaches rows a later rewrite gave new ids`() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Rename")
        repo.commit(id, repo.previewWorkouts(id, csv(row(1, first, 1, "80.0"), row(2, second, 1, "60.0"), row(2, second, 2, "60.0"))))
        val from = "Bench Press (Barbell)"
        val entry = repo.renameExercise(id, from, "Bench", false, null, false, "2026-12-16 10:00:00")
        assertEquals(3, entry.rows.size)
        // Marking the second workout left and right deletes its rows and inserts them again with new ids.
        assertTrue(repo.markSides(id, second, "Bench", 0, true))
        val restored = repo.undoRename(id, entry)
        val names = repo.dao.rowsNow(id).map { it.exerciseName }
        assertEquals("rows still under the new name: $names", emptyList<String>(), names.filter { it == "Bench" })
        assertEquals(4, restored)
    }
}
