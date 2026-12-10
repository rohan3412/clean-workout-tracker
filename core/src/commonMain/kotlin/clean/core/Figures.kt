package clean.core

/*
 * 2026-12-10 (audit round 4, D: one way to write numbers): the writers of the figures that more than one screen shows, so a figure reads the same
 * wherever it is. A unit never breaks from its number: where a space joins them it is a no-break one, so a line can only break between quantities.
 * The forms (docs/design.md, "One way to write figures"): a duration is dense ("1h 5m", `durationText`) or long ("1 h 5 min", `durationLong`);
 * a percent is "20 %" with a narrow no-break space (`percentText`); a signed change keeps its sign, with U+2212 for a minus.
 */

/** The space that never breaks a line: between a number and its unit. */
const val NBSP = "\u00A0"

/** The narrow no-break space before a "%". */
const val NARROW_NBSP = "\u202F"

/** A duration the dense way, for rows and tiles: `45s`, `5m`, `1h 5m`; no line break inside it. */
fun durationText(seconds: Long): String = when {
    seconds >= 3600 -> "${seconds / 3600}h${NBSP}${seconds % 3600 / 60}m"
    seconds >= 60 -> "${seconds / 60}m"
    else -> "${seconds}s"
}

/** A length of [minutes] the long way, for sentences and grey lines: `38 min`, `1 h`, `1 h 5 min`; no line break inside it. */
fun durationLong(minutes: Long): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0L -> "$rest${NBSP}min"
        rest == 0L -> "$hours${NBSP}h"
        else -> "$hours${NBSP}h${NBSP}$rest${NBSP}min"
    }
}

/** A whole percent: `20 %`, with a narrow no-break space so the sign never wraps onto a line of its own. */
fun percentText(percent: Long): String = "$percent${NARROW_NBSP}%"

fun percentText(percent: Int): String = percentText(percent.toLong())
