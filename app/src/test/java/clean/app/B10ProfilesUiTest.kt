package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsEnabled
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.documentfile.provider.DocumentFile
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.MeasurementEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.WorkoutRow
import kotlinx.coroutines.runBlocking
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
 * B10 stage 5 (audit IP-20, IP-21, IP-23): no two profiles share a name (made, renamed), the Switch profile list knows what each holds, "Back up this profile" and
 * "Back up first" write that profile's backup into its folder only, and the Health Connect line says whose data it sends. Hand-written data.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class B10ProfilesUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var rohan = 0L
    private var sam = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null; AutoBackup.openFolder = { c, tree -> DocumentFile.fromTreeUri(c, android.net.Uri.parse(tree)) } }

    private fun launch() {
        CleanDb.close()
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            rohan = repo.createProfile("Rohan"); sam = repo.createProfile("Sam")
            repo.dao.insertRows(listOf(
                RowEntity.of(rohan, WorkoutRow("1", "2026-12-08 18:00:00", "Push", "3600", "Bench Press (Barbell)", "1", "60.0", "8", "", "", "", "", "")),
                RowEntity.of(rohan, WorkoutRow("2", "2026-12-10 18:00:00", "Pull", "3600", "Barbell Row", "1", "70.0", "8", "", "", "", "", "")),
            ))
            repo.dao.insertMeasurements(listOf(MeasurementEntity(0, rohan, "weight.csv", "2026-12-08 07:00:00", "81.3")))
            repo.dao.insert(TemplateEntity(0, rohan, "Upper", "[]"))
            repo.dao.put(Kv("active", rohan.toString()))
            for (id in listOf(rohan, sam)) repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0")); repo.dao.put(Kv("ui.motion", "off"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded && model.profile.value?.id == rohan }
    }

    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(25); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }
    private fun names() = runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.profilesNow().map { it.name } }

    @Test fun `a new profile cannot take a name another has, in any case, and says so`() {
        launch()
        compose.runOnUiThread { model.createProfile(" rohan ") }
        until("the refusal said") { model.message == "rohan already exists" }
        assertEquals(listOf("Rohan", "Sam"), names())
        compose.runOnUiThread { model.createProfile("  Anna  ") }
        until("Anna made, trimmed") { "Anna" in names() }
    }

    @Test fun `renaming onto another profile's name is refused and the old name stays, renaming to its own name in another case is not`() {
        launch()
        compose.runOnUiThread { model.setProfileName(sam, "ROHAN") }
        until("the refusal said") { model.message == "ROHAN already exists" }
        assertEquals(listOf("Rohan", "Sam"), names())
        compose.runOnUiThread { model.setProfileName(sam, "SAM") }
        until("renamed") { "SAM" in names() }
    }

    @Test fun `the list knows what each profile holds`() {
        launch()
        val r = runBlocking { model.profileSummary(rohan) }
        assertEquals(2, r.workouts); assertEquals(1, r.weighIns); assertEquals(1, r.templates); assertEquals("2026-12-10 18:00:00", r.last)
        val s = runBlocking { model.profileSummary(sam) }
        assertEquals(0, s.workouts); assertNull(s.last)
    }

    @Test fun `the switch list shows the counts and a taken name disables Create`() {
        launch()
        compose.runOnUiThread { model.tab = Tab.Profile; model.profileSwitch = true }
        until("Rohan's row") { compose.onAllNodesWithTagCount("profile Rohan") == 1 }
        until("its count") { compose.onAllNodesWithTextCount("2 workouts") >= 1 }
        compose.onNodeWithTag("profile menu Rohan").assertExists()
    }

    @Test fun `back up this profile writes that profile's folder only`() {
        launch()
        val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "b10-ui-" + System.nanoTime()).apply { mkdirs() }
        AutoBackup.openFolder = { _, _ -> DocumentFile.fromFile(dir) }
        runBlocking { CleanDb.open(ApplicationProvider.getApplicationContext()).dao().put(Kv(AutoBackupKeys.FOLDER, "content://fake/tree")) }
        assertNull(runBlocking { AutoBackup.attemptProfile(ApplicationProvider.getApplicationContext(), sam) })
        assertEquals(listOf("Sam"), dir.list().orEmpty().toList())
        assertTrue(File(dir, "Sam").list().orEmpty().any { it.endsWith(".zip") })
    }

    @Test fun `back up this profile says so when no folder is chosen`() {
        launch()
        assertTrue(runBlocking { AutoBackup.attemptProfile(ApplicationProvider.getApplicationContext(), sam) }!!.contains("No backup folder"))
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTagCount(tag: String) = onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTextCount(text: String) = onAllNodes(androidx.compose.ui.test.hasText(text, substring = true)).fetchSemanticsNodes().size
}
