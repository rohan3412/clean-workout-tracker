package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.ExerciseSetting
import clean.app.data.Kv
import clean.app.data.MeasurementEntity
import clean.app.data.Profile
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The pictures in the README (`docs/screenshots/`), taken from the real app over a made-up log of an invented person, never anyone's real history. It checks nothing:
 * it is not part of the regression suite, and `tools/readme-screens.ps1` runs it and copies the pictures from `build/screens/readme/` into `docs/screenshots/`.
 * Run it again for each release so the README stays current; the file names are the ones the README points to.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ReadmeShotsTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val names = listOf(
        "Bench Press (Barbell)", "Squat (Barbell)", "Lat Pulldown (Cable)", "Overhead Press (Barbell)", "Bicep Curl (Dumbbell)",
        "Triceps Pushdown (Cable)", "Romanian Deadlift (Barbell)", "Lateral Raise (Dumbbell)",
    )

    private lateinit var model: AppModel
    private var window: android.view.View? = null

    /** An invented person: thirty weeks of three workouts a week that get a little heavier, a height, a goal, a weigh-in a week and a few measurements. */
    private fun seed(female: Boolean) = runBlocking {
        val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
        val id = repo.createProfile("Alex")
        repo.dao.put(Kv("active", id.toString()))
        repo.dao.put(Kv("welcome:$id", "done"))
        repo.dao.put(Kv(TOUR_SEEN, "yes"))
        repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
        // Drawn on a software canvas, where the blur cannot run: the solid glass is what shows.
        repo.dao.put(Kv("glass.reduce", "on"))
        repo.dao.put(Kv("ui.motion", "off"))
        // The "last week" pill is a toast shown once a week; marked as shown, it does not sit over the pictures.
        repo.dao.put(Kv("weekpill:$id", clean.core.weekStart(LocalDate.now()).toString()))
        if (female) repo.dao.put(Kv("figure:$id", "female"))
        val rows = ArrayList<WorkoutRow>()
        val first = LocalDate.now().minusWeeks(30)
        var n = 0
        for (week in 0 until 30) for (offset in listOf(0L, 2L, 4L)) {
            n++
            val day = first.plusWeeks(week.toLong()).plusDays(offset)
            if (day >= LocalDate.now()) continue
            val date = day.atTime(18, 0).format(STRONG_DATE_FORMAT)
            val name = listOf("Push", "Pull", "Legs")[n % 3]
            for (e in 0 until 4) {
                val exercise = names[(n + e * 3) % names.size]
                rows += WorkoutRow(n.toString(), date, name, "3900", exercise, "W", "20.0", "10", "", "", "", "", "")
                for (s in 1..3) rows += WorkoutRow(n.toString(), date, name, "3900", exercise, s.toString(), decimalText(40.0 + n * 0.5 + e * 5), (8 + s % 3).toString(), "", "", "", "", "")
            }
        }
        // One workout this morning, so the month and the week are never empty on the first days of one.
        n++
        val morning = LocalDate.now().atTime(6, 0).format(STRONG_DATE_FORMAT)
        for (e in 0 until 4) {
            val exercise = names[(n + e * 3) % names.size]
            for (s in 1..3) rows += WorkoutRow(n.toString(), morning, "Push", "3000", exercise, s.toString(), decimalText(40.0 + n * 0.5 + e * 5), (8 + s % 3).toString(), "", "", "", "", "")
        }
        repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
        for (t in listOf("Push", "Pull", "Legs")) {
            val blocks = names.take(6).joinToString(",") { "{\"exercise\":\"$it\",\"sets\":[\"\",\"\",\"\"]}" }
            repo.dao.put(TemplateEntity(0, id, t, "[$blocks]"))
        }
        repo.dao.update(Profile(id, "Alex", "kg", 178.0))
        repo.dao.put(ExerciseSetting(id, "Bench Press (Barbell)", goal = "100.0x5"))
        repo.dao.put(Kv("goal.weight:$id", "78.0|82.0|${LocalDate.now().minusWeeks(20)}"))
        repo.dao.insertMeasurements((0 until 4).flatMap { k ->
            val at = LocalDate.now().minusWeeks(k * 3L).atTime(8, 0).format(STRONG_DATE_FORMAT)
            listOf(MeasurementEntity(0, id, "waist.csv", at, decimalText(84.0 - k)), MeasurementEntity(0, id, "chest.csv", at, decimalText(101.0 + k * 0.5)))
        })
        repo.dao.insertMeasurements((0 until 30).map { MeasurementEntity(0, id, "weight.csv", LocalDate.now().minusWeeks(it.toLong()).atTime(8, 0).format(STRONG_DATE_FORMAT), decimalText(82.0 - it * 0.1)) })
    }

    private fun shot(name: String, dialogs: Boolean = false) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val view = window!!
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        view.draw(canvas)
        if (dialogs) {
            val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST")
            val roots = global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<android.view.View>
            for (root in roots) if (root !== view && root.width > 0) root.draw(canvas)
        }
        val out = File("build/screens/readme").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)

    @Test fun `the readme pictures`() {
        seed(female = true)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(30_000) { model.workouts.value.isNotEmpty() && model.consistency.value != null }
        shot("home")
        go { model.tab = Tab.Progress }; shot("progress")
        go { model.tab = Tab.Home; model.openWorkoutSheet() }; shot("start-a-workout")
        go { model.workoutSheet = false; model.stack.clear(); model.openBody() }; shot("body")
        go { model.stack.clear(); model.open(Screen.WorkoutDetail(model.workouts.value.last().date)) }; shot("workout")
        go { model.stack.clear(); model.open(Screen.ExerciseDetail(names[0], tab = 2)) }; shot("exercise-charts")
        go { model.stack.clear(); model.open(Screen.Calendar()) }; shot("calendar")
        go {
            model.stack.clear()
            val done = { w: String, r: String -> DraftSet(SetType.NORMAL, w, r, done = true) }
            model.putDraft(Draft("Push", System.currentTimeMillis() - 20 * 60_000, names.take(3).mapIndexed { i, name ->
                DraftBlock(name, listOf(done("${60 + i * 10}", "8"), done("${60 + i * 10}", "8"), DraftSet(SetType.NORMAL), DraftSet(SetType.NORMAL)))
            }))
            model.open(Screen.Active)
        }
        shot("workout-running")
        go { model.stack.clear(); model.settingsPage = PAGE_LOOK; model.open(Screen.Settings) }; shot("look")
        scenario.close()
    }
}
