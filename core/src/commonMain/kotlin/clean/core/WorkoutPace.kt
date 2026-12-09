package clean.core

import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * Time left in a workout (Round 47, the user's pick): under the workout's clock, "about 25 min left", from the sets still to do and how long a set
 * (with its rest) takes in the workouts like this one.
 */

/** How many earlier workouts the pace is read from. */
const val PACE_WORKOUTS = 5

/**
 * Seconds a set takes, its rest included, in the last [PACE_WORKOUTS] finished workouts named [name] (a template's workouts keep its name), or
 * failing those in the last [PACE_WORKOUTS] of any name. Each workout's pace is its length over its sets; the middle one of them is taken, so one
 * workout left running over lunch does not set it. A workout under a minute, with no sets, or at a pace outside 20 s to 15 min a set (logged
 * after the fact, or left open) is left out. Null when none is left. [workouts] is oldest first.
 */
fun secondsPerSet(workouts: List<Workout>, name: String): Double? {
    fun paceOf(w: Workout): Double? {
        val sets = w.blocks.sumOf { it.sets.size }
        if (sets == 0 || w.durationSeconds < 60) return null
        return (w.durationSeconds.toDouble() / sets).takeIf { it in 20.0..900.0 }
    }
    fun middle(paces: List<Double>): Double? = paces.sorted().let { if (it.isEmpty()) null else if (it.size % 2 == 1) it[it.size / 2] else (it[it.size / 2 - 1] + it[it.size / 2]) / 2 }
    val same = workouts.asReversed().asSequence().filter { it.name == name }.mapNotNull(::paceOf).take(PACE_WORKOUTS).toList()
    if (same.isNotEmpty()) return middle(same)
    return middle(workouts.asReversed().asSequence().mapNotNull(::paceOf).take(PACE_WORKOUTS).toList())
}

/**
 * The words under the clock for [setsLeft] sets still to do at [perSet] seconds each: "about 25 min left" (to the nearest 5 minutes from 10 minutes
 * on), "about 1 h 10 min left", or "under 5 min left". Null when nothing is left to do or there is no pace to go by.
 */
fun timeLeftWords(setsLeft: Int, perSet: Double?): String? {
    if (setsLeft <= 0 || perSet == null) return null
    val minutes = ceil(setsLeft * perSet / 60).toInt()
    if (minutes < 5) return "under 5 min left"
    val rounded = if (minutes < 10) minutes else ((minutes / 5.0).roundToInt() * 5)
    val hours = rounded / 60
    val rest = rounded % 60
    return "about " + when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    } + " left"
}
