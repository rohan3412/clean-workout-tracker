package clean.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.experimental.categories.Category

/** B3 stage 2 (audit 2026-12-16, mockup 07b): UX-2 the hero chips say what they compare with, UX-3 trend sentences. */
@Category(Regression::class)
class B3Stage2Test {
    // --- UX-2 ---

    @Test fun `a workouts change under half a workout is not shown`() {
        assertNull(workoutsDelta(0.1))
        assertNull(workoutsDelta(-0.4))
        assertEquals("+1", workoutsDelta(1.0))
        assertEquals("−1", workoutsDelta(-1.2))
    }

    @Test fun `a PR change is whole and left out at none`() {
        assertEquals("−5", prsDelta(-5.1))
        assertEquals("+1", prsDelta(1.0))
        assertNull(prsDelta(0.0))
    }

    @Test fun `every chip says what it is against`() {
        assertEquals("+2 % vs usual", heroChipText("+2 %", "usual"))
        assertEquals("−1 vs Nov", heroChipText("−1", "Nov"))
        assertEquals("Change against the 8-week average", heroCaption("the 8-week average"))
        assertEquals("Change against Nov by the 15th", heroCaption("Nov by the 15th"))
    }

    // --- UX-3 ---

    private fun perDay(perMonth: Double) = perMonth / 30

    @Test fun `a trend too small to matter is level`() {
        assertEquals("Trend: level", trendLine(perDay(-0.01), "", "workouts a week", 2.9))
        assertEquals("Trend: level", trendLine(0.0, "kg"))
    }

    @Test fun `a trend is one rate, rounded, with no double per month`() {
        assertEquals("Up about 3 sets a week each month", trendLine(perDay(2.66), "", "sets a week", 20.0))
        assertEquals("Down about 0.5 workouts a week each month", trendLine(perDay(-0.5), "", "workouts a week", 3.0))
        assertEquals("Up about 1196 kg a week each month", trendLine(perDay(1195.74), "kg", "kg a week", 20000.0))
    }

    @Test fun `a plain trend keeps its sign and rounds a large figure`() {
        assertEquals("Trend: +1.5 kg a month", trendLine(perDay(1.5), "kg"))
        assertEquals("Trend: +1196 kg a month", trendLine(perDay(1195.74), "kg"))
    }
}
