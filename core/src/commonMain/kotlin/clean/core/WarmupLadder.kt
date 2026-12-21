package clean.core

/** The name the lifter's own warm-up ladder goes by in the warm-up dialog's choice. */
const val CUSTOM_LADDER = "Mine"

const val LADDER_MAX_STEPS = 8

/** The ladder `warmup.ladder` stores, as `40x8,60x5,80x2` (percent of the working weight, reps), lightest first; null when none is stored or none is readable. */
fun parseLadder(stored: String?): List<Pair<Double, Int>>? {
    val steps = stored.orEmpty().split(',').mapNotNull { item ->
        val pct = item.substringBefore('x').trim().toIntOrNull()?.takeIf { it in 1..99 } ?: return@mapNotNull null
        val reps = item.substringAfter('x', "").trim().toIntOrNull()?.takeIf { it in 1..50 } ?: return@mapNotNull null
        pct to reps
    }.sortedBy { it.first }.distinctBy { it.first }.take(LADDER_MAX_STEPS)
    return steps.takeIf { it.isNotEmpty() }?.map { (pct, reps) -> pct / 100.0 to reps }
}

/** The stored text for [steps] (percent, reps); null (key removed) when empty or the same as the default ladder. */
fun encodeLadder(steps: List<Pair<Int, Int>>): String? {
    val clean = steps.filter { it.first in 1..99 && it.second in 1..50 }.sortedBy { it.first }.distinctBy { it.first }.take(LADDER_MAX_STEPS)
    if (clean.isEmpty() || clean.map { it.first / 100.0 to it.second } == WARMUP_SCHEMES.getValue(DEFAULT_SCHEME)) return null
    return clean.joinToString(",") { "${it.first}x${it.second}" }
}

/** The ladder shown for editing: the stored one, else the default's percentages. */
fun ladderSteps(stored: String?): List<Pair<Int, Int>> =
    (parseLadder(stored) ?: WARMUP_SCHEMES.getValue(DEFAULT_SCHEME)).map { (share, reps) -> jRound(share * 100).toInt() to reps }

const val DEFAULT_SCHEME = "3 sets"

/** The ways to warm up the dialog offers: the three built in, and the lifter's own as [CUSTOM_LADDER] when one is stored. */
fun warmupChoices(stored: String?): Map<String, List<Pair<Double, Int>>> =
    parseLadder(stored)?.let { WARMUP_SCHEMES + (CUSTOM_LADDER to it) } ?: WARMUP_SCHEMES
