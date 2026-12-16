package clean.core

import clean.core.time.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

/** B3 stage 2 (UX-6): a running month or week is read against the same stretch of the one before. */
class PeriodCutTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun ordinalsReadRight() {
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "15th", "21st", "22nd", "23rd", "31st"), listOf(1, 2, 3, 4, 11, 12, 13, 15, 21, 22, 23, 31).map(::ordinal))
    }

    @Test fun aRunningMonthIsComparedByTheSameDay() {
        assertEquals(15, earlierMonthCut(YearMonth.of(2026, 12), d("2026-12-15")))
        assertEquals("Nov by the 15th", monthVersusWord(YearMonth.of(2026, 12), d("2026-12-15")))
        // 31 March against a February of 28 days: all of February.
        assertEquals(28, earlierMonthCut(YearMonth.of(2026, 3), d("2026-03-31")))
    }

    @Test fun aMonthThatIsOverIsComparedWholeAndSaysItsName() {
        assertNull(earlierMonthCut(YearMonth.of(2026, 11), d("2026-12-15")))
        assertEquals("Oct", monthVersusWord(YearMonth.of(2026, 11), d("2026-12-15")))
    }

    @Test fun aRunningWeekCountsTheEarlierWeeksUpToTheSameWeekday() {
        val start = d("2026-12-14") // Monday; Wednesday 16 Dec is day 3
        assertEquals(3, weekCut(start, d("2026-12-16")))
        assertNull(weekCut(start, d("2026-12-21")))
        assertNull(weekCut(start, d("2026-12-13")))
        // Monday and Wednesday of an earlier week count, Thursday does not.
        assertTrue(inEarlierWeekPart(d("2026-12-07"), start, 3))
        assertTrue(inEarlierWeekPart(d("2026-12-09"), start, 3))
        assertFalse(inEarlierWeekPart(d("2026-12-10"), start, 3))
        assertTrue(inEarlierWeekPart(d("2026-12-13"), start, null))
    }
}
