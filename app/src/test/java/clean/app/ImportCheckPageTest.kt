package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.ForeignWeight
import clean.core.WorkoutRow
import clean.core.readImportFile
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
 * B5 stage 2: the "Check before importing" page on a realistic file (three years of a Hevy export, warm-ups, a typo'd name close to one the profile has, a
 * treadmill, unreadable dates), driven through the screen: a switch and the Import button write what the page counted, Back writes nothing. Takes the
 * pictures for `build/screens/import-check.png` (Dark) and `import-check-light.png`, plus the scrolled ones.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ImportCheckPageTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var window: android.view.View? = null
    private var launched: ActivityScenario<MainActivity>? = null
    private var profileId = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    /** About 150 sessions from Jan 2024 to Dec 2026, three kinds in rotation, with gaps; a few bad rows at the end. */
    private fun hevyFile(): String {
        val out = StringBuilder("title,start_time,end_time,description,exercise_title,superset_id,exercise_notes,set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe\n")
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val plans = listOf(
            "Push" to listOf("Bench Press (Barbell)", "Incline Bench Press (Dumbbell)", "Cable Fly", "Triceps Pushdown (Cable)", "Lateral Raise (Dumbbell)"),
            "Pull" to listOf("Barbell Row", "Lat Pulldown (Cable)", "Face Pull (Cable)", "Bicep Curl (Dumbbell)"),
            "Legs" to listOf("Squat (Barbell)", "Romanian Deadlift (Barbell)", "Leg Press", "Seated Calf Raise", "Treadmill"),
        )
        var n = 0
        for (year in 2024..2026) for (m in 0 until 12) {
            if (year == 2026 && m == 11) continue
            // Fewer sessions in the lazy months, a burst in the spring.
            val count = when { (year * 12 + m) % 7 == 3 -> 1; m in 2..4 -> 6; else -> 4 }
            for (k in 0 until count) {
                val day = 1 + (k * 6 + m) % 27
                val (title, names) = plans[n % 3]
                n++
                val start = "$day ${months[m]} $year, 18:${(10 + n % 40).toString().padStart(2, '0')}"
                for (name in names) {
                    if (name == "Treadmill") { out.append("$title,\"$start\",\"$start\",,$name,,,0,normal,,,3.${n % 9},1500,\n"); continue }
                    val base = 20 + (name.length * 3) % 60 + (year - 2024) * 5
                    out.append("$title,\"$start\",\"$start\",,$name,,,0,warmup,${base / 2},10,,,\n")
                    for (s in 1..3) out.append("$title,\"$start\",\"$start\",,$name,,,$s,normal,${base + s},${12 - s * 2 + n % 3},,,\n")
                }
            }
        }
        // A typo of a name the profile has, an exercise with no name and two dates nobody can read.
        out.append("Push,\"3 Dec 2026, 18:20\",\"3 Dec 2026, 19:00\",,Bench Pres (Barbell),,,0,normal,70,5,,,\n")
        out.append("Push,\"3 Dec 2026, 18:20\",\"3 Dec 2026, 19:00\",,,,,0,normal,70,5,,,\n")
        out.append("Push,\"31/31/2026\",\"31/31/2026\",,Cable Fly,,,0,normal,20,10,,,\n")
        out.append("Push,\"sometime in May\",\"sometime in May\",,Cable Fly,,,0,normal,20,10,,,\n")
        return out.toString()
    }

    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            profileId = repo.createProfile("Rohan")
            repo.dao.put(Kv("active", profileId.toString()))
            repo.dao.put(Kv("welcome:$profileId", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            // Rohan already has two sessions that the file also holds (one at the very same start, one the same day at another time) and the real spelling of the typo.
            val stored = listOf(
                WorkoutRow("1", "2025-03-04 18:12:00", "Push", "3600", "Bench Press (Barbell)", "1", "60.0", "8", "", "", "", "", ""),
                WorkoutRow("2", "2026-12-03 18:00:00", "Push", "3600", "Bench Press (Barbell)", "1", "70.0", "5", "", "", "", "", ""),
            )
            repo.dao.insertRows(stored.map { RowEntity.of(profileId, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 2 }
    }

    private fun open(text: String = hevyFile(), weighIns: Boolean = true) {
        val check = runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            ImportCheck.open(repo, readImportFile(text.encodeToByteArray()), model.profile.value!!, {}).also {
                if (weighIns) it.base = it.base.copy(weights = (0 until 31).map { d -> ForeignWeight("2026-11-${(d % 28 + 1).toString().padStart(2, '0')} 07:${10 + d} :00".replace(" :", ":"), 80.0 - d * 0.05) })
            }
        }
        compose.runOnIdle { model.importCheck = check }
        settle()
    }

    private fun settle() {
        val end = System.currentTimeMillis() + 2_000
        while (System.currentTimeMillis() < end) { compose.waitForIdle(); Thread.sleep(50) }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle(); Thread.sleep(50)
        }
    }

    private fun shot(name: String) {
        settle()
        val view = window!!
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val out = File("build/screens").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tap(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
    private fun count() = model.importCheck!!.let { c -> c.base.select(c.plan, model.today) }

    @Test fun picturesDarkAndLight() {
        launch()
        open()
        val check = model.importCheck!!
        // The file's names: the profile has Bench Press (Barbell); the typo is offered, the sessions on 4 Mar 2025 and 3 Dec 2026 are already here.
        assertTrue("already ${check.base.alreadyThere}", check.base.alreadyThere >= 1)
        assertTrue("pairs ${check.pairs}", check.pairs.any { it.incoming == "Cable Fly" })
        for (dark in listOf(true, false)) {
            compose.runOnIdle { model.setOption(clean.core.LOOK_THEME_KEY, if (dark) "dark" else "light") }
            repeat(200) { if (model.look.value.dark == dark) return@repeat; Thread.sleep(50); compose.waitForIdle() }
            val tag = if (dark) "" else "-light"
            compose.onNodeWithTag("import check list").performScrollToIndex(0)
            shot("import-check$tag")
            compose.onNodeWithTag("import check list").performScrollToIndex(5)
            shot("import-check-exercises$tag")
            compose.onNodeWithTag("import check list").performScrollToIndex(21)
            shot("import-check-end$tag")
        }
    }

    @Test fun aSwitchAndImportWriteExactlyWhatThePageCounted() {
        launch()
        open(weighIns = false)
        compose.onNodeWithTag("import check list").performScrollToIndex(6)
        tap("exercise Treadmill")
        tap("use name Cable Fly")
        tap("import warmups")
        val chosen = count()
        assertTrue(chosen.rows.none { it.exerciseName == "Treadmill" || it.exerciseName == "Cable Fly" || it.setOrder == "W" })
        assertTrue(chosen.rows.any { it.exerciseName == "Bench Press (Barbell)" && it.date.startsWith("2026-12-03") }.not()) // the day is already here
        val before = model.workouts.value.size
        tap("import button")
        waitReal("written") { model.workouts.value.size == before + chosen.workouts }
        assertNull(model.importCheck)
        val rows = runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).rows(profileId) }
        assertEquals(2 + chosen.rows.size, rows.size)
        assertEquals(0, rows.count { it.exerciseName == "Treadmill" || it.exerciseName == "Cable Fly" || it.setOrder == "W" })
        assertTrue(rows.any { it.exerciseName == "Chest Fly (Cable)" })
    }

    @Test fun backClosesThePageAndImportsNothing() {
        launch()
        open()
        assertNotNull(model.importCheck)
        launched!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitReal("closed") { model.importCheck == null }
        settle()
        assertEquals(2, runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).rows(profileId) }.size)
        assertEquals(2, model.workouts.value.size)
    }

    @Test fun anAmbiguousFileAsksAndTheAnswerReadsItAgain() {
        launch()
        val csv = "Date,Exercise,Weight,Reps\n03/04/2026,Deadlift,100,5\n03/04/2026,Row,60,8\n05/06/2026,Deadlift,105,5\n07/08/2026,Row,62.5,8\n10/11/2026,Deadlift,110,3\n"
        open(csv, weighIns = false)
        val check = model.importCheck!!
        assertTrue(check.unitAsked)
        assertEquals("2026-04-03", check.base.rows.first().date.take(10))
        compose.onNodeWithTag("import check list").performScrollToIndex(5)
        compose.onNodeWithTag("import date question", useUnmergedTree = true).assertIsDisplayedOrExists()
        compose.onNodeWithText("Month first").performClick()
        waitReal("read again") { check.base.rows.first().date.take(10) == "2026-03-04" && !check.reading }
        assertEquals(clean.core.DateOrder.MONTH_FIRST, check.dateOrder)
        // The question stays, answered, with both readings of its sample.
        compose.onNodeWithTag("import date sample", useUnmergedTree = true).assertIsDisplayedOrExists()
        shot("import-check-ambiguous")
    }
}

private fun SemanticsNodeInteraction.assertIsDisplayedOrExists() { fetchSemanticsNode() }
