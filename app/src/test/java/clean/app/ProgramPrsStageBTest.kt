package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.EraEntry
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.encodeEras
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
 * Program PRs, stage B (2026-12-10), in the app: Previous from the same slot and its quiet fallback, the Program tile and page with a current and a past era, the
 * exercise chart's era line and its All / This program / This slot chips, and the switch off hiding it all. Pictures go to artifacts/program-prs/ (not committed).
 * All data invented: an old split ("Old Upper", 80 to 68 days ago, the last one swapped), the Current split (Push A, Pull A) from 14 days ago, a Push A with its
 * first two exercises swapped 4 days ago, and a loose "Quick" workout 2 days ago with a lighter bench.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class ProgramPrsStageBTest {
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

    private fun launch(light: Boolean = false, programPrs: Boolean = true, slot: Boolean = true) {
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
            dao.put(Kv(clean.core.LOOK_BLACK_KEY, if (light) "off" else "on"))
            dao.put(Kv(clean.core.LOOK_DONE_KEY, "1"))
            dao.put(Kv(clean.core.LOOK_ACCENT_KEY, "Cobalt"))
            dao.put(Kv(clean.core.LOOK_V2_KEY, "1"))
            dao.put(Kv("program.prs", if (programPrs) "on" else "off"))
            dao.put(Kv("program.slot", if (slot) "on" else "off"))
            dao.put(TemplateEntity(profileId = profile, name = "Push A", blocks = blocks(bench, incline, pushdown), folder = CURRENT_SPLIT))
            dao.put(TemplateEntity(profileId = profile, name = "Pull A", blocks = blocks(pulldown), folder = CURRENT_SPLIT))
            dao.put(TemplateEntity(profileId = profile, name = "Old Upper", blocks = blocks(bench, incline), folder = "Old"))
            dao.migratedSplit(profile, listOf("Push A", "Pull A"))
            // The old split ran from 90 to 30 days ago; the Current split took over 30 days ago (its era starts at its first workout, 14 days ago).
            dao.put(Kv("program.eras:$profile", encodeEras(listOf(
                EraEntry(LocalDate.now().minusDays(90).toString(), "Current split", listOf("Old Upper")),
                EraEntry(LocalDate.now().minusDays(30).toString(), "Current split", listOf("Push A", "Pull A")),
            ))))
            val rows = ArrayList<WorkoutRow>()
            fun row(n: Int, daysAgo: Long, name: String, exercise: String, kg: Double, reps: Int) =
                rows.add(WorkoutRow(n.toString(), at(daysAgo), name, "3600", exercise, "1", decimalText(kg), reps.toString(), "", "", "", "", ""))
            row(1, 80, "Old Upper", bench, 50.0, 8); row(1, 80, "Old Upper", incline, 18.0, 10)
            row(2, 74, "Old Upper", bench, 52.5, 8); row(2, 74, "Old Upper", incline, 20.0, 10)
            row(3, 68, "Old Upper", incline, 20.0, 10); row(3, 68, "Old Upper", bench, 55.0, 8)
            row(4, 20, "Quick", pulldown, 40.0, 10)
            row(5, 14, "Push A", bench, 60.0, 8); row(5, 14, "Push A", incline, 20.0, 10); row(5, 14, "Push A", pushdown, 30.0, 10)
            row(6, 7, "Push A", bench, 65.0, 8); row(6, 7, "Push A", incline, 22.0, 10); row(6, 7, "Push A", pushdown, 30.0, 10)
            row(7, 4, "Push A", incline, 22.0, 10); row(7, 4, "Push A", bench, 62.5, 8)
            row(8, 2, "Quick", bench, 40.0, 12)
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 8 }
        waitReal("program PRs worked out") {
            model.programPrsOn.value == programPrs && (if (programPrs) model.programPrs.value.links.isNotEmpty() && model.programEraList.value.size == 2 else model.programEraList.value.isEmpty())
        }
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
    private fun exactly(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().size
    private fun shown(text: String) = compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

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

    private fun texts(n: SemanticsNode): List<String> = (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) + n.children.flatMap(::texts)
    private fun screenTexts() = texts(compose.onRoot().fetchSemanticsNode())
    private fun tileNode(key: String) = compose.onAllNodes(hasTestTag("card:progress:stat:$key"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()

    private fun swipeUpOnce() {
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun startPush() { go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Push A" }) }; settle() }
    private fun startPull() { go { model.stack.clear(); model.start(model.templates.value.first { it.name == "Pull A" }) }; settle() }

    // --- Previous from the same slot ---

    @Test fun previousReadsTheSlotsLastTimeNotTheOverallLastTime() {
        launch()
        startPush()
        // The overall last bench was 40 x 12 two days ago in a loose workout; the slot's last time in the era is 65 x 8 (the swapped one 4 days ago does not count).
        assertTrue("the slot's last time", exactly("65 kg × 8") > 0)
        assertEquals("not the loose workout's: ${screenTexts()}", 0, exactly("40 kg × 12"))
        assertEquals("a slot with history has no fallback mark", 0, described("none yet in this slot"))
        save("previous-slot-dark")
        // Tapping the value fills the set as it always did.
        compose.onAllNodes(hasText("65 kg × 8"), useUnmergedTree = true)[0].performClick()
        settle()
        val set = model.draft!!.blocks[0].items.filterIsInstance<DraftSet>().first()
        assertEquals("65", set.weight)
        assertEquals("8", set.reps)
    }

    @Test fun aSlotWithNoHistoryFallsBackToTheOverallLastTimeWithAQuietMark() {
        launch()
        startPull()
        // Lat pulldown was done once, in a loose workout before the era: it is shown, marked, and the mark is in the words a screen reader gets.
        assertTrue(exactly("40 kg × 10") > 0)
        assertTrue("the fallback is named for a screen reader", described("last time in any workout, none yet in this slot") > 0)
        save("previous-fallback-dark")
    }

    @Test fun previousFromTheSlotHasItsOwnSwitchAndOffMeansTheOverallLastTime() {
        launch(slot = false)
        startPush()
        assertTrue(exactly("40 kg × 12") > 0)
        assertEquals(0, exactly("65 kg × 8"))
        assertEquals(0, described("none yet in this slot"))
        assertTrue(searchSettings("previous slot").any { it.title == "Previous from the same slot" && it.page == PAGE_TRAINING })
    }

    @Test fun aWorkoutThatLeftTheOrderReadsTheOverallLastTime() {
        launch()
        startPush()
        go { model.moveExercise(0, 1) }
        settle()
        assertTrue(exactly("40 kg × 12") > 0)
    }

    @Test fun previousInLightToo() {
        launch(light = true)
        startPush()
        assertTrue(exactly("65 kg × 8") > 0)
        save("previous-slot-light")
    }

    // --- The Program tile and page ---

    private fun openProgressTiles() {
        go { model.stack.clear(); model.tab = Tab.Progress }
        settle()
        repeat(5) { swipeUpOnce() }
    }

    @Test fun theProgramTileShowsTheRunningErasFigureAndOpensItsPage() {
        launch()
        assertEquals(2, model.programEraList.value.size)
        openProgressTiles()
        val tile = tileNode("program")
        assertNotNull("the Program tile", tile)
        val words = texts(tile!!).joinToString(" | ")
        assertTrue(words, words.contains("Program PRs") && words.contains("program PRs") && words.contains("Current split, since"))
        assertEquals("the figure is the running era's count", clean.core.shortNumber(model.programPrs.value.prCount), texts(tile).drop(1).first { it.firstOrNull()?.isDigit() == true })
        save("progress-tiles-dark")
        compose.onAllNodes(hasTestTag("card:progress:stat:program"), useUnmergedTree = true)[0].performTouchInput { click(Offset(8f, 8f)) }
        settle()
        assertEquals(Screen.ProgramEras, model.stack.lastOrNull())
        // Back retraces it.
        go { model.back() }
        settle()
        assertTrue(model.stack.isEmpty())
        assertNotNull(tileNode("program"))
    }

    @Test fun theProgramPageListsTheCurrentEraAndAPastOne() {
        launch()
        go { model.stack.clear(); model.open(Screen.ProgramEras) }
        waitReal("the figures") { model.pagesKept.contains(PROGRAM_ERAS_KEY) }
        settle()
        val now = screenTexts()
        // The current era first: since its first workout (14 days ago), 3 workouts of Push A, the swapped one off program.
        assertTrue(now.toString(), now.any { it.startsWith("Current split, since", ignoreCase = true) })
        assertTrue(now.toString(), now.any { it.contains("program PR") && it.contains("1 off-program workout") })
        assertTrue(now.toString(), "2 of 3" in now)
        assertTrue("a slot row", now.any { it == "1. $bench" })
        assertTrue("a slot's best set", "65 kg × 8" in now)
        assertTrue("the template", "Push A" in now)
        save("program-page-dark")
        // Tapping a slot's exercise opens its page.
        compose.onAllNodes(hasText("1. $bench"), useUnmergedTree = true)[0].performClick()
        settle()
        assertEquals(Screen.ExerciseDetail(bench), model.stack.lastOrNull())
        go { model.back() }
        settle()
        // The past era, further down: its dates, its workouts, how closely it was followed.
        repeat(3) { swipeUpOnce() }
        val past = screenTexts()
        assertTrue(past.toString(), past.any { it.startsWith("Current split, ", ignoreCase = true) && " to " in it.lowercase() })
        assertTrue(past.toString(), "2 of 3" in past)
        assertTrue(past.toString(), "Old Upper" in past)
        save("program-page-past-dark")
        // The figures the page worked out.
        val eras = model.programErasReady(model.workouts.value, model.eraEntries.value, model.programLive.value, model.templates.value, model.oneRm.value, model.bodyweights.value, model.settings.value, model.today.toString())!!.eras
        assertEquals(listOf(3, 3), eras.map { it.workouts })
        assertEquals(listOf(2, 2), eras.map { it.following })
        assertEquals(listOf(1, 1), eras.map { it.offProgram })
        assertTrue(eras[0].prCount > 0 && eras[1].prCount > 0)
    }

    @Test fun theProgramPageInLight() {
        launch(light = true)
        go { model.stack.clear(); model.open(Screen.ProgramEras) }
        waitReal("the figures") { model.pagesKept.contains(PROGRAM_ERAS_KEY) }
        settle()
        save("program-page-light")
        go { model.stack.clear(); model.tab = Tab.Progress }
        settle()
        repeat(5) { swipeUpOnce() }
        save("progress-tiles-light")
    }

    // --- Charts ---

    private fun openExercise(tab: Int) { go { model.stack.clear(); model.open(Screen.ExerciseDetail(bench, tab = tab)) }; settle() }
    private fun chip(label: String) { compose.onAllNodes(hasText(label), useUnmergedTree = true)[0].performClick(); settle() }

    /** The History tab's "Sessions" figure. */
    private fun sessionsShown(): Int {
        val t = screenTexts()
        return t.drop(t.indexOf("Sessions") + 1).first { it.toIntOrNull() != null }.toInt()
    }

    @Test fun theChartHasTheEraLineAndTheChipsOnlySelectWorkouts() {
        launch()
        openExercise(2)
        assertTrue("the chips", shown("All") > 0 && shown("This program") > 0 && shown("This slot") > 0)
        assertTrue("the era's line is named for a screen reader", described("the program began") > 0)
        save("chart-era-dark")
        openExercise(1)
        assertEquals(7, sessionsShown())
        chip("This program")
        assertEquals("the loose and old-split workouts are left out, the swapped Push A is in", 3, sessionsShown())
        chip("This slot")
        assertEquals("the swapped one did not follow Push A", 2, sessionsShown())
        // Nothing is stored by choosing, and the page's records are the same: the chip only selects.
        val bests = model.prs.value
        chip("This slot") // the chosen chip again: back to All
        assertEquals(7, sessionsShown())
        assertEquals(bests, model.prs.value)
        // The chip choice holds on the Charts tab too, and the line begins where the era does, so the program's own chart has none of it.
        chip("This program")
        compose.onAllNodes(hasText("Charts"), useUnmergedTree = true)[0].performClick()
        settle()
        assertEquals(0, described("the program began"))
        save("chart-this-program-dark")
    }

    @Test fun anExerciseWithSeveralSlotsGetsOneChipEach() {
        launch()
        go { model.stack.clear(); model.open(Screen.ExerciseDetail(incline, tab = 1)) }
        settle()
        assertTrue(shown("This slot") > 0)
        // An exercise that is in no template of the program has no chips.
        go { model.stack.clear(); model.open(Screen.ExerciseDetail("Squat (Barbell)", tab = 1)) }
        settle()
        assertEquals(0, shown("This program"))
    }

    @Test fun theChartInLight() {
        launch(light = true)
        openExercise(2)
        save("chart-era-light")
    }

    // --- The switch off ---

    @Test fun withTheSwitchOffNoneOfItShows() {
        launch(programPrs = false)
        assertTrue(model.programEraList.value.isEmpty())
        openProgressTiles()
        assertNull(tileNode("program"))
        assertTrue("the other tiles are there", tileNode("bests") != null)
        openExercise(1)
        assertEquals(0, shown("This program"))
        openExercise(2)
        assertEquals(0, described("the program began"))
        startPush()
        assertTrue("Previous is the overall last time, unmarked", exactly("40 kg × 12") > 0)
        assertEquals(0, described("none yet in this slot"))
        assertFalse(model.programSlotOn.value && model.programPrsOn.value)
    }
}
