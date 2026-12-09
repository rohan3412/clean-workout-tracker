package clean.core

/** What a filtered stretch of the history comes to. Sets and volume are of the exercises asked for, warm-ups left out; the time is of the whole workouts that held them. */
data class FilteredStats(val workouts: List<Workout>, val sets: Int, val volume: Double, val seconds: Long)

/**
 * The workouts from [from] to [to] (`yyyy-MM-dd`, both included, null for no limit) that pass [at] (the gym) and hold an exercise
 * [exercise] says yes to. [workouts] keep their order.
 */
fun filteredStats(
    workouts: List<Workout>, from: String? = null, to: String? = null, at: (Workout) -> Boolean = { true },
    exercise: ((String) -> Boolean)? = null, loadOf: LoadOf = LOGGED_LOAD,
): FilteredStats {
    val kept = ArrayList<Workout>()
    var sets = 0
    var volume = 0.0
    for (w in workouts) {
        if (from != null && w.day < from || to != null && w.day > to || !at(w)) continue
        val part = if (exercise == null) w else w.copy(blocks = w.blocks.filter { exercise(it.exercise) })
        if (exercise != null && part.blocks.isEmpty()) continue
        kept += w
        sets += part.workingSets
        volume += volumeOf(part, loadOf)
    }
    return FilteredStats(kept, sets, volume, kept.sumOf { it.durationSeconds })
}
