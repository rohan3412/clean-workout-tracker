package clean.app

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import clean.app.ui.theme.resolveLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Round 58 (Home's scroll): the frosted cards' blur of the background is made once, and Home's list moves past its ends instead of stretching.
 * Pictures are drawn in software here; how it looks and how fast it scrolls is checked on the emulator (build-log).
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class Round58Test {
    private fun pixels(image: ImageBitmap) = IntArray(image.width * image.height).also { image.readPixels(it, 0, 0, image.width, image.height) }

    private fun render(w: Int, h: Int, backdrop: Backdrop, density: Float): IntArray {
        val image = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) { backdrop.draw(this, density) }
        return pixels(image)
    }

    private fun mean(px: IntArray, shift: Int) = px.sumOf { (it shr shift) and 0xFF }.toDouble() / px.size

    @Test fun theStillFrostIsAQuarterTheSizeOpaqueAndKeepsTheBackgroundsColour() {
        for (dark in listOf(true, false)) Paper.warm(dark)
        for (mode in listOf("dark", "light")) {
            val look = resolveLook(mode, accent = "Teal")
            for (spec in BACKGROUNDS) {
                val backdrop = Backdrop(spec, look, look.page, if (spec.photo) STAND_IN_PHOTO else null)
                val still = stillFrost(backdrop, 400, 840, 1f)!!
                assertEquals(100, still.width)
                assertEquals(210, still.height)
                val px = pixels(still)
                assertTrue("${spec.id} $mode: opaque", px.all { (it ushr 24) == 0xFF })
                // A blur moves no colour in or out: the picture's average is the page's (drawn at full size), within a few levels.
                val page = render(400, 840, backdrop, 1f)
                for (shift in listOf(16, 8, 0)) {
                    val d = abs(mean(px, shift) - mean(page, shift))
                    assertTrue("${spec.id} $mode: channel $shift moved by $d", d < 6.0)
                }
            }
        }
    }

    @Test fun theStillFrostIsSmoothNoHardEdgeSurvivesTheBlur() {
        val look = resolveLook("dark", accent = "Graphite")
        for (spec in BACKGROUNDS.filter { it.pattern != null }) {
            val still = stillFrost(Backdrop(spec, look, look.page), 400, 840, 2.625f)!!
            val px = pixels(still)
            var worst = 0
            for (y in 0 until still.height) for (x in 1 until still.width) {
                val a = px[y * still.width + x]
                val b = px[y * still.width + x - 1]
                worst = maxOf(worst, abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)), abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)), abs((a and 0xFF) - (b and 0xFF)))
            }
            assertTrue("${spec.id}: neighbours differ by $worst", worst <= 6)
        }
    }

    @Test fun theBlurIsHazesWidthAtEveryDensity() {
        // Haze's 22 dp, as Android draws it (sigma 0.577 x radius + 1 in full pixels), a quarter the size: at 2.625 that is a sigma of 8.6, a box of 8.
        assertEquals(8, frostRadius(2.625f))
        assertTrue(frostRadius(1f) in 2..4)
        assertTrue(frostRadius(4f) > frostRadius(2.625f))
    }

    @Test fun homesListIsPulledPastEitherEndAndAMoveBackTakesThePullAwayFirst() {
        val state = LazyListState()
        var ticks = 0
        val pull = PullDown(100f)
        val c = pull.connection(state, motion = true) { ticks++ }
        // A short list: it can scroll neither way, so a drag up is all pull, at half the finger's travel.
        assertEquals(Offset(0f, -80f), c.onPostScroll(Offset.Zero, Offset(0f, -80f), NestedScrollSource.UserInput))
        assertEquals(-40f, pull.raw, 0f)
        assertTrue("drawn up, less than pulled", pull.shown < 0f && pull.shown > -40f)
        // Back down: the pull goes first, and no further than it was.
        assertEquals(Offset(0f, 30f), c.onPreScroll(Offset(0f, 30f), NestedScrollSource.UserInput))
        assertEquals(-10f, pull.raw, 0f)
        assertEquals(Offset(0f, 10f), c.onPreScroll(Offset(0f, 50f), NestedScrollSource.UserInput))
        assertEquals(0f, pull.raw, 0f)
        assertEquals(0, ticks)
        // Down at the top is the pull of E17, with its tick at the limit; the end has none.
        c.onPostScroll(Offset.Zero, Offset(0f, 220f), NestedScrollSource.UserInput)
        assertEquals(1, ticks)
        // A fling's own scroll is not a pull.
        val still = PullDown(100f)
        assertEquals(Offset.Zero, still.connection(state, true) {}.onPostScroll(Offset.Zero, Offset(0f, -80f), NestedScrollSource.SideEffect))
        // With animations off nothing is pulled.
        assertEquals(Offset.Zero, still.connection(state, false) {}.onPostScroll(Offset.Zero, Offset(0f, -80f), NestedScrollSource.UserInput))
        assertEquals(0f, still.raw, 0f)
    }
    @Test fun aStillFrostNoLongerWantedStopsAndGivesNothing() {
        val look = resolveLook("dark", accent = "Teal")
        assertEquals(null, stillFrost(Backdrop(DEFAULT_BACKGROUND, look, look.page), 400, 840, 1f) { false })
    }

    @Test fun androidsOneCallWriteGivesTheSamePixelsAsTheRunByRunWrite() {
        val w = 37
        val h = 23
        val argb = IntArray(w * h) { i -> (0xFF shl 24) or ((i * 7 % 256) shl 16) or ((i / w * 11 % 256) shl 8) or (if (i % 5 == 0) 40 else 41) }
        val one = ImageBitmap(w, h).also { writePixels(it, argb) }
        val runs = ImageBitmap(w, h).also { writePixelsByRuns(it, argb) }
        assertTrue(pixels(one).contentEquals(argb))
        assertTrue(pixels(runs).contentEquals(argb))
    }
}
