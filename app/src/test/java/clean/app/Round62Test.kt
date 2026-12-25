package clean.app

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 62 (2026-12-21, sheet 15b variant B; not run on a device): the past workout's page and the template's page end in one bar with one labelled
 * action and three icons. Share answers "Shared" in its own place and goes back; Delete asks in the same row and deletes on the second tap only.
 * All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round62Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun date(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).atTime(18, 0).format(STRONG_DATE_FORMAT)

    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = listOf(2L, 5L).mapIndexed { i, ago -> WorkoutRow((i + 1).toString(), date(ago), "Push", "3600", "Bench Press (Barbell)", "1", "50", "10", "", "", "", "", "") }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 2 }
    }

    /** A wait on something the model writes in the background: the real clock has to run between looks (as Stage3bTest.until does). */
    private fun untilModel(ms: Long = 10_000, test: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!test()) { if (System.currentTimeMillis() > end) throw AssertionError("timed out"); compose.waitForIdle(); Thread.sleep(40) }
    }

    private fun tag(t: String) = compose.onAllNodesWithTag(t, useUnmergedTree = true).fetchSemanticsNodes().size

    @Test fun `a past workout's page has Do again and three icons in the bar, and the menu keeps the rest`() {
        launch()
        val day = model.workouts.value.first().date
        compose.runOnIdle { model.open(Screen.WorkoutDetail(day)) }
        compose.waitUntil(10_000) { tag("action bar") == 1 }
        compose.onNodeWithTag("action main", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Do again", useUnmergedTree = true).assertExists()
        for (label in listOf("Edit", "Share", "Delete")) compose.onNodeWithContentDescription(label, useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Workout options").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasText("Save as template")).fetchSemanticsNodes().isNotEmpty() }
        for (kept in listOf("Save as template", "Share as a template file", "Copy as text", "Every workout of this name")) compose.onNodeWithText(kept).assertExists()
        for (gone in listOf("Do this workout again", "Edit", "Delete")) assertEquals("$gone left the menu", 0, compose.onAllNodes(androidx.compose.ui.test.hasText(gone)).fetchSemanticsNodes().size)
    }

    @Test fun `Share on a past workout opens the share sheet`() {
        launch()
        compose.runOnIdle { model.open(Screen.WorkoutDetail(model.workouts.value.first().date)) }
        compose.waitUntil(10_000) { tag("action share") == 1 }
        compose.onNodeWithTag("action share", useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasText("Share picture")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun `Delete on a past workout asks in the row and deletes only on the second tap`() {
        launch()
        val day = model.workouts.value.first().date
        compose.runOnIdle { model.open(Screen.WorkoutDetail(day)) }
        compose.waitUntil(10_000) { tag("action delete") == 1 }
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { tag("action confirm") == 1 }
        compose.onNodeWithText("Delete workout?", useUnmergedTree = true).assertExists()
        assertTrue("one tap deletes nothing", model.workouts.value.any { it.date == day })
        compose.onNodeWithTag("action cancel", useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { tag("action main") == 1 }
        assertTrue("Cancel deletes nothing", model.workouts.value.any { it.date == day })
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { tag("action confirm") == 1 }
        compose.onNodeWithTag("action confirm", useUnmergedTree = true).performClick()
        untilModel { model.workouts.value.none { it.date == day } }
    }

    @Test fun `a template's page has Start and three icons in the bar, and Delete deletes on the second tap only`() {
        launch()
        compose.runOnIdle { model.saveAsTemplate(model.workouts.value.first()) }
        untilModel { model.templates.value.size == 1 }
        val id = model.templates.value.first().id
        compose.runOnIdle { model.open(Screen.TemplateStats(id)) }
        compose.waitUntil(10_000) { tag("action bar") == 1 }
        compose.onNodeWithText("Start", useUnmergedTree = true).assertExists()
        for (label in listOf("Edit", "Share", "Delete")) compose.onNodeWithContentDescription(label, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { tag("action confirm") == 1 }
        assertEquals("one tap deletes nothing", 1, model.templates.value.size)
        compose.onNodeWithTag("action confirm", useUnmergedTree = true).performClick()
        untilModel { model.templates.value.isEmpty() }
    }
}

/** The bar on its own: Share says "Shared" in place and goes back, with motion off and on; Delete asks first. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round62ActionBarTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private var deleted = 0
    private var tick by mutableStateOf(0)

    private fun host(motion: Boolean) {
        deleted = 0; tick = 0
        compose.setContent {
            CleanTheme(resolveLook(), 1f) {
                CompositionLocalProvider(clean.app.platform.LocalPlatform provides (androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>() as CleanApplication).platform, LocalMotion provides motion) {
                    Surface { Column { ActionBar("Do again", {}, {}, {}, tick, { deleted++ }, "Delete workout?") } }
                }
            }
        }
    }

    private fun n(t: String) = compose.onAllNodesWithTag(t, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun sharedComesAndGoes(motion: Boolean) {
        host(motion)
        assertEquals(1, n("action share")); assertEquals(0, n("action shared"))
        compose.runOnIdle { tick++ }
        compose.waitUntil(5_000) { n("action shared") == 1 }
        assertEquals("Share's icon is replaced, not added to", 0, n("action share"))
        compose.onNodeWithText("Shared", useUnmergedTree = true).assertExists()
        compose.mainClock.advanceTimeBy(SHARED_FLASH_MILLIS + 500)
        compose.waitUntil(5_000) { n("action share") == 1 }
        assertEquals(0, n("action shared"))
    }

    @Test fun `Share says Shared in its own place and goes back, motion off`() = sharedComesAndGoes(false)
    @Test fun `Share says Shared in its own place and goes back, motion on`() = sharedComesAndGoes(true)

    @Test fun `Delete asks in the row and deletes only on the second tap`() {
        host(false)
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        assertEquals(1, n("action confirm"))
        assertEquals("the labelled action gave way to the question", 0, n("action main"))
        assertEquals(0, deleted)
        compose.onNodeWithTag("action cancel", useUnmergedTree = true).performClick()
        assertEquals(0, deleted); assertEquals(1, n("action main"))
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("action confirm", useUnmergedTree = true).performClick()
        assertEquals(1, deleted)
    }
}
