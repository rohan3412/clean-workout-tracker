package clean.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.app.ui.theme.CleanTheme
import clean.app.ui.theme.resolveLook
import clean.core.STRONG_DATE_FORMAT
import clean.core.WorkoutRow
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Audit round 9, small fixes (docs/audit-2026-12.md E-9, E-10, R-5, R-8, R-9, R-11, R-12, R-14, R-15, R-16, R-17, R-19) and the Settings move (Animations,
 * Transparency and Performance from Sound and feel to Look, under "Motion and performance"), 2026-12-10. All data invented.
 * Not covered here: E-10 (a hairline), R-9, R-11, R-12, R-14, R-15 (single-property changes on screens that need a running workout or a 27-letter library).
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class AuditRound9SmallFixesTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    /** Two bench workouts (4 and 2 days ago) for a profile called [name]. */
    private fun launch(name: String = "Invented Lifter") {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile(name)
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = (0 until 2).map { w -> WorkoutRow((w + 1).toString(), date(4L - w * 2L), "Push", "3600", bench, "1", "60", "5", "", "", "", "", "") }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 2 }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle() }
    private fun count(text: String, exact: Boolean = false) = compose.onAllNodesWithText(text, substring = !exact, useUnmergedTree = true).fetchSemanticsNodes().size
    private fun tagCount(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size
    private fun open(screen: Screen) { go { model.stack.clear(); model.open(screen) }; settle() }
    private fun textOf(node: SemanticsNode) = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
    private fun layoutOf(text: String): TextLayoutResult {
        val node = compose.onAllNodes(SemanticsMatcher("text $text") { textOf(it) == text }, useUnmergedTree = true).fetchSemanticsNodes().first()
        val out = ArrayList<TextLayoutResult>()
        compose.runOnIdle { node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out) }
        return out.first()
    }

    // ---- The Settings move

    @Test fun searchingPerformanceLandsOnLookAndSoundAndFeelKeepsOnlySoundAndHaptics() {
        val found = searchSettings("performance")
        assertEquals(PAGE_LOOK, found.first().page)
        assertEquals("Performance", found.first().title)
        for (title in listOf("Animations", "Reduce transparency", "Performance")) {
            assertEquals(title, listOf(PAGE_LOOK), SETTINGS_INDEX.filter { it.title == title }.map { it.page })
        }
        assertEquals(listOf("s-rest-end", "s-rest-sound", "ap-haptic"), settingsPageDef(PAGE_SOUND)!!.sections)
        assertEquals(listOf("Sounds", "Haptics"), settingsPageDef(PAGE_SOUND)!!.chips.map { it.label })
        val look = settingsPageDef(PAGE_LOOK)!!
        assertEquals(listOf("ap-motion", "ap-glass", "ap-performance"), look.sections.takeLast(3))
        assertTrue(look.chips.any { it.label == "Motion and performance" && it.keys == listOf("ap-motion", "ap-glass", "ap-performance") })
        // Every section a page lists has a place in the index (and the other way round).
        for (page in SETTINGS_PAGE_DEFS) for (key in page.sections) assertTrue("$key on ${page.id}", SETTINGS_INDEX.any { it.key == key && it.page == page.id })
    }

    @Test fun lookShowsMotionAndPerformance() {
        launch()
        go { model.stack.clear(); model.settingsPage = PAGE_LOOK; model.open(Screen.Settings) }; settle()
        waitReal("the chip") { count("Motion and performance", exact = true) > 0 }
    }

    @Test fun soundAndFeelNoLongerListsAnimationsTransparencyOrPerformance() {
        launch()
        go { model.stack.clear(); model.settingsPage = PAGE_SOUND; model.open(Screen.Settings) }; settle()
        waitReal("the sounds") { count("Rest sound") > 0 }
        // The last section of the page: nothing after Haptic ticks.
        compose.onAllNodes(androidx.compose.ui.test.hasScrollAction()).onFirst().performScrollToKey("ap-haptic"); settle()
        assertTrue("haptics stay", count("Haptic ticks") > 0)
        for (gone in listOf("Animations", "Reduce transparency", "Performance", "Motion and performance")) assertEquals(gone, 0, count(gone))
    }

    // ---- E-9, R-5, R-8

    @Test fun historySearchSaysWhichTagNarrowsItAndOffersTheWayOut() {
        launch()
        go { model.setWorkoutTag(model.workouts.value.first().date, "Deload") }
        waitReal("the tag") { model.workoutTags.value.isNotEmpty() }
        open(Screen.History)
        compose.onNodeWithContentDescription("Search history").performClick(); settle()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("zzzz"); settle()
        assertEquals(0, count("Nothing matches in"))
        // The chip narrows the list, and the empty search says so.
        compose.onAllNodesWithText("Deload", useUnmergedTree = true).onFirst().performClick(); settle()
        waitReal("the narrowed line") { count("Nothing matches in “Deload” workouts") > 0 }
        compose.onAllNodesWithText("Search all workouts", useUnmergedTree = true).onFirst().performClick(); settle()
        assertEquals(0, count("Nothing matches in"))
        assertTrue("still nothing, now said plainly", count("Nothing matches") > 0)
    }

    @Test fun aLeftOutGymKeepsItsStatusWhateverItsNameLength() {
        launch()
        val day = model.workouts.value.first().date
        for (gym in listOf("Home", "Basic-Fit Amsterdam")) {
            go { model.setWorkoutGym(day, gym); model.setGymLeftOut(gym, true) }
            try { waitReal("the gym out") { model.workoutGyms.value[day] == gym && gym in model.leftOutGyms.value } }
            catch (e: AssertionError) { throw AssertionError("$gym on $day: ${model.workoutGyms.value} out ${model.leftOutGyms.value}", e) }
            open(Screen.WorkoutDetail(day))
            waitReal("the status") { count("left out of stats") > 0 }
            assertFalse("not cut: $gym", layoutOf("·  left out of stats").isLineEllipsized(0))
            assertEquals(gym, 1, count(gym, exact = true))
        }
    }

    @Test fun profileInitialIsALetterOrThePersonIconNeverHalfAnEmoji() {
        launch("🦊 Fox")
        go { model.stack.clear(); model.tab = Tab.Profile }; settle()
        waitReal("the icon") { tagCount("profile-initial-icon") == 1 }
        assertEquals(0, tagCount("profile-initial"))
    }

    @Test fun profileInitialIsTheFirstLetterOfAPlainName() {
        launch("Ólafur")
        go { model.stack.clear(); model.tab = Tab.Profile }; settle()
        waitReal("the initial") { tagCount("profile-initial") == 1 }
        assertEquals("Ó", textOf(compose.onNode(hasTestTag("profile-initial"), useUnmergedTree = true).fetchSemanticsNode()))
        assertEquals(0, tagCount("profile-initial-icon"))
    }

    // ---- R-17, R-19 (plain functions)

    @Test fun aNameInASentenceIsIsolatedAndTheStoredNameIsUntouched() {
        val name = "ضغط البنش (بار)"
        val sentence = "${isolated(name)} added to ${isolated("Push")}"
        assertTrue(sentence.startsWith("⁨$name⁩"))
        assertEquals(name, sentence.substring(1, 1 + name.length))
    }

    @Test fun shareFileNamesKeepTheirExtensionAndStopAtEightyCharacters() {
        assertEquals("Push_2026-12-10.png", shareFileName("Push 2026-12-10.png"))
        val long = "x".repeat(260)
        val png = shareFileName("$long 2026-12-10.png")
        val json = shareFileName("$long.clean.json")
        assertEquals(80, png.length); assertTrue(png.endsWith(".png"))
        assertEquals(80, json.length); assertTrue(json.endsWith(".json"))
        assertEquals(80, shareFileName("y".repeat(300)).length)
    }
}

/** R-16: Home's date at a width where it cannot sit beside the steps puts the steps on the weekday line and stays whole on its one line. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h300dp-xhdpi")
class AuditRound9HomeHeaderTest {
    @get:Rule val compose = androidx.compose.ui.test.junit4.createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun theDateKeepsItsMonthAndTheStepsMoveUpWhenTheyDoNotFitBesideIt() {
        if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        compose.setContent {
            CleanTheme(resolveLook(), 1f) {
                Surface { Box(Modifier.width(250.dp)) { HomeHeader(LocalDate(2026, 9, 30), 12_345L) } }
            }
        }
        compose.waitForIdle()
        val texts = compose.onAllNodes(SemanticsMatcher("t") { it.config.contains(SemanticsProperties.Text) }, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { n -> n.config[SemanticsProperties.Text].map { it.text } }
        assertTrue("the date whole: $texts", texts.any { it.contains("30") && it.contains("September") })
        assertTrue("the steps on the weekday line: $texts", texts.any { it.contains("Wednesday") && it.contains("12,345 steps") })
        assertEquals("the steps once: $texts", 1, texts.count { it.contains("12,345") })
    }
}
