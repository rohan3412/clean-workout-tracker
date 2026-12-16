package clean.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B3 stage 4 (audit 2026-12-16, mockup 07c): UX-7 one way to write "since", UX-30 the weight page's two "Trend"s, UX-28 grammar, UX-29 Sides legend
 * (the user's answer: keep the colours, "even" in the middle, "left stronger" and "right stronger" at the ends), UX-32 no line from two readings,
 * UX-27 a never-trained muscle, and the PRs figure that must not clip at 360 dp (stage 2 follow-up).
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B3Stage4Test {
    @Before fun formats() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    private val today = LocalDate(2026, 12, 16)

    // --- UX-7 ---

    @Test fun `a change names its baseline as what it is`() {
        assertEquals("−0.9 kg vs a month ago (16 Nov)", weightChangeLine("−0.9 kg", LocalDate(2026, 11, 16), today, false))
        assertEquals("−1.55 kg vs last weigh-in (14 Dec)", weightChangeLine("−1.55 kg", LocalDate(2026, 12, 14), today, true))
        assertEquals("no change vs last weigh-in (14 Dec)", weightChangeLine(null, LocalDate(2026, 12, 14), today, true))
    }

    @Test fun `the baseline carries its year when it is not this year`() {
        assertEquals("−5 vs last reading (22 Dec 2025)", weightChangeLine("−5", LocalDate(2025, 12, 22), today, true, "reading"))
    }

    @Test fun `Home's weight line and a measurement card use the same words`() {
        assertEquals("−0.9 vs a month ago (16 Nov)", homeWeightLine(-0.9, "kg", LocalDate(2026, 11, 16), today, false))
        assertEquals("+0.4 vs last weigh-in (14 Dec)", homeWeightLine(0.4, "kg", LocalDate(2026, 12, 14), today, true))
        assertEquals("no change vs last weigh-in (14 Dec)", homeWeightLine(0.0, "kg", LocalDate(2026, 12, 14), today, true))
        assertEquals("+0.4 kg vs last reading (14 Dec)", measurementChange(listOf(LocalDate(2026, 12, 14) to 74.0, LocalDate(2026, 12, 15) to 74.4), false, "kg"))
    }

    // --- UX-30 ---

    @Test fun `the weight page's slope is called moving and its legend says which line is which`() {
        assertEquals("Moving +2.66 kg a month", trendLine(2.66 / 30, "kg", lead = "Moving"))
        assertEquals("Trend: +2.66 kg a month", trendLine(2.66 / 30, "kg"))
        assertEquals("Dashed: each weigh-in. Solid: the trend.", WEIGHT_LEGEND)
        assertEquals("Smoothed weight 75.8 kg", smoothedWeightLine("75.8", "kg"))
    }

    // --- UX-28, UX-29, UX-32, UX-27 ---

    @Test fun `the muscles to set line agrees with its count`() {
        assertEquals("1 of your exercises is not in the library and its name gave no clue, so it is missing from the figure.", unsetExercisesLine(1))
        assertEquals("3 of your exercises are not in the library and their names gave no clue, so they are missing from the figure.", unsetExercisesLine(3))
    }

    @Test fun `the Sides legend has even in the middle`() {
        assertEquals(listOf("left stronger", "even", "right stronger"), SIDES_LEGEND)
    }

    @Test fun `two readings do not draw a trend line`() {
        assertFalse(showsMeasurementSparkline(2))
        assertFalse(showsMeasurementSparkline(3))
        assertTrue(showsMeasurementSparkline(4))
    }

    @Test fun `a muscle never trained says so in one sentence`() {
        assertEquals("You have not trained the neck yet.", neverTrainedLine("Neck"))
    }

    // --- stage 2 follow-up: the PRs figure at 360 dp ---

    @Test fun `the PRs figure is the whole count and the side is a small note`() {
        assertEquals("3", prsFigure(3.5))
        assertEquals("+ 1 side", prsSideNote(3.5))
        assertEquals("0", prsFigure(0.5))
        assertEquals("+ 1 side", prsSideNote(0.5))
        assertNull(prsSideNote(3.0))
    }
}
