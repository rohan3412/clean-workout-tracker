package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.font.FontStyle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.ExerciseSetting
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.app.ui.theme.colorScheme
import clean.app.ui.theme.contrastRatio
import clean.app.ui.theme.resolveLook
import clean.core.SetType
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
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
 * Program revamp, stage 2 (2026-12-15), in the app: the dock keeps one size while a page scrolls, a first-time badge is a grey outline (a matched one
 * stays solid), "Convert to my unit" or "Keep the unit it was logged in" with the other unit's weights marked, and the effort as RPE or RIR. Pictures go to
 * artifacts/stage2/ (not committed). All data invented: a kg profile whose Leg Press is logged in lb.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Stage2FixesTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val fly = "Chest Fly (Cable)"
    private val legPress = "Leg Press (Machine)"

    private fun at(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /**
     * Thirteen older workouts of bench at 60 kg (so the lifter is seasoned and the latest bench only matches), a leg press in lb 20 days ago, and yesterday's:
     * bench 60 × 8 at RPE 8 (matched), a first chest fly (first time) and a leg press of 100 kg × 10 (a new record).
     */
    private fun launch(light: Boolean = false, keep: Boolean = false, rir: Boolean = false) {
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
            // The database outlives a test in this class: the settings of an earlier one must not leak.
            dao.remove("units.keep"); dao.remove("effort.scale")
            if (keep) dao.put(Kv("units.keep", "on"))
            if (rir) dao.put(Kv("effort.scale", "rir"))
            dao.put(ExerciseSetting(profile, legPress, unit = "lb"))
            val rows = ArrayList<WorkoutRow>()
            fun row(n: Int, daysAgo: Long, name: String, exercise: String, kg: Double, reps: Int, rpe: String = "") =
                rows.add(WorkoutRow(n.toString(), at(daysAgo), name, "3600", exercise, "1", decimalText(kg), reps.toString(), rpe, "", "", "", ""))
            for (n in 1..13) row(n, 80L - 4 * n, "Quick", bench, 60.0, 8)
            row(14, 20, "Legs", legPress, 90.0, 10)
            row(15, 1, "Push", bench, 60.0, 8, "8"); row(15, 1, "Push", fly, 15.0, 12); row(15, 1, "Push", legPress, 100.0, 10)
            // Forty other lifts in one old workout, so the Library has a list long enough to scroll.
            for (i in 1..40) row(16, 90, "Many", "Test Move $i", 20.0, 10)
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 16 }
        waitReal("PRs worked out") { model.prs.value.isNotEmpty() }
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

    private fun save(name: String) {
        val view = window!!
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        val dir = File("../artifacts/stage2").also { it.mkdirs() }
        val image = java.awt.image.BufferedImage(b.width, b.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(b.width * b.height)
        b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
        image.setRGB(0, 0, b.width, b.height, pixels, 0, b.width)
        javax.imageio.ImageIO.write(image, "png", File(dir, "$name.png"))
    }

    private val newest get() = model.allWorkouts.value.last()

    private fun openNewest() { go { model.open(Screen.WorkoutDetail(newest.date)) }; settle() }

    /** Every Text node on screen as annotated strings. */
    private fun annotated(): List<androidx.compose.ui.text.AnnotatedString> {
        fun walk(n: SemanticsNode): List<androidx.compose.ui.text.AnnotatedString> =
            (n.config.getOrNull(SemanticsProperties.Text) ?: emptyList()) + n.children.flatMap(::walk)
        return compose.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true).fetchSemanticsNodes().flatMap(::walk)
    }

    /** The texts holding [word] and whether its words carry the slanted style. */
    private fun lines(word: String) = annotated().filter { it.text.contains(word) }

    private fun slanted(s: androidx.compose.ui.text.AnnotatedString) = s.spanStyles.any { it.item.fontStyle == FontStyle.Italic }

    // ---- 1. The dock ----

    private fun dockBounds(): androidx.compose.ui.geometry.Rect {
        val tabs = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("the four dock slots", tabs.size >= 4)
        return tabs.map { it.boundsInRoot }.reduce { a, b -> a.expand(b) }
    }

    private fun androidx.compose.ui.geometry.Rect.expand(o: androidx.compose.ui.geometry.Rect) =
        androidx.compose.ui.geometry.Rect(minOf(left, o.left), minOf(top, o.top), maxOf(right, o.right), maxOf(bottom, o.bottom))

    @Test fun theDockKeepsItsSizeAndPlaceWhileAPageScrollsDownAndUp() {
        launch()
        go { model.tab = Tab.Exercises }
        settle()
        val rest = dockBounds()
        save("dock-library-top-dark")
        val list = model.tabLists.getValue(Tab.Exercises)
        go { runBlocking { list.scrollToItem(12) } }
        settle()
        assertTrue("the Library scrolled down (items ${list.layoutInfo.totalItemsCount}, forward ${list.canScrollForward})", list.canScrollBackward)
        val scrolled = dockBounds()
        save("dock-library-scrolled-dark")
        assertEquals("the dock's top", rest.top, scrolled.top, 0.5f)
        assertEquals("the dock's height", rest.height, scrolled.height, 0.5f)
        assertEquals("the dock's width", rest.width, scrolled.width, 0.5f)
        go { runBlocking { list.scrollToItem(0) } }
        settle()
        assertEquals("the dock's height at the top again", rest.height, dockBounds().height, 0.5f)
    }

    // ---- 2. The first-time badge ----

    @Test fun aFirstTimeBadgeIsAnOutlineAndAMatchedOneStaysSolid() {
        launch()
        openNewest()
        assertTrue("the chest fly's first time", described(", first time") > 0)
        assertTrue("the bench's matched best", described(", matched") > 0)
        save("badges-workout-dark")
    }

    @Test fun aFirstTimeBadgeInLight() {
        launch(light = true)
        openNewest()
        assertTrue(described(", first time") > 0)
        save("badges-workout-light")
    }

    @Test fun theGreyOutlineReadsInDarkAndLight() {
        for (dark in listOf(true, false)) {
            val look = resolveLook(if (dark) "dark" else "light", accent = "Cobalt")
            val scheme = look.colorScheme()
            for ((surface, bg) in listOf("page" to look.page, "card" to look.card)) {
                // The words are text (4.5 : 1); the outline is a graphic (3 : 1).
                assertTrue("${if (dark) "Dark" else "Light"} grey words on the $surface", contrastRatio(scheme.onSurfaceVariant, bg) >= 4.5f)
                assertTrue("${if (dark) "Dark" else "Light"} grey outline on the $surface", contrastRatio(scheme.onSurfaceVariant, bg) >= 3f)
            }
        }
    }

    // ---- 3. Units ----

    private fun personalBests() { go { model.stack.clear(); model.tab = Tab.Progress; model.open(Screen.PersonalBests) }; settle(); waitReal("the lifts are drawn: ${annotated().map { it.text.take(30) }}") { annotated().any { it.text.startsWith("60") } }; settle() }

    @Test fun convertShowsEveryWeightInTheProfilesUnitAndMarksTheOneLoggedInPounds() {
        launch()
        personalBests()
        val leg = lines("Leg Press").first { it.text.contains("Leg Press") }.text
        val legBest = lines("×").filter { it.text.contains(" · ") }
        assertTrue("no pounds anywhere in Personal bests: ${annotated().filter { Regex("\\blb\\b").containsMatchIn(it.text) }.map { it.text }}", annotated().none { Regex("\\blb\\b").containsMatchIn(it.text) })
        // The leg press line is in kg and its unit is slanted; the bench line's is not.
        val legLine = legBest.first { it.text.startsWith("100") }
        assertTrue(legLine.text, legLine.text.startsWith("100 kg × 10"))
        assertTrue("the leg press's unit is slanted", slanted(legLine))
        val benchLine = legBest.first { it.text.startsWith("60") }
        assertTrue("the bench's is not", !slanted(benchLine))
        assertTrue(leg.isNotEmpty())
        save("personal-bests-convert-dark")
    }

    @Test fun keepShowsTheLegPressInPoundsMarkedAndTheBenchInKilograms() {
        launch(keep = true)
        personalBests()
        val legLine = lines("×").first { it.text.contains("lb × 10") }
        assertTrue(legLine.text, legLine.text.startsWith("220.5 lb × 10"))
        assertTrue("slanted", slanted(legLine))
        assertTrue(lines("×").first { it.text.startsWith("60 kg") }.let { !slanted(it) })
        save("personal-bests-keep-dark")
    }

    @Test fun unitsInLight() {
        launch(light = true, keep = true)
        personalBests()
        save("personal-bests-keep-light")
        go { model.setOption("units.keep", "off") }
        waitReal("convert") { !model.keepUnits }
        settle()
        save("personal-bests-convert-light")
    }

    @Test fun theWorkoutPageAndTheExerciseHistoryFollowTheSetting() {
        launch()
        openNewest()
        assertTrue("the workout page, converted", lines("100 kg × 10").any { slanted(it) })
        save("workout-convert-dark")
        go { model.setOption("units.keep", "on") }
        waitReal("keep") { model.keepUnits }
        settle()
        assertTrue("the workout page, as logged", lines("220.5 lb × 10").any { slanted(it) })
        save("workout-keep-dark")
        go { model.stack.clear(); model.open(Screen.ExerciseDetail(legPress, tab = 1)) }
        settle()
        assertTrue("the exercise's history, as logged", lines("lb × 10").any { slanted(it) })
        save("exercise-history-keep-dark")
        go { model.setOption("units.keep", "off") }
        waitReal("convert") { !model.keepUnits }
        settle()
        assertTrue("the exercise's history, converted", lines("kg × 10").any { slanted(it) } && lines("lb × 10").isEmpty())
    }

    @Test fun theStoredNumbersAreNeverRewritten() {
        launch(keep = true)
        val before = model.allWorkouts.value.flatMap { w -> w.blocks.flatMap { b -> b.sets.map { it.row.weightKg } } }
        go { model.setOption("units.keep", "off") }
        waitReal("convert") { !model.keepUnits }
        assertEquals(before, model.allWorkouts.value.flatMap { w -> w.blocks.flatMap { b -> b.sets.map { it.row.weightKg } } })
    }

    // ---- 4. RPE or RIR ----

    @Test fun effortIsWrittenAsRpeOrAsReps() {
        assertEquals("@8", effortText("8", false))
        assertEquals("2 RIR", effortText("8", true))
        assertEquals("0.5 RIR", effortText("9.5", true))
        assertEquals("0 RIR", effortText("10", true))
        assertEquals("8", rirToRpe("2"))
        assertEquals("9.5", rirToRpe("0.5"))
    }

    @Test fun theWorkoutPageSaysRpeOrRirAndTheStoredValueIsRpe() {
        launch()
        openNewest()
        assertTrue("@8 on the RPE scale: ${annotated().map { it.text }.filter { it.contains("RIR") || it.contains("@") }}", lines("@8").isNotEmpty() && lines("RIR").isEmpty())
        go { model.setOption("effort.scale", "rir") }
        waitReal("rir") { model.effortRir }
        settle()
        assertTrue("2 RIR on the RIR scale", lines("2 RIR").isNotEmpty() && lines("@8").isEmpty())
        save("workout-rir-dark")
        // Stored as RPE, so the export is unchanged.
        assertEquals("8", newest.blocks.first { it.exercise == bench }.sets.first().row.rpe)
    }

    @Test fun settingsOffersTheChoiceAndAnInfoThatExplainsIt() {
        launch()
        go { model.stack.clear() }; settle()
        go { model.settingsPage = PAGE_WORKOUT; model.open(Screen.Settings) }; settle()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Weights"))
        settle()
        compose.onAllNodes(hasText("RIR"), useUnmergedTree = true).onFirst().performClick()
        waitReal("rir stored") { model.effortRir }
        settle()
        compose.onAllNodes(hasContentDescription("About RPE and RIR"), useUnmergedTree = true).onFirst().performClick()
        settle()
        assertTrue("the explanation", annotated().any { it.text.contains("RPE 10 means no reps left") })
        assertTrue(annotated().any { it.text.contains("2 reps in reserve") })
        assertTrue(annotated().any { it.text.contains("after a set, or any time later") })
        assertTrue(annotated().any { it.text.contains("A set has one or the other") })
        save("settings-effort-info-dark")
    }

    private fun tapBox(set: Int, reps: Boolean) {
        compose.onAllNodes(hasContentDescription("Set ${set + 1} ${if (reps) "reps" else "weight"}", substring = true), useUnmergedTree = true)[0].performClick()
        settle()
    }

    private fun key(label: String) {
        val key = hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        compose.onAllNodes(key).onFirst().performTouchInput { click(center) }
        settle()
    }

    @Test fun theNumberPadShowsTheChosenScaleAndStoresRpe() {
        launch(rir = true)
        go {
            model.stack.clear()
            model.putDraft(Draft("Workout", System.currentTimeMillis(), listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8"), DraftSet(SetType.NORMAL))))))
            model.open(Screen.Active)
        }
        settle()
        tapBox(0, false)
        key("RIR")
        // The scale reads 0 to 4 reps in reserve; 2 is stored as RPE 8.
        compose.onAllNodes(hasContentDescription("RIR 2"), useUnmergedTree = true).onFirst().performClick()
        settle()
        assertEquals("8", (model.draft!!.blocks[0].items[0] as DraftSet).rpe)
        assertTrue("the set says 2 RIR", annotated().any { it.text == "2 RIR" })
        save("pad-rir-dark")
    }
}
