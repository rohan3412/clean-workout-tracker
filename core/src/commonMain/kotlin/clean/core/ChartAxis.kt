package clean.core

import clean.core.time.*
import kotlinx.datetime.LocalDate

/*
 * 2026-12-10 (audit round 4, D-5 and D-14): what a time chart's axes show beyond its two end dates, and the scale of a line that never moves.
 */

/**
 * The dates between [first] and [last] that get a quiet label under a time chart (D-5): the Mondays on a chart up to about six weeks long (1M), else the
 * first of each month, thinned to at most 6 labels so they never touch. A chart under two weeks long has none; a date within 7 % of an end is left out
 * (the end dates are written there).
 */
fun timeTicks(first: LocalDate, last: LocalDate): List<LocalDate> {
    val days = ChronoUnit.DAYS.between(first, last)
    if (days < 14) return emptyList()
    val all = mutableListOf<LocalDate>()
    if (days <= 45) {
        var d = weekStart(first).plusDays(7)
        while (d < last) { all += d; d = d.plusDays(7) }
    } else {
        var d = first.withDayOfMonth(1).plusMonths(1)
        while (d < last) { all += d; d = d.plusMonths(1) }
    }
    val inside = all.filter { val at = ChronoUnit.DAYS.between(first, it).toDouble() / days; at in 0.07..0.93 }
    val most = if (days <= 45) 5 else 6
    val step = (inside.size + most - 1) / most
    return if (step <= 1) inside else inside.filterIndexed { i, _ -> i % step == 0 }
}

/**
 * The scale [low] to [high] of a line, widened by +/- 3 % of its value (at least 0.5) when it does not move at all (D-14), so a steady series is drawn
 * mid-height and not along the top edge. A scale with any span is left as it is.
 */
fun flatPadded(low: Double, high: Double): Pair<Double, Double> {
    if (high - low > 1e-9) return low to high
    val pad = maxOf(0.5, kotlin.math.abs(high) * 0.03)
    return (low - pad) to (high + pad)
}
