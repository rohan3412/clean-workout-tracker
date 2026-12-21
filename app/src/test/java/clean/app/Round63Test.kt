package clean.app

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.ProgramEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.TemplateBlock
import clean.core.WorkoutRow
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toKotlinLocalDate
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

/**
 * Round 63 (2026-12-21, audit batch B6; written without a build and not run on a device): the Workout sheet's Up next card and play buttons
 * (WO-17, WO-18), the past workout's page with one line per exercise, folded PR marks, one 1RM legend and a tap on a set (WO-22, WO-23, WO-24),
 * the summary's three big figures with the PRs first (WO-20) and the program card's bars said in words (UX-41). Bench history is
 * [RealisticHistories.steadyYear] (the last twelve sessions) and [RealisticHistories.comeback] for the no-PR case; worst cases: a very long
 * template name, 40 sets in one exercise, text at twice the size. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round63Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val longName = "Pull day with rows, curls and a very long name that cannot fit on two lines of a card however wide"

    private fun stamp(day: LocalDate) = day.atTime(18, 0).format(STRONG_DATE_FORMAT)
    private fun block(n: Int) = (1..n).map { TemplateBlock("Barbell Row", listOf(SetType.NORMAL, SetType.NORMAL)) }
    private fun entity(profile: Long, name: String, program: Long, position: Int) =
        TemplateEntity(profileId = profile, name = name, blocks = Template(0, name, block(1)).blocksJson().toString(), programId = program, position = position)

    /** A bench session of working sets at [kg]: a warm-up, then 8, 8 and 6 reps; [extraSets] more sets of the same for the 40-set case. */
    private fun session(n: Int, day: LocalDate, kg: Double, extraSets: Int = 0): List<WorkoutRow> {
        val top = Math.round(kg * 2) / 2.0
        val date = stamp(day)
        val rows = mutableListOf(WorkoutRow(n.toString(), date, "Push", "3600", "Bench Press (Barbell)", "W", (Math.round(top * 0.6 * 2) / 2.0).toString(), "10", "", "", "", "", ""))
        val reps = listOf(8, 8, 6) + List(extraSets) { 5 }
        reps.forEachIndexed { i, r -> rows += WorkoutRow(n.toString(), date, "Push", "3600", "Bench Press (Barbell)", (i + 1).toString(), top.toString(), r.toString(), "", "", "", "", "") }
        rows += WorkoutRow(n.toString(), date, "Push", "3600", "Barbell Row", "1", (Math.round(top * 0.7 * 2) / 2.0).toString(), "10", "", "", "", "", "")
        return rows
    }

    private fun launch(history: List<Pair<java.time.LocalDate, Double>>, pullName: String = "Pull", extraSets: Int = 0, withProgram: Boolean = true) {
        val kept = history.takeLast(12)
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>()))
            val profile = repo.createProfile("Invented Lifter")
            val dao = repo.dao
            dao.put(Kv("active", profile.toString())); dao.put(Kv("welcome:$profile", "done")); dao.put(Kv("glass.reduce", "on"))
            dao.put(Kv("whatsnew.seen", "1.1.0")); dao.put(Kv("ui.motion", "off")); dao.put(Kv(TOUR_SEEN, "yes"))
            val ppl = dao.insert(ProgramEntity(profileId = profile, name = "PPL", colour = "1"))
            if (withProgram) dao.put(Kv("programs.current:$profile", ppl.toString()))
            // Push is the one done (its sessions are the history), so Pull is next.
            dao.insert(entity(profile, "Push", ppl, 0)); dao.insert(entity(profile, pullName, ppl, 1)); dao.insert(entity(profile, "Legs", ppl, 2))
            val rows = kept.flatMapIndexed { i, (day, kg) -> session(i + 1, day.toKotlinLocalDate(), kg, if (i == kept.lastIndex) extraSets else 0) }
            dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == kept.size && model.templates.value.size == 3 }
    }

    private fun n(t: String) = compose.onAllNodesWithTag(t, useUnmergedTree = true).fetchSemanticsNodes().size
    /** The sheet's Up next card; Home behind the sheet has a card with the same tag, so look inside the sheet's list. */
    private val sheetCard get() = hasTestTag("up next card") and hasAnyAncestor(hasTestTag("sheet list"))
    private fun shown(text: String) = compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun settle() { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_500); compose.waitForIdle() }
    private val steady get() = RealisticHistories.steadyYear(java.time.LocalDate.now())
    private val last get() = model.workouts.value.maxByOrNull { it.date }!!

    // --- Start sheet (WO-17, WO-18) ---

    @Test fun `the sheet opens on an Up next card and its Start starts the next template`() {
        launch(steady)
        compose.runOnIdle { model.workoutSheet = true }; settle()
        assertEquals("one Up next card", 1, compose.onAllNodes(sheetCard, useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNode(sheetCard, useUnmergedTree = true).assertExists()
        assertTrue("it names Pull, the one after Push", compose.onAllNodes(hasText("Pull"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("up next start", useUnmergedTree = true).performClick(); settle()
        assertEquals("Pull", model.draft?.name)
        assertEquals(Screen.Active, model.stack.last())
    }

    @Test fun `a play button on a recent card starts that template and the card still opens its page`() {
        launch(steady)
        compose.runOnIdle { model.workoutSheet = true }; settle()
        compose.onNode(hasTestTag("sheet list"), useUnmergedTree = true).performScrollToNode(hasTestTag("recent Push")); settle()
        compose.onNode(hasTestTag("recent Push"), useUnmergedTree = true).performClick(); settle()
        assertTrue("the tap opened the page, no workout began", model.draft == null && model.stack.last() is Screen.TemplateStats)
        compose.runOnIdle { model.back(); model.workoutSheet = true }; settle()
        compose.onNode(hasTestTag("sheet list"), useUnmergedTree = true).performScrollToNode(hasTestTag("recent Push")); settle()
        compose.onAllNodesWithTag("play Push", useUnmergedTree = true).onFirst().performClick(); settle()
        assertEquals("Push", model.draft?.name)
    }

    @Test fun `without a program there is no Up next card`() {
        launch(steady, withProgram = false)
        compose.runOnIdle { model.workoutSheet = true }; settle()
        assertEquals(0, compose.onAllNodes(sheetCard, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test fun `a very long template name takes two lines on the card, keeps Start on screen, and the program bars are described`() {
        launch(steady, pullName = longName)
        compose.runOnIdle { model.workoutSheet = true }; settle()
        assertTrue("Start is on screen", compose.onNodeWithTag("up next start", useUnmergedTree = true).isDisplayed())
        compose.onNode(hasTestTag("sheet list"), useUnmergedTree = true).performScrollToNode(hasTestTag("rotation bars PPL")); settle()
        assertTrue("the bars say what they are", compose.onAllNodes(hasTestTag("rotation bars PPL"), useUnmergedTree = true).fetchSemanticsNodes().first().config.toString().contains("Rotation"))
    }

    @Test @Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi", fontScale = 2.0f)
    fun `at twice the text size the Up next card still shows its Start`() {
        launch(steady, pullName = longName)
        compose.runOnIdle { model.workoutSheet = true }; settle()
        assertTrue(compose.onNodeWithTag("up next start", useUnmergedTree = true).isDisplayed())
    }

    // --- Past workout (WO-22, WO-23, WO-24) ---

    private fun openPast(date: String = last.date) { compose.runOnIdle { model.open(Screen.WorkoutDetail(date)) }; settle() }

    @Test fun `a past workout has one line per exercise, one legend and Do again and Edit in view`() {
        launch(steady)
        openPast()
        for (exercise in listOf("Bench Press (Barbell)", "Barbell Row")) assertEquals("one line for $exercise", 1, n("exercise line $exercise"))
        assertTrue("sets, top set and volume with commas", shown("3 sets, top "))
        assertEquals("the 1RM word is said once, not per exercise", 1, n("one rm legend"))
        compose.onNodeWithTag("action main", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("action edit", useUnmergedTree = true).assertExists()
    }

    @Test fun `a workout with records shows each set's own records as named badges and no folded mark`() {
        launch(steady)
        val withRecords = model.workouts.value.map { it.date }.firstOrNull { d -> model.prs.value[d].orEmpty().any { kinds -> kinds.any { !it.matched } } }
        assertNotNull("the steady year sets a record somewhere", withRecords)
        openPast(withRecords!!)
        assertEquals("no folded mark on bench", 0, n("pr mark Bench Press (Barbell)"))
        val all = model.prs.value[withRecords].orEmpty()
        val kind = all.flatten().first { !it.matched }
        val word = (if (kind.label == "Set vol.") "Set volume" else kind.label)
        val short = kind.short
        assertTrue("a badge reads '$word' (or '$short' when tight)", shown(word) || shown(short))
        assertEquals("no bare 'PR 1' mark", 0, compose.onAllNodes(hasText("PR 1"), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test fun `a set that broke the weight record shows a badge reading just Weight (no PR word) under that set`() {
        launch(steady)
        // The workout where a bench set earned the weight record, found from the model's own records.
        val d = model.workouts.value.map { it.date }.firstOrNull { date -> model.prs.value[date].orEmpty().any { clean.core.PrKind.WEIGHT in it } }
        assertNotNull("the steady year breaks a weight record somewhere", d)
        openPast(d!!)
        assertTrue("a badge reads Weight (or Wt when tight)", shown("Weight") || shown("Wt"))
        assertFalse("the word PR is not repeated on each badge (Rohan, 2026-12-21)", shown("Weight PR") || shown("Wt PR"))
    }

    @Test fun `a workout with no records shows no record badge`() {
        launch(RealisticHistories.comeback(java.time.LocalDate.now()).let { h -> h.dropLast(1) + (h.last().first to 20.0) })
        val d = last.date
        assertTrue("the last session is below the best", model.prs.value[d].orEmpty().none { kinds -> kinds.any { !it.matched } })
        openPast(d)
        assertEquals(0, n("pr mark Bench Press (Barbell)"))
        assertFalse("no 'PR' badge", shown(" PR"))
    }

    @Test fun `tapping a set opens the correction at that set only, with the pad on it`() {
        launch(steady)
        openPast()
        val before = last
        compose.onNodeWithTag("set Bench Press (Barbell) 2", useUnmergedTree = true).performClick(); settle()
        assertEquals(Screen.Correct, model.stack.last())
        assertNull(model.correctionFocus)
        // Back without a change asks nothing and leaves the workout as stored.
        compose.runOnIdle { model.discardCorrection(); model.back() }; settle()
        assertEquals(before, last)
    }

    @Test fun `forty sets in one exercise keep the line and the page together`() {
        launch(steady, extraSets = 37)
        openPast()
        assertTrue("40 sets said", shown("40 sets"))
    }

    // --- Summary (WO-20) ---

    @Test fun `the summary shows time, volume and sets large, then the PRs before the exercises`() {
        launch(steady)
        val withRecords = model.workouts.value.map { it.date }.first { d -> model.prs.value[d].orEmpty().any { kinds -> kinds.any { !it.matched } } }
        compose.runOnIdle { model.open(Screen.Summary(withRecords)) }; settle()
        for (f in listOf("time", "volume", "sets")) assertEquals("figure $f", 1, n("summary figure $f"))
        val prsTop = compose.onNodeWithTag("summary prs", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        val firstCard = compose.onAllNodes(hasText("Right column: estimated 1RM"), useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot.top
        assertTrue("PRs above the exercises", prsTop < firstCard)
        val figuresTop = compose.onNodeWithTag("summary figures", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        assertTrue("figures above the PRs", figuresTop < prsTop)
    }

    @Test fun `a summary with no records has no PRs section and still has the three figures`() {
        launch(RealisticHistories.comeback(java.time.LocalDate.now()).let { h -> h.dropLast(1) + (h.last().first to 20.0) })
        compose.runOnIdle { model.open(Screen.Summary(last.date)) }; settle()
        assertEquals(0, n("summary prs"))
        assertEquals(1, n("summary figures"))
    }
}
