package clean.app

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.test.up
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.app.platform.LocalPlatform
import clean.app.platform.Platform
import clean.app.ui.theme.CleanTheme
import clean.app.ui.theme.resolveLook
import kotlinx.coroutines.runBlocking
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
import java.io.File

/**
 * Audit round 11, the iPhone's own conventions (docs/audit-2026-12.md P-2, P-3, P-4, P-6, P-7, P-12, P-13): each is behind `Platform.apple`. The tests give the app a platform that
 * says it is an iPhone (and the real one, which does not) and look at what is drawn, saving pictures of both to `artifacts/round11/` (untracked). P-11 (the status-bar tap) is
 * iOS-only code and is checked by compiling and by CI.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class AuditRound11IosConventionsTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    /** The real platform, or the same one claiming to be an iPhone. */
    private fun platform(apple: Boolean): Platform {
        val real = (app as CleanApplication).platform
        return if (!apple) real else object : Platform by real { override val apple: Boolean get() = true }
    }

    private fun name(apple: Boolean) = if (apple) "ios" else "android"

    private fun save(file: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("../artifacts/round11").apply { mkdirs() }.let { dir -> File(dir, "$file.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    /** A dialog is a window of its own: its root is the last one. */
    private fun saveDialog(file: String) {
        compose.waitForIdle()
        val view = (compose.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest).view
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File("../artifacts/round11").apply { mkdirs() }.let { dir -> File(dir, "$file.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    private fun host(apple: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        val platform = platform(apple)
        if (!Formats.ready) Formats.platform = platform
        compose.setContent {
            CleanTheme(resolveLook(), 1f) {
                CompositionLocalProvider(LocalPlatform provides platform, LocalMotion provides false) { Surface(Modifier.fillMaxSize()) { content() } }
            }
        }
    }

    private fun tagged(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true)
    private val density get() = compose.activity.resources.displayMetrics.density
    private fun SemanticsNodeInteraction.bounds() = fetchSemanticsNode().boundsInRoot

    // ---- P-3: the bar

    private fun backBar(apple: Boolean) {
        var backs = 0
        host(apple) { Column { BackBar("Exercise history", { backs++ }); Text("The page", Modifier.padding(16.dp)) } }
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals("Back is still a button named Back", 1, backs)
        val back = compose.onNodeWithContentDescription("Back").bounds()
        assertTrue("the Back button is the 40 dp icon button (48 dp to touch) as before: ${back.width / density} x ${back.height / density}", back.width >= 40f * density - 1f && back.height >= 40f * density - 1f)
        val title = compose.onNodeWithText("Exercise history", useUnmergedTree = true).bounds()
        val window = compose.onAllNodes(isRoot()).onFirst().fetchSemanticsNode().boundsInRoot
        if (apple) assertEquals("the title is centred", window.center.x, title.center.x, 3f * density)
        else assertTrue("the title starts left of the middle: $title", title.left < window.width / 4f)
        save("backbar-${name(apple)}")
    }

    @Test fun androidBackBarIsLeftAlignedWithAnArrow() = backBar(false)
    @Test fun iosBackBarIsCentredWithAChevron() = backBar(true)

    // ---- P-7: the alert

    private fun confirm(apple: Boolean) {
        var deleted = 0
        host(apple) { Confirm("Delete workout?", "This removes it from history and from the export. You can undo it for a few seconds.", "Delete", { deleted++ }, danger = true) { } }
        compose.waitForIdle()
        val cancel = compose.onNodeWithText("Cancel").bounds()
        val delete = compose.onNodeWithText("Delete").bounds()
        val title = compose.onNodeWithText("Delete workout?").bounds()
        if (apple) {
            assertEquals("one alert", 1, tagged("ios alert").fetchSemanticsNodes().size)
            val alert = tagged("ios alert").onFirst().bounds()
            assertEquals("both buttons are in one row", cancel.center.y, delete.center.y, 1f)
            assertTrue("Cancel leads", cancel.right <= delete.left)
            assertEquals("Cancel is the centre of the left half", alert.left + alert.width / 4f, cancel.center.x, 2f * density)
            assertEquals("the action is the centre of the right half", alert.left + alert.width * 3f / 4f, delete.center.x, 2f * density)
            assertEquals("the title is centred", alert.center.x, title.center.x, 2f * density)
            val row = tagged("ios alert buttons").onFirst().bounds()
            assertEquals("the row is 44 dp high plus its hairline", 44f * density, row.height, 2f)
        } else {
            assertEquals("Android's alert is as it was", 0, tagged("ios alert").fetchSemanticsNodes().size)
            assertTrue("Android's buttons are one under the other's side, the title starts at the left", title.left < delete.left)
            assertTrue("Cancel is left of the action", cancel.right <= delete.left)
        }
        saveDialog("confirm-${name(apple)}")
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deleted)
    }

    @Test fun androidConfirmIsAsItWas() = confirm(false)
    @Test fun iosConfirmIsOneRowOfTwoEqualCellsUnderAHairline() = confirm(true)

    // ---- P-12: the switch

    private fun switches(apple: Boolean) {
        host(apple) {
            var sound by remember { mutableStateOf(false) }
            Column {
                SettingsSwitch("Sound", sound, { sound = it })
                SettingsSwitch("Haptic ticks", true, { })
                SettingsSwitch("Out of reach", false, { }, enabled = false)
            }
        }
        val count = tagged("ios switch").fetchSemanticsNodes().size
        if (apple) {
            assertEquals(3, count)
            val b = tagged("ios switch").onFirst().bounds()
            assertEquals("51 dp wide", 51f * density, b.width, 1f)
            assertEquals("31 dp high", 31f * density, b.height, 1f)
        } else assertEquals("Android keeps Material's switch", 0, count)
        compose.onAllNodes(isToggleable()).onFirst().assertIsOff()
        compose.onNodeWithText("Sound").performClick()
        compose.onAllNodes(isToggleable()).onFirst().assertIsOn()
        save("switches-${name(apple)}")
    }

    @Test fun androidSwitchIsMaterials() = switches(false)
    @Test fun iosSwitchIs51By31AndTheRowStillToggles() = switches(true)

    // ---- P-13: the text field

    private fun fields(apple: Boolean) {
        var name = ""
        var height = ""
        host(apple) {
            var typed by remember { mutableStateOf("") }
            var cm by remember { mutableStateOf("") }
            Column(Modifier.padding(16.dp)) {
                CleanTextField(typed, { typed = it; name = it }, Modifier.testTag("name field"), label = { Text("Name") }, singleLine = true)
                CleanTextField(cm, { cm = it; height = it }, Modifier.testTag("height field"), label = { Text("Height (cm)") }, placeholder = { Text("180") }, singleLine = true, isError = true, supportingText = { Text("Enter a number") })
            }
        }
        compose.onNodeWithTag("name field").performTextInput("Rohan")
        compose.onNodeWithTag("height field").performTextInput("181")
        assertEquals("what is typed arrives", "Rohan", name)
        assertEquals("181", height)
        val boxes = tagged("ios field").fetchSemanticsNodes().size
        if (apple) {
            assertEquals(2, boxes)
            val label = compose.onNodeWithText("Name", useUnmergedTree = true).bounds()
            val input = tagged("ios field").onFirst().bounds()
            assertTrue("the label is above the filled box: $label $input", label.bottom <= input.top)
        } else assertEquals("Android keeps the outlined field", 0, boxes)
        save("fields-${name(apple)}")
    }

    @Test fun androidTextFieldIsTheOutlinedOne() = fields(false)
    @Test fun iosTextFieldHasTheLabelAboveAFilledBox() = fields(true)

    // ---- P-2, P-4, P-6: the whole app

    private fun root(apple: Boolean): AppModel {
        runBlocking {
            val repo = Repo(CleanDb.open(app))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("weekpill:$id", clean.core.weekStart(java.time.LocalDate.now().let { kotlinx.datetime.LocalDate(it.year, it.monthValue, it.dayOfMonth) }).toString()))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("ui.motion", "on"))
        }
        val platform = platform(apple)
        val model = androidx.lifecycle.ViewModelProvider(
            compose.activity,
            androidx.lifecycle.viewmodel.viewModelFactory { initializer { AppModel(platform, SavedStateHandle()) } },
        )[AppModel::class.java]
        compose.setContent { CleanRoot(model, platform, phoneStill = false) }
        var waited = 0
        while (!model.loaded && waited < 600) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(100); waited++ }
        assertTrue("the model loaded", model.loaded)
        compose.runOnIdle { model.onStarted() }
        compose.waitForIdle()
        return model
    }

    private val dispatcher get() = compose.activity.onBackPressedDispatcher
    private val edge = BackEventCompat.EDGE_LEFT

    @Test fun androidKeepsBackToHomeOnATabAndIosDoesNot() = backHome(false)
    @Test fun iosLeavesTheEdgeSwipeOnATabToThePager() = backHome(true)

    private fun backHome(apple: Boolean) {
        val model = root(apple)
        compose.runOnIdle { model.tab = Tab.Exercises }
        compose.waitForIdle()
        assertEquals("Back from a tab other than Home is taken by the app only on Android", !apple, compose.runOnIdle { dispatcher.hasEnabledCallbacks() })
        compose.runOnIdle { model.tab = Tab.Home; model.workoutSheet = true }
        compose.waitForIdle()
        assertTrue("the Workout sheet's own Back stays on both", compose.runOnIdle { dispatcher.hasEnabledCallbacks() })
        compose.runOnIdle { model.workoutSheet = false; model.open(Screen.Settings) }
        compose.waitForIdle()
        assertTrue("a page over the tabs has Back on both", compose.runOnIdle { dispatcher.hasEnabledCallbacks() })
    }

    @Test fun androidBackSwipeShrinksThePage() = swipe(false)
    @Test fun iosBackSwipeSlidesThePageWithTheFingerAndOffToTheRight() = swipe(true)

    private fun swipe(apple: Boolean) {
        val model = root(apple)
        // The Settings home (a Settings sub-page has a Back of its own that takes the gesture first).
        compose.runOnIdle { model.open(Screen.Settings) }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        save("page-settings-${name(apple)}")
        val width = compose.onNodeWithTag("page:Settings", useUnmergedTree = true).bounds().width
        compose.runOnUiThread { dispatcher.dispatchOnBackStarted(BackEventCompat(0f, 1000f, 0f, edge)) }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(32)
        compose.runOnUiThread { dispatcher.dispatchOnBackProgressed(BackEventCompat(100f, 1000f, 0.5f, edge)) }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(48)
        save("swipe-half-${name(apple)}")
        val half = compose.onNodeWithTag("page:Settings", useUnmergedTree = true).bounds()
        println("R11 DEBUG stack=${model.stack} callbacks=${compose.runOnIdle { dispatcher.hasEnabledCallbacks() }} moving=${MorphProbe.moving} scale=${MorphProbe.backScale} half=$half")
        if (apple) {
            assertEquals("the page is at half the width, not scaled: $half", width / 2f, half.left, 2f)
            assertEquals("the page keeps its size (half of it is off the window)", width / 2f, half.width, 2f)
        } else {
            assertTrue("Android's page shrinks: $half", half.width < width - 1f && half.left < width / 4f)
        }
        if (apple) {
            // Let go: the page finishes its slide off to the right before the page is closed.
            compose.mainClock.autoAdvance = false
            compose.runOnUiThread { dispatcher.dispatchOnBackProgressed(BackEventCompat(160f, 1000f, 0.8f, edge)) }
            compose.mainClock.advanceTimeBy(32)
            val lefts = mutableListOf<Float>()
            compose.runOnUiThread { dispatcher.onBackPressed() }
            var t = 0
            while (model.stack.isNotEmpty() && t < 2000) {
                compose.mainClock.advanceTimeBy(16); t += 16
                if (model.stack.isNotEmpty()) lefts += compose.onNodeWithTag("page:Settings", useUnmergedTree = true).bounds().left
            }
            assertTrue("the slide ran (${lefts.size} frames) before the page closed", lefts.size >= 5)
            assertTrue("it only moves right: $lefts", lefts.zipWithNext().all { (a, b) -> b >= a - 0.5f })
            assertTrue("it has left the screen when the page closes: ${lefts.last()} of $width", lefts.last() >= width - 2f)
            compose.mainClock.advanceTimeBy(3000)
            compose.mainClock.autoAdvance = true
            assertTrue("and the page is closed", model.stack.isEmpty())
        }
    }

    @Test fun androidSettingsPageWithSwitches() = soundPage(false)
    @Test fun iosSettingsPageWithSwitches() = soundPage(true)

    private fun soundPage(apple: Boolean) {
        val model = root(apple)
        compose.runOnIdle { model.settingsPage = PAGE_SOUND; model.open(Screen.Settings) }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        assertEquals("the switches of the page are the platform's", apple, tagged("ios switch").fetchSemanticsNodes().isNotEmpty())
        save("page-sound-${name(apple)}")
    }

    @Test fun theHighlightIndicationTintsAClickableAtOnceAndFadesAfter() {
        host(true) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalIndication provides HighlightIndication(androidx.compose.ui.graphics.Color.White)) {
                androidx.compose.foundation.layout.Box(Modifier.testTag("pad").padding(20.dp).androidx_size().androidx_clickable())
            }
        }
        val view = compose.activity.window.decorView
        fun grab(): IntArray = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
            .let { b -> IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) } }
        compose.waitForIdle()
        val before = grab()
        compose.onNodeWithTag("pad").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(100); compose.waitForIdle()
        val during = grab()
        val at = compose.onNodeWithTag("pad").bounds()
        val i = (at.center.y.toInt()) * view.width + at.center.x.toInt()
        assertTrue("the pad is lighter while pressed: ${before[i].toUInt().toString(16)} -> ${during[i].toUInt().toString(16)}", (during[i] and 255) > (before[i] and 255))
        compose.onNodeWithTag("pad").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(400); compose.waitForIdle()
        assertEquals("and it has faded away", before[i], grab()[i])
    }

    @Test fun iosPressShowsAHighlightAtOnce() {
        val model = root(true)
        compose.runOnIdle { model.open(Screen.Settings) }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        val row = compose.onAllNodes(androidx.compose.ui.test.hasClickAction() and androidx.compose.ui.test.hasText("Look")).onFirst()
        val at = row.bounds()
        val view = compose.activity.window.decorView
        fun grab(): IntArray = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
            .let { b -> IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) } }
        val before = grab()
        row.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        val during = grab()
        save("press-ios")
        val w = view.width
        var changed = 0
        var total = 0
        for (y in at.top.toInt() + 2 until at.bottom.toInt() - 2) for (x in at.left.toInt() + 2 until at.right.toInt() - 2) {
            total++
            if (before[y * w + x] != during[y * w + x]) changed++
        }
        assertTrue("a press tints the row's own bounds at once: $changed of $total pixels changed", total > 0 && changed * 2 > total)
        row.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
    }
}

private fun Modifier.androidx_size() = this.then(Modifier.size(100.dp))
private fun Modifier.androidx_clickable(): Modifier = this.then(Modifier.clickable { })
