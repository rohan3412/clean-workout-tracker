package clean.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.CleanTheme
import clean.app.ui.theme.resolveLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The touches of 2026-12-25 (Touches.kt, ActionBar.kt, RestBar): what a hold, a double tap and each performance tier do. Not run on a device. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class TouchesTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val did = mutableListOf<String>()

    private fun n(t: String) = compose.onAllNodesWithTag(t, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun bar(tier: Performance = Performance.Full, motion: Boolean = true) = compose.setContent {
        CleanTheme(resolveLook(), 1f) {
            CompositionLocalProvider(clean.app.platform.LocalPlatform provides (androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>() as CleanApplication).platform, LocalMotion provides motion, LocalPerformance provides tier) {
                Surface { Column(Modifier.padding(top = 300.dp)) { ActionBar("Do again", { did += "main" }, { did += "edit" }, { did += "share" }, 0, { did += "delete" }, "Delete workout?") } }
            }
        }
    }

    /** Holds the capsule at [from] and slides to [to] (icons 0 to 2, null for well above the bar), checking the name shown there, then lets go. */
    private fun holdAndSlide(from: Int, to: Int?, name: String?) {
        fun x(i: Int) = (24 + 48 * i).toFloat()
        val capsule = compose.onNodeWithTag("action capsule", useUnmergedTree = true)
        capsule.performTouchInput { down(Offset(x(from), 24f)); advanceEventTime(700); moveBy(Offset(1f, 0f)) }
        compose.waitForIdle()
        capsule.performTouchInput { moveTo(if (to == null) Offset(x(from), -120f) else Offset(x(to), 24f)) }
        compose.waitForIdle()
        if (name == null) assertEquals("no name off the capsule", 0, n("action name")) else compose.onNodeWithText(name, useUnmergedTree = true).assertExists()
        capsule.performTouchInput { up() }
        compose.waitForIdle()
        assertEquals("the name goes with the finger", 0, n("action name"))
    }

    @Test fun `a hold names the icon, sliding goes to the next and letting go does it once`() { bar(); holdAndSlide(0, 1, "Share"); assertEquals(listOf("share"), did) }
    @Test fun `letting go off the capsule does nothing`() { bar(); holdAndSlide(0, null, null); assertEquals(emptyList<String>(), did) }
    @Test fun `sliding to the bin only asks`() { bar(); holdAndSlide(0, 2, "Delete"); assertEquals(emptyList<String>(), did); assertEquals(1, n("action confirm")) }
    @Test fun `a plain tap still does its own thing, once`() { bar(); compose.onNodeWithTag("action edit", useUnmergedTree = true).performClick(); assertEquals(listOf("edit"), did) }

    @Test fun `a double tap on the bin never deletes`() {
        bar()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithTag("action confirm", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals("the second Delete answers only once the question is all there", emptyList<String>(), did)
        compose.onNodeWithTag("action confirm", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(100)
        assertEquals(listOf("delete"), did)
    }

    @Test fun `in Light the question is there at once`() {
        bar(Performance.Light)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("action delete", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(48)
        assertEquals("no growing", 0, n("action main")); assertEquals(1, n("action confirm"))
    }

    // ---- Opening ----

    private var open by mutableStateOf(false)
    private fun opening(tier: Performance) = compose.setContent {
        CompositionLocalProvider(clean.app.platform.LocalPlatform provides (androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>() as CleanApplication).platform, LocalMotion provides true, LocalPerformance provides tier) {
            Box { Opening(open, Modifier.testTag("box").height(48.dp)) { on, _ -> Text(if (on) "A long word here" else "+") } }
        }
    }
    private fun width() = compose.onNodeWithTag("box").getUnclippedBoundsInRoot().let { (it.right - it.left).value }

    @Test fun `it widens little by little, in Light at once`() {
        opening(Performance.Full)
        val shut = width()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { open = true }
        val seen = List(30) { compose.mainClock.advanceTimeByFrame(); width() }
        assertTrue("never narrower on the way: $seen", seen.zipWithNext().all { (a, b) -> b >= a - 0.6f })
        assertTrue("in between on the way: $seen", seen.any { it > shut + 4 && it < seen.last() - 4 })
    }
    @Test fun `in Light it opens in one frame`() {
        opening(Performance.Light)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { open = true }
        val seen = List(12) { compose.mainClock.advanceTimeByFrame(); width() }.distinct()
        assertTrue("two widths, shut and open: $seen", seen.size <= 2)
    }

    // ---- The tiers and the calendar's ring ----

    @Test fun `only Full draws lights`() = assertEquals(listOf(true, false, false), Performance.entries.map { it.lights })

    @Test fun `the ring starts and ends with the calendar at rest, and passes every near week once`() {
        for (w in 0..30) for (d in 0..6) for (p in listOf(0f, 1f)) assertEquals(0f, rippleAt(p, w, d), 0f)
        for (w in 0 until RIPPLE_WEEKS - 1) assertTrue("week $w is lit", (1..99).maxOf { rippleAt(it / 100f, w, 0) } > 0f)
        assertTrue("fading outward", (1..99).maxOf { rippleAt(it / 100f, 2, 0) } > (1..99).maxOf { rippleAt(it / 100f, 12, 0) })
        for (w in RIPPLE_WEEKS..40) for (i in 0..100) assertEquals(0f, rippleAt(i / 100f, w, 0), 0f)
        for (w in 0..16) for (d in 0..6) assertTrue("nothing left at the end", rippleAt(0.999f, w, d) < 0.02f)
    }

    // ---- +15 into the clock ----

    @Test fun `plus 15 changes the rest on the tap, and ends as the clock at rest`() {
        val now = System.currentTimeMillis()
        var kept by mutableStateOf(longArrayOf(now + 42_500, 90))
        val added = mutableListOf<Int>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CleanTheme(resolveLook(), 1f) { CompositionLocalProvider(clean.app.platform.LocalPlatform provides (androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>() as CleanApplication).platform, LocalMotion provides true) {
                RestBar(kept, null, true, { added += it; kept = longArrayOf(kept[0] + it * 1000L, kept[1]) }, {}, {}, {})
            } }
        }
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("+15 s").performClick()
        assertEquals("at once", listOf(15), added)
        compose.mainClock.advanceTimeBy(96)
        assertEquals("+15 on its way", 1, compose.onAllNodes(hasText("+15")).fetchSemanticsNodes().size)
        compose.mainClock.advanceTimeBy(1200)
        assertEquals("and gone", 0, compose.onAllNodes(hasText("+15")).fetchSemanticsNodes().size)
    }
}
