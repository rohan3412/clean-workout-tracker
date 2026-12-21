package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** B3 stage 3 (UX-17, UX-34): the Progress Trends tile names its period and says "level"; Profile's photo line is two facts. */
class B3Stage3CoreTest {
    @Test fun theTrendsTileLineNamesItsPeriodAndSaysLevel() {
        assertEquals("last 12 months · level", trendTileLine(-0.01 / 30, 2.9))
        assertEquals("last 12 months · level", trendTileLine(0.0, 2.0))
        assertEquals("last 12 months · up about 0.2 a week each month", trendTileLine(0.2 / 30, 2.0))
        assertEquals("last 12 months · down about 1 a week each month", trendTileLine(-1.0 / 30, 2.0))
    }
}
