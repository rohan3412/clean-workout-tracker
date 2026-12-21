package clean.core

import clean.core.time.*
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 2026-12-10 (audit round 4, D): one way to write a duration, a percent and a change, and the axis a time chart gets. */
class FiguresTest {
    @Test fun aDurationIsWrittenDenseOrLongAndNeverBreaks() {
        assertEquals("45s", durationText(45))
        assertEquals("5m", durationText(300))
        assertEquals("1h${NBSP}5m", durationText(3900))
        assertEquals("38${NBSP}min", durationLong(38))
        assertEquals("1${NBSP}h", durationLong(60))
        assertEquals("1${NBSP}h${NBSP}5${NBSP}min", durationLong(65))
        assertEquals("~1${NBSP}h${NBSP}20${NBSP}min", estimateText(4800))
        for (text in listOf(durationText(3900), durationLong(65))) assertTrue(' ' !in text, text)
    }

    @Test fun aPercentTakesTheNarrowNoBreakSpace() {
        assertEquals("20${NARROW_NBSP}%", percentText(20))
        assertEquals("+12${NARROW_NBSP}%", changePercent(0.12))
        assertEquals("−8${NARROW_NBSP}%", changePercent(-0.08))
        assertEquals("volume down 20${NARROW_NBSP}%", comparisonSentence(PeriodTotals(1, 80.0, 0, 0.0), PeriodTotals(1, 100.0, 0, 0.0), "last week").substringAfter(", "))
    }

    @Test fun aChartOfAMonthGetsWeeksAndOfAYearGetsMonths() {
        val month = timeTicks(LocalDate.of(2026, 11, 7), LocalDate.of(2026, 12, 6))
        assertTrue(month.size in 2..5, month.toString())
        assertTrue(month.all { it.dayOfWeek == DayOfWeek.MONDAY })
        val year = timeTicks(LocalDate.of(2025, 12, 6), LocalDate.of(2026, 12, 6))
        assertTrue(year.size in 4..6, year.toString())
        assertTrue(year.all { it.day == 1 })
        assertTrue(year.zipWithNext().all { (a, b) -> a < b })
        val all = timeTicks(LocalDate.of(2023, 1, 20), LocalDate.of(2026, 12, 6))
        assertTrue(all.size <= 6 && all.size >= 3, all.toString())
        assertEquals(emptyList(), timeTicks(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6)))
    }

    @Test fun aSeriesThatNeverMovesGetsAScaleAroundIt() {
        assertEquals(2.5 to 3.5, flatPadded(3.0, 3.0))
        val (low, high) = flatPadded(12000.0, 12000.0)
        assertEquals(11640.0, low, 1e-9)
        assertEquals(12360.0, high, 1e-9)
        assertEquals(1.0 to 2.0, flatPadded(1.0, 2.0))
        // The value sits mid-height of the scale it gets.
        assertEquals(0.5, (3.0 - flatPadded(3.0, 3.0).first) / (flatPadded(3.0, 3.0).second - flatPadded(3.0, 3.0).first), 1e-9)
    }

    @Test fun theStatisticsRowsSpeakOfThePeriodChosen() {
        assertEquals("in the last 7 days", periodWords(StatsPeriod.WEEK))
        assertEquals("this year", periodWords(StatsPeriod.YEAR))
        assertEquals("in all", periodWords(StatsPeriod.ALL))
        assertEquals("level", trendHeadline(0.0))
        assertEquals("+0.2 a week per month", trendHeadline(0.2 / 30))
        assertEquals("−0.5 a week per month", trendHeadline(-0.5 / 30))
    }
}
