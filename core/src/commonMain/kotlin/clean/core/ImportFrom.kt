package clean.core

import clean.core.time.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/*
 * Import from a date (docs/program-prs-plan.md section 1): the earliest date a file's workouts or measurements are kept from.
 * Pure functions over the rows as read. A kept row is the very row that was parsed (same text, no trimming) and the kept rows
 * stay in the file's order; only whole older workouts or measurements are left out.
 */

/** The quick choices of the import sheet; [PICK] is the date picker. */
enum class ImportFrom(val label: String) {
    ALL("All"), LAST_YEAR("Last year"), LAST_6_MONTHS("Last 6 months"), SINCE_LAST("Since my last workout here"), PICK("Pick a date"),
}

/**
 * Everything dated [from] or later is kept; with [after] only what is later than [from] (since the last one stored, which is not imported again).
 * A date that cannot be read is kept, since nothing says it is older.
 */
class DateCutoff(val from: LocalDateTime, val after: Boolean = false) {
    fun keeps(date: String): Boolean {
        val at = parseStrongDate(date) ?: return true
        return if (after) at > from else at >= from
    }
}

/**
 * The cut-off for [choice] as of [today], or null for everything. [picked] is the day chosen with the date picker; [newestStored] is the date of the
 * newest workout (or measurement of that kind) already stored, null when there is none, in which case "since my last" keeps everything.
 */
fun importCutoff(choice: ImportFrom, today: LocalDate, picked: LocalDate?, newestStored: String?): DateCutoff? = when (choice) {
    ImportFrom.ALL -> null
    ImportFrom.LAST_YEAR -> DateCutoff(today.minusYears(1).atStartOfDay())
    ImportFrom.LAST_6_MONTHS -> DateCutoff(today.minusMonths(6).atStartOfDay())
    ImportFrom.SINCE_LAST -> newestStored?.let { parseStrongDate(it) }?.let { DateCutoff(it, after = true) }
    ImportFrom.PICK -> picked?.let { DateCutoff(it.atStartOfDay()) }
}

/** The newest of [dates] (by time, not by text), or null when none can be read. */
fun newestDate(dates: Iterable<String>): String? {
    var best: String? = null
    var bestAt: LocalDateTime? = null
    for (d in dates) {
        val at = parseStrongDate(d) ?: continue
        if (bestAt == null || at > bestAt) { best = d; bestAt = at }
    }
    return best
}

/** The items of [items] whose [date] [cutoff] keeps, in their order; every item (the same list) when [cutoff] is null. Items sharing a date text are decided together. */
fun <T> cutByDate(items: List<T>, cutoff: DateCutoff?, date: (T) -> String): List<T> {
    if (cutoff == null) return items
    val decided = HashMap<String, Boolean>()
    return items.filter { decided.getOrPut(date(it)) { cutoff.keeps(date(it)) } }
}
