package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.decodeEras
import clean.core.prsOf
import clean.core.recordCount
import clean.core.shortNumber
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
 * Program PRs, stage A (2026-12-10), in the app: a split of two templates, a workout with program PRs (outlined badge), one with a PR that is both (combined
 * badge), History's count unchanged, the split switched off, the notice for leaving the order, the Settings switch and its search. Pictures go to
 * artifacts/program-prs/ (not committed). All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class ProgramPrsAppTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null
    private var profile = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val incline = "Incline Bench Press (Dumbbell)"
    private val pushdown = "Triceps Pushdown (Cable)"
    private val pulldown = "Lat Pulldown (Machine)"

    private fun at(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)
    private fun blocks(vararg names: String) = "[" + names.joinToString(",") { """{"exercise":"$it","sets":["","",""]}""" } + "]"

    /** A split of Push A and Pull A in the Current split folder (switch on), and three workouts: 60 days ago a loose one with a heavy incline, then Push A twice. */
    private fun launch(light: Boolean = false, splitOn: Boolean = true, programPrs: Boolean = true) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>()))
            profile = repo.createProfile("Invented Lifter")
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
            if (!programPrs) dao.put(Kv("program.prs", "off"))
            dao.put(TemplateEntity(profileId = profile, name = "Push A", blocks = blocks(bench, incline, pushdown), folder = CURRENT_SPLIT))
            dao.put(TemplateEntity(profileId = profile, name = "Pull A", blocks = blocks(pulldown), folder = CURRENT_SPLIT))
            dao.migratedSplit(profile, listOf("Push A", "Pull A"), current = splitOn)
            val rows = ArrayList<WorkoutRow>()
            fun row(n: Int, daysAgo: Long, name: String, exercise: String, kg: Double, reps: Int) =
                rows.add(WorkoutRow(n.toString(), at(daysAgo), name, "3600", exercise, "1", decimalText(kg), reps.toString(), "", "", "", "", ""))
            row(1, 60, "Quick", incline, 30.0, 10)
            row(2, 14, "Push A", bench, 60.0, 8); row(2, 14, "Push A", incline, 20.0, 10); row(2, 14, "Push A", pushdown, 30.0, 10)
            row(3, 7, "Push A", bench, 65.0, 8); row(3, 7, "Push A", incline, 22.0, 10); row(3, 7, "Push A", pushdown, 30.0, 10)
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 3 }
        // The program PRs are worked out off the main thread: wait for them (or, with them off, for the switch to be read).
        waitReal("program PRs worked out") { model.programPrsOn.value == programPrs && (model.programPrs.value.links.isNotEmpty() || !programPrs || !splitOn) }
    }

    private fun waitReal(what: String, ms: Long = 30_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_500); compose.waitForIdle() }
    private fun described(text: String) = compose.onAllNodes(hasContentDescription(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun frame(): Bitmap {
        val view = window!!
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        return bitmap
    }

    private fun save(name: String, b: Bitmap = frame()) {
        val dir = File("../artifacts/program-prs").also { it.mkdirs() }
        val image = java.awt.image.BufferedImage(b.width, b.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(b.width * b.height)
        b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
        image.setRGB(0, 0, b.width, b.height, pixels, 0, b.width)
        javax.imageio.ImageIO.write(image, "png", File(dir, "$name.png"))
    }

    private val newest get() = model.allWorkouts.value.last()

    private fun openNewest() {
        go { model.open(Screen.WorkoutDetail(newest.date)) }
        settle()
    }

    @Test fun aProgramPrIsOutlinedAndABothPrIsCombinedAndTheOverallCountIsUntouched() {
        launch()
        val date = newest.date
        val program = model.programPrs.value
        assertTrue("the newest workout followed Push A", program.links.getValue(date).follows)
        // Bench: every overall record kind is also a program one (combined); incline: program-only kinds (outlined); pushdown: matched only, nothing.
        val overall = prsOf(model.workouts.value, model.oneRm.value)
        val kinds = program.kinds.getValue(date)
        assertTrue(kinds[0].isNotEmpty() && kinds[0].all { it in overall.getValue(date)[0] })
        assertTrue(kinds[1].isNotEmpty() && kinds[1].none { it in overall.getValue(date)[1] })
        assertTrue(kinds[2].isEmpty())
        // The overall PRs the app shows are the ones core works out, with nothing of the program in them.
        assertEquals(overall, model.prs.value)
        assertEquals(recordCount(newest, overall.getValue(date)), recordCount(newest, model.prs.value.getValue(date)), 0.0)

        openNewest()
        assertTrue("a combined badge", described("also a program PR") > 0)
        assertTrue("an outlined badge", described(", program PR") > 0)
        save("workout-page-dark")

        // History: the card's gold count is the overall count; the program PRs that are no overall ones are one quiet outlined badge beside it.
        go { model.stack.clear(); model.openHistory() }
        settle()
        val extra = clean.core.programOnlyCount(newest, overall.getValue(date), kinds)
        assertTrue(extra > 0)
        assertTrue("History's program badge", described("${shortNumber(extra)} program PR") > 0)
        save("history-card-dark")
    }

    @Test fun inLightToo() {
        launch(light = true)
        openNewest()
        assertTrue(described("also a program PR") > 0)
        save("workout-page-light")
        go { model.stack.clear(); model.openHistory() }
        settle()
        save("history-card-light")
    }

    @Test fun switchingTheSplitRemovesTheExtraBadges() {
        launch()
        openNewest()
        assertTrue(described("program PR") > 0)
        go { model.setCurrentProgram(null) }
        waitReal("program PRs gone") { model.programPrs.value.kinds.isEmpty() }
        settle()
        assertEquals(0, described("program PR"))
        // The overall PRs are as they were.
        assertTrue(model.prs.value.getValue(newest.date).any { it.isNotEmpty() })
        go { model.stack.clear(); model.openHistory() }
        settle()
        assertEquals(0, described("program PR"))
        // Switched on again, they come back: nothing about them was stored.
        go { model.setCurrentProgram(model.programs.value.first { it.name == CURRENT_SPLIT }.id) }
        waitReal("program PRs back") { model.programPrs.value.kinds.isNotEmpty() }
    }

    @Test fun theSettingsSwitchOffHidesEverything() {
        launch(programPrs = false)
        assertTrue(model.programPrs.value.kinds.isEmpty() && model.programPrs.value.links.isEmpty())
        openNewest()
        assertEquals(0, described("program PR"))
        go { model.stack.clear(); model.openHistory() }
        settle()
        assertEquals(0, described("program PR"))
        // And no notice when the order is left.
        go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Push A" }) }
        go { model.moveExercise(0, 1) }
        compose.waitForIdle(); Thread.sleep(300); compose.waitForIdle()
        assertNull(model.notice)
        // The switch itself is there and on by default.
        assertTrue(searchSettings("program").any { it.title == "Program PRs" && it.page == PAGE_TRAINING })
        assertTrue(searchSettings("fair").any { it.title == "Program PRs" })
        assertTrue(searchSettings("split").any { it.title == "Program PRs" })
    }

    @Test fun reorderingAnExerciseSaysOffProgramOnceAndUndoPutsItBack() {
        launch()
        go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Push A" }) }
        val before = model.draft!!.blocks.map { it.exercise }
        // Leaving one out says nothing.
        go { model.blockChanged(2, model.draft!!.blocks[2], null) }
        compose.waitForIdle(); Thread.sleep(300); compose.waitForIdle()
        assertNull(model.notice)
        go { model.moveExercise(0, 1) }
        waitReal("the notice") { model.notice != null }
        assertEquals("Off program: this workout won't count toward Push A's program PRs.", model.notice!!.text)
        assertEquals("Undo", model.notice!!.action)
        // Once per workout: a second change that deviates says nothing more.
        go { model.notice = null; model.moveExercise(1, -1); model.moveExercise(0, 1) }
        compose.waitForIdle(); Thread.sleep(300); compose.waitForIdle()
        assertNull(model.notice)
        assertNotNull(before)
    }

    @Test fun theNoticeUndoRestoresTheOrder() {
        launch()
        go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Push A" }) }
        go { model.moveExercise(0, 1) }
        waitReal("the notice") { model.notice != null }
        go { model.notice!!.onAction!!() }
        assertEquals(listOf(bench, incline, pushdown), model.draft!!.blocks.map { it.exercise })
    }

    @Test fun aReplacementAlsoSaysIt() {
        launch()
        go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Push A" }) }
        go { model.blockChanged(1, model.draft!!.blocks[1], model.draft!!.blocks[1].copy(exercise = "Chest Fly (Cable)")) }
        waitReal("the notice") { model.notice != null }
        assertTrue(model.notice!!.text.startsWith("Off program"))
    }

    @Test fun aSetTickedInTheActiveWorkoutShowsTheOutlinedBadgeAndAFreshWorkoutIsQuiet() {
        launch()
        go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Push A" }) }
        // Incline 24 kg x 10: beats the slot's 22 x 10 but not the 30 x 10 of before the program, so a program PR only; bench 70 x 8 is both.
        go {
            val d = model.draft!!
            fun done(weight: String, reps: String) = DraftSet(SetType.NORMAL, weight, reps, true)
            model.putDraft(d.copy(blocks = d.blocks.mapIndexed { i, b ->
                when (i) {
                    0 -> b.copy(items = listOf(done("70", "8"), DraftSet()))
                    1 -> b.copy(items = listOf(done("24", "10"), DraftSet()))
                    else -> b
                }
            }))
        }
        settle()
        assertTrue("combined tick badge", described("also a program PR") > 0)
        assertTrue("outlined tick badge", described(", program PR") > 0)
        save("active-tick-dark")
    }

    @Test fun theEraIsWrittenWhenTheSplitChangesAndNothingElseIsStored() {
        launch()
        fun stored() = decodeEras(runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>())).dao.get("program.eras:$profile") })
        waitReal("the first era", 60_000) { stored().isNotEmpty() }
        assertEquals(setOf("Push A", "Pull A"), stored().last().templates.toSet())
        go { model.setCurrentProgram(null) }
        waitReal("the stop", 60_000) { stored().last().stopped }
        assertEquals(2, stored().size)
    }
}
