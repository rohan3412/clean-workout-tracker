package clean.core

/**
 * B9 (UX-5): the variation the Overall page's "Best est. 1RM" line follows when none is picked: the one done most recently (ties: the name first in order).
 * Variations do not share a scale (a cable stack, a machine and a dumbbell), so the line never takes the highest of them: [lastDone] is each variation's
 * last session date, `yyyy-MM-dd HH:mm:ss`.
 */
fun mostRecentVariation(lastDone: Map<String, String>): String? =
    lastDone.entries.sortedWith(compareByDescending<Map.Entry<String, String>> { it.value }.thenBy { it.key }).firstOrNull()?.key

/**
 * The points of one variation's best estimated 1RM, oldest first: for each workout date in [byDate] (the variations done that day with their estimate),
 * [variation]'s own estimate, the highest of it when it was done twice in the day. A workout without it adds no point; other variations' numbers are never mixed in.
 */
fun variationOneRmPoints(byDate: Map<String, List<Pair<String, Double?>>>, variation: String): List<Pair<String, Double>> =
    byDate.entries.sortedBy { it.key }.mapNotNull { (date, lines) ->
        lines.filter { it.first == variation }.mapNotNull { it.second }.maxOrNull()?.let { date to it }
    }
