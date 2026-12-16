package clean.app

import clean.app.data.WorkoutImport
import clean.core.DateCutoff
import clean.core.ImportFrom
import clean.core.WorkoutRow
import clean.core.importCutoff
import clean.core.parseStrongDate
import kotlinx.datetime.LocalDate

/*
 * B5 stage 2: what the "Check before importing" page lets the user choose, and the one function that applies it. The page shows [select]'s result live and
 * the button writes exactly that, so what is counted is what is stored. Rows are kept as they were read (never trimmed); only whole workouts, sets and
 * weigh-ins are left out, and a chosen name is written over the file's.
 */

/**
 * The user's choices. [window] is one of [ImportFrom.ALL], [ImportFrom.LAST_YEAR], [ImportFrom.SINCE_LAST] or [ImportFrom.PICK] ([from] and [to], either may be
 * open, both counted whole days). [off] holds exercise names as the file spells them; [renames] maps such a name to the one it is logged under instead.
 */
data class ImportPlan(
    val window: ImportFrom = ImportFrom.ALL,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val off: Set<String> = emptySet(),
    val renames: Map<String, String> = emptyMap(),
    val warmups: Boolean = true,
    val weighIns: Boolean = true,
)

/** A set (a number, W, F, D), as opposed to a note or a rest timer. */
fun WorkoutRow.isSet() = setOrder != "Note" && setOrder != "Rest Timer"

/** How many sets [rows] hold. */
fun setCount(rows: List<WorkoutRow>) = rows.count { it.isSet() }

/** [this] as [plan] leaves it, as of [today]. A workout with no set left is left out whole, notes and all. */
fun WorkoutImport.select(plan: ImportPlan, today: LocalDate): WorkoutImport {
    val start: DateCutoff? = importCutoff(plan.window, today, plan.from, newestStored)
    val last = plan.to.takeIf { plan.window == ImportFrom.PICK }
    fun inWindow(date: String): Boolean {
        if (start != null && !start.keeps(date)) return false
        val at = parseStrongDate(date)
        return last == null || at == null || at.date <= last
    }
    val kept = rows.filter { inWindow(it.date) && it.exerciseName !in plan.off && (plan.warmups || it.setOrder != "W") }
    val alive = kept.filter { it.isSet() }.mapTo(HashSet()) { it.date }
    val chosen = kept.filter { it.date in alive }.map { row -> plan.renames[row.exerciseName]?.let { row.copy(exerciseName = it) } ?: row }
    val dates = chosen.map { it.date }.distinct()
    val names = chosen.map { it.exerciseName }.filter { it !in stored }.toSet()
    return copy(
        rows = chosen, workouts = dates.size, from = dates.minOrNull(), to = dates.maxOrNull(), newExercises = names.size, newNames = names,
        weights = if (plan.weighIns) weights.filter { inWindow(it.date) } else emptyList(), impossible = clean.core.impossibleDates(dates),
    )
}

/** One month of the file's chart: [month] as `2026-03`, the file's new workouts in it and how many of them a plan keeps. */
class MonthBar(val month: String, val all: Int, val kept: Int)

/** Workouts per month from the first month with one to the last, the empty months between them included, [kept] counted in [chosen]. */
fun monthBars(all: WorkoutImport, chosen: WorkoutImport): List<MonthBar> {
    fun perMonth(i: WorkoutImport) = i.rows.map { it.date }.distinct().groupingBy { it.take(7) }.eachCount()
    val total = perMonth(all)
    val kept = perMonth(chosen)
    val first = total.keys.minOrNull() ?: return emptyList()
    val last = total.keys.maxOrNull()!!
    val out = ArrayList<MonthBar>()
    var y = first.take(4).toInt()
    var m = first.substring(5, 7).toInt()
    while (true) {
        val key = "$y-${m.toString().padStart(2, '0')}"
        out += MonthBar(key, total[key] ?: 0, kept[key] ?: 0)
        if (key >= last) break
        if (++m > 12) { m = 1; y++ }
    }
    return out
}
