package clean.core

/*
 * The review of similar exercise names when a file is imported (I-049, decided 2026-11-30: one review screen for every close pair, skippable).
 * A name in the file that this profile has not logged, and that is not a library name either, may be another way of writing one it has: this finds the closest
 * such name for each. Nothing here changes anything; the user decides per pair, and "as is" (the file's own spelling, never rewritten) is the default.
 */

/** How a name in the file is close to the one suggested for it. */
enum class NameLikeness(val words: String) {
    /** The library knows the name as another spelling of the suggestion (an alias). */
    OTHER_NAME("Another name for"),
    /** The same words in another order or punctuation: "Chest Fly Machine" and "Chest Fly (Machine)". */
    SAME_WORDS("Same words as"),
    /** One or two letters apart: "Bench Pres". */
    TYPO("Looks like"),
    /** The suggestion with only equipment words more or fewer: "Chest Fly" and "Chest Fly (Machine)". */
    EXTRA_WORD("Same movement as"),
}

/** A name in the file ([incoming], on [sets] sets) and the name this profile or the library already has that it looks like. */
data class NamePair(val incoming: String, val suggested: String, val why: NameLikeness, val sets: Int)

private val EQUIPMENT_WORDS = setOf(
    "machine", "cable", "barbell", "dumbbell", "smith", "ez", "bar", "band", "kettlebell", "bodyweight", "plate", "loaded", "trap",
)

private val SHORTHAND = mapOf(
    "db" to "dumbbell", "dbs" to "dumbbell", "dumbell" to "dumbbell", "bb" to "barbell", "kb" to "kettlebell", "bw" to "bodyweight",
)

/** The words of a name, lower case, without punctuation, shorthand spelt out and a plural's s dropped. */
internal fun nameWords(name: String): Set<String> {
    val letters = name.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("")
    return letters.split(' ').filter { it.isNotEmpty() }.map { word ->
        val spelt = SHORTHAND[word] ?: word
        if (spelt.length > 3 && spelt.endsWith("s") && !spelt.endsWith("ss")) spelt.dropLast(1) else spelt
    }.toSet()
}

private fun flat(name: String) = name.lowercase().filter { it.isLetterOrDigit() }

private fun distance(a: String, b: String, limit: Int): Int {
    if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
    var previous = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val row = IntArray(b.length + 1)
        row[0] = i
        for (j in 1..b.length) row[j] = minOf(previous[j] + 1, row[j - 1] + 1, previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        previous = row
    }
    return previous[b.length]
}

private class NameCandidate(val name: String, val words: Set<String>, val flat: String)

/** How many [NameCandidate]s have been made in all: read by the tests (SP-23: the library's are made once, not for each preview). */
internal var nameCandidatesMade = 0

private fun nameCandidate(name: String): NameCandidate { nameCandidatesMade++; return NameCandidate(name, nameWords(name), flat(name)) }

/** The library's names, made once (about 3 000 of them). */
private val LIBRARY_CANDIDATES by lazy { LIBRARY.map { nameCandidate(it.name) } }

/** How close [incoming] is to [other] (lower is closer), or null when it is not close. */
private fun closeness(incoming: NameCandidate, other: NameCandidate): Pair<NameLikeness, Int>? {
    if (incoming.words.isEmpty() || other.words.isEmpty()) return null
    if (incoming.words == other.words) return NameLikeness.SAME_WORDS to 0
    val limit = when { incoming.flat.length >= 12 -> 2; incoming.flat.length >= 6 -> 1; else -> 0 }
    if (limit > 0 && distance(incoming.flat, other.flat, limit) <= limit) return NameLikeness.TYPO to 1
    val (small, large) = if (incoming.words.size <= other.words.size) incoming.words to other.words else other.words to incoming.words
    if (small.size >= 2 && small.size < large.size && large.containsAll(small) && (large - small).all { it in EQUIPMENT_WORDS }) {
        return NameLikeness.EXTRA_WORD to 2 + (large.size - small.size)
    }
    return null
}

/**
 * The close pairs for the names in [incoming] (name to its number of sets). A name is left out when this profile has logged it ([stored]) or the library has it, and
 * the suggestion is, in turn: the closest of [stored] (the user's own spelling comes first), the library's own other name for it, the closest library name. Most sets first.
 */
fun similarNames(incoming: Map<String, Int>, stored: Collection<String>): List<NamePair> {
    val storedSet = stored.toHashSet()
    val mine = storedSet.map(::nameCandidate)
    val library = LIBRARY_CANDIDATES
    fun best(from: NameCandidate, among: List<NameCandidate>): Pair<NameCandidate, Pair<NameLikeness, Int>>? =
        among.mapNotNull { other -> if (other.name == from.name) null else closeness(from, other)?.let { other to it } }
            .minWithOrNull(compareBy<Pair<NameCandidate, Pair<NameLikeness, Int>>> { it.second.second }.thenBy { it.first.name })
    val pairs = ArrayList<NamePair>()
    for ((name, sets) in incoming) {
        if (name.isBlank() || name in storedSet || libraryExercise(name) != null) continue
        val from = nameCandidate(name)
        val own = best(from, mine)
        val alias = canonicalName(name)
        val inLibrary = best(from, library)
        // The same words as a library name say more than an alias does ("Chest Fly Machine" is "Chest Fly (Machine)", though the alias table leads it to "Chest Fly").
        val suggestion = when {
            own != null -> NamePair(name, own.first.name, own.second.first, sets)
            inLibrary != null && inLibrary.second.first == NameLikeness.SAME_WORDS -> NamePair(name, inLibrary.first.name, NameLikeness.SAME_WORDS, sets)
            alias != null -> NamePair(name, alias, NameLikeness.OTHER_NAME, sets)
            inLibrary != null -> NamePair(name, inLibrary.first.name, inLibrary.second.first, sets)
            else -> null
        }
        if (suggestion != null) pairs += suggestion
    }
    return pairs.sortedWith(compareByDescending<NamePair> { it.sets }.thenBy { it.incoming })
}
