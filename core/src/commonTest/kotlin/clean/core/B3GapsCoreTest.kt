package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** B3 gaps (2026-12-21): the year review's "Training started in" note. Hand-written figures. */
class B3GapsCoreTest {
    private val novemberStart = List(12) { if (it >= 10) 5000.0 else 0.0 }

    @Test fun theFirstYearsEmptyMonthsAreNamedByTheMonthTrainingBegan() {
        assertEquals(11, trainingStartMonth(2025, listOf(2026, 2025), novemberStart))
    }

    @Test fun aLaterYearOrAYearThatStartsInJanuaryHasNoNote() {
        assertNull(trainingStartMonth(2026, listOf(2026, 2025), List(12) { 4000.0 }))
        assertNull(trainingStartMonth(2025, listOf(2025), List(12) { 4000.0 }))
        assertNull(trainingStartMonth(2025, emptyList(), novemberStart))
    }
}
