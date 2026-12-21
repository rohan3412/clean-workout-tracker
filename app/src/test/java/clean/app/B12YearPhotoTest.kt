package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.PhotoFiles
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.machinePhotoName
import clean.core.rowsFor
import clean.core.time.*
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B12 (MF-6, MF-9): "Best by year" on the PRs tab of an exercise page, and the machine photo on its Info tab. No real camera or picker: the model's
 * `setMachinePhoto` is what both of them call with a handle (here a file's path). All data invented.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h1000dp-xhdpi")
class B12YearPhotoTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val lift = "Leg Press (Machine)"
    private val thisYear = LocalDate.now().year

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null; PhotoFiles.scaleDown = { b, w, h -> Bitmap.createScaledBitmap(b, w, h, true) } }

    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(context))
            val profile = repo.createProfile("Invented Lifter")
            for ((k, v) in listOf("active" to profile.toString(), "welcome:$profile" to "done", "glass.reduce" to "on", "whatsnew.seen" to "1.1.0", "ui.motion" to "off", TOUR_SEEN to "yes")) repo.dao.put(Kv(k, v))
            val rows = ArrayList<clean.core.WorkoutRow>()
            // Last year heavier (a comeback), this year lighter.
            for ((i, y) in listOf(thisYear - 1 to 100.0, thisYear - 1 to 105.0, thisYear to 80.0, thisYear to 85.0).withIndex()) {
                val at = LocalDate(y.first, 3, 3 + i).atTime(18, 0).format(STRONG_DATE_FORMAT)
                rows += rowsFor(i + 1, at, "Day", 3600, listOf(NewBlock(lift, List(3) { NewSet(SetType.NORMAL, y.second, 8) })))
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(20_000) { model.loaded && model.workouts.value.size >= 4 }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
    }

    private fun open(tab: Int) { compose.runOnIdle { model.stack.clear(); model.open(Screen.ExerciseDetail(lift, tab = tab)) }; repeat(15) { compose.waitForIdle(); Thread.sleep(100) } }
    private fun until(done: () -> Boolean) { repeat(100) { if (!done()) { Thread.sleep(100); compose.waitForIdle() } }; assertTrue("waited 10 s", done()) }
    private fun tag(t: String) = compose.onAllNodes(hasTestTag(t), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun desc(start: String) = compose.onAllNodes(hasContentDescription(start, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun jpeg(name: String, w: Int = 300, h: Int = 400): String {
        val f = File(context.cacheDir, name)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).drawColor(0xFF3B5BA5.toInt())
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return f.path
    }
    private val profile get() = model.activeId.value!!
    private fun machineFile() = PhotoFiles.machine(context, profile, lift)

    @Test fun bestByYearShowsThisYearNextToAllTimeAndAnEarlierYearOnItsChip() {
        launch(); open(3)
        until { tag("year bests") }
        assertTrue("chips for this year and last", compose.onAllNodes(hasText("This year") and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().isNotEmpty())
        assertTrue("this year's heaviest set beside the all-time one", desc("Heaviest weight, $thisYear 85") && desc("all time 105"))
        compose.onAllNodes(hasText("${thisYear - 1}") and androidx.compose.ui.test.hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        assertTrue("last year's best on its chip", desc("Heaviest weight, ${thisYear - 1} 105"))
    }

    @Test fun aMachinePhotoIsFiledShownReplacedAndRemoved() {
        launch(); open(0)
        until { tag("machine photo add") }
        assertFalse(tag("machine photo"))
        go { model.setMachinePhoto(lift, jpeg("m1.jpg"), camera = false) }
        until { machineFile().isFile }
        assertEquals(machinePhotoName(lift), machineFile().name)
        assertTrue("it is in the photos folder, which a backup carries, and no progress photo", machineFile().path.replace('\\', '/').contains("/photos/$profile/") && PhotoFiles.list(context, profile).isEmpty())
        // The photo was filed through the model, not the page, so the page is left and entered again to read it (the same screen is not composed twice).
        open(1); open(0); until { tag("machine photo") }
        // Two flat blue pictures weigh about the same, so the replacement is told by its shape: portrait before, landscape after.
        fun shape() = android.graphics.BitmapFactory.Options().also { it.inJustDecodeBounds = true; machineFile().readBytes().let { b -> android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size, it) } }.let { it.outWidth to it.outHeight }
        assertTrue("the first photo is portrait: ${shape()}", shape().let { it.first < it.second })
        // On Windows a picture the page decoded stays locked until Robolectric's unclosed stream is collected (a phone has no such lock).
        open(1); System.gc(); Thread.sleep(500)
        go { model.setMachinePhoto(lift, jpeg("m2.jpg", 600, 200), camera = false) }
        until { shape().let { it.first > it.second } }
        open(0); until { tag("machine photo remove") }
        System.gc(); Thread.sleep(500) // as above: the page has decoded the new picture, which Windows keeps locked until then
        compose.onAllNodes(hasTestTag("machine photo remove"), useUnmergedTree = true).onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasText("Remove") and androidx.compose.ui.test.hasClickAction()).onLast().performClick()
        until { !machineFile().exists() }
    }

    @Test fun aPictureThatCannotBeReadOrScaledIsSkippedAndTheOldPhotoStays() {
        launch(); open(0)
        go { model.setMachinePhoto(lift, jpeg("ok.jpg"), camera = false) }
        until { machineFile().isFile }
        val before = machineFile().length()
        File(context.cacheDir, "bad.jpg").writeText("not a picture")
        go { model.setMachinePhoto(lift, File(context.cacheDir, "bad.jpg").path, camera = false) }
        until { model.message != null }
        assertEquals("That could not be read as a photo", model.message)
        PhotoFiles.scaleDown = { _, _, _ -> throw OutOfMemoryError("too big") }
        go { model.message = null; model.setMachinePhoto(lift, jpeg("big.jpg", 3000, 100), camera = false) }
        until { model.message != null }
        assertEquals(before, machineFile().length())
        assertFalse("no half-written file left", File(machineFile().parentFile, "incoming.tmp").exists())
    }

    private fun go(action: () -> Unit) = compose.runOnIdle(action)
}
