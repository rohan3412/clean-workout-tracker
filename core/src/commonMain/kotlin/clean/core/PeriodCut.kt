package clean.core

import clean.core.time.*
import kotlinx.datetime.LocalDate

/*
 * B3 (UX-6): a month or week still running is read against the same stretch of the one before ("by the 15th"), not against the whole of it.
 * Display only: nothing stored changes.
 */


/** How many days of the month before [month] count against it: the day of the month [today] is, kept within it; null for a month that is over (all of it counts). */
fun earlierMonthCut(month: YearMonth, today: LocalDate): Int? =
    if (YearMonth.from(today) != month) null else minOf(today.day, month.minusMonths(1).lengthOfMonth())

/** What the month's figures are read against: "Nov by the 15th" while it runs, "Nov" when it is over. */
fun monthVersusWord(month: YearMonth, today: LocalDate): String {
    val name = month.minusMonths(1).month.englishName().take(3)
    val cut = earlierMonthCut(month, today) ?: return name
    return "$name by the ${ordinal(cut)}"
}

/** How many days of each earlier week count against the week starting [start]: the days from Monday to [today], when [today] is in that week; else null. */
fun weekCut(start: LocalDate, today: LocalDate): Int? {
    val n = today.toEpochDay() - start.toEpochDay()
    return if (n in 0..6) (n + 1).toInt() else null
}

/** Whether [day], in one of the weeks before the week starting [start], falls in the first [cut] days of its week (all of it when [cut] is null). */
fun inEarlierWeekPart(day: LocalDate, start: LocalDate, cut: Int?): Boolean =
    cut == null || (day.toEpochDay() - start.toEpochDay()).mod(7L) < cut
