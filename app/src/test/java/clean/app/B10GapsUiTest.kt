package clean.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.TemplateEntity
import clean.app.data.open
import kotlinx.coroutines.runBlocking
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

/** B10's leftovers on screen (2026-12-21): Recently deleted lists templates and restores one; Settings, Backup has the switches; "Restore a backup" lists the folder. Hand-written data. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class B10GapsUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var rohan = 0L
    private var sam = 0L
    private var upper = 0L

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null; AutoBackup.openFolder = { c, tree -> DocumentFile.fromTreeUri(c, android.net.Uri.parse(tree)) } }

    private fun launch(folder: File? = null) {
        CleanDb.close()
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            rohan = repo.createProfile("Rohan"); sam = repo.createProfile("Sam")
            upper = repo.dao.insert(TemplateEntity(0, rohan, "Upper body", "[]"))
            repo.dao.put(Kv("active", rohan.toString()))
            for (id in listOf(rohan, sam)) repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0")); repo.dao.put(Kv("ui.motion", "off"))
            if (folder != null) repo.dao.put(Kv(AutoBackupKeys.FOLDER, "content://fake/tree"))
        }
        if (folder != null) AutoBackup.openFolder = { _, _ -> DocumentFile.fromFile(folder) }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded && model.profile.value?.id == rohan }
    }

    private fun until(what: String, ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(25); compose.waitForIdle() }
        check(ok()) { "never: $what" }
    }
    private fun count(tag: String) = compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    @Test fun `a deleted template shows on the Recently deleted page and Restore puts it back`() {
        launch()
        compose.runOnUiThread { model.deleteTemplate(upper) }
        until("the template is gone") { runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.templatesNow(rohan) }.isEmpty() }
        compose.runOnUiThread { model.open(Screen.RecentlyDeleted) }
        until("its row") { count("deleted template $upper") == 1 }
        compose.onNode(hasTestTag("restore template $upper")).performClick()
        until("back in the templates") { runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.templatesNow(rohan) }.map { it.name } == listOf("Upper body") }
        until("its row leaves the page") { count("deleted template $upper") == 0 }
    }

    @Test fun `Undo after deleting a template leaves nothing waiting in Recently deleted`() {
        launch()
        compose.runOnUiThread { model.deleteTemplate(upper) }
        until("the Undo is offered") { model.undoUntil > 0 }
        compose.runOnUiThread { model.takeBack() }
        until("the template is back") { runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).dao.templatesNow(rohan) }.size == 1 }
        assertEquals(0, runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext())).recentlyDeletedTemplates(rohan) }.size)
    }

    @Test fun `the switches for photos and for each profile are stored where the backup reads them`() {
        val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "b10-gaps-ui-" + System.nanoTime()).apply { mkdirs() }
        launch(dir)
        compose.runOnUiThread { model.setOption(AutoBackupKeys.PHOTOS, "off"); model.setOption(AutoBackupKeys.LEAVE, sam.toString()) }
        until("stored") { model.options.value[AutoBackupKeys.PHOTOS] == "off" && model.options.value[AutoBackupKeys.LEAVE] == sam.toString() }
        assertTrue(Backup.Omit.read(ApplicationProvider.getApplicationContext()).let { !it.photos && it.profiles == setOf(sam) })
    }
}
