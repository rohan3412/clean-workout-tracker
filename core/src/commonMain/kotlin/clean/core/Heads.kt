package clean.core

import clean.core.Muscle.*
import clean.core.time.*
import kotlin.math.exp
import kotlinx.datetime.LocalDateTime

/**
 * The parts of a muscle group that the body figure can show on their own. A head is not a muscle of
 * its own: it belongs to one [group], and an exercise names a head only when it singles that part out.
 */
enum class Head(val label: String, val group: Muscle) {
    FRONT_DELT("Front delt", SHOULDERS), SIDE_DELT("Side delt", SHOULDERS), REAR_DELT("Rear delt", SHOULDERS),
    UPPER_CHEST("Upper chest", CHEST), LOWER_CHEST("Lower chest", CHEST),
    BICEPS_LONG("Long head", BICEPS), BICEPS_SHORT("Short head", BICEPS), BRACHIALIS("Brachialis", BICEPS),
    TRICEPS_LONG("Long head", TRICEPS), TRICEPS_LATERAL("Lateral head", TRICEPS), TRICEPS_MEDIAL("Medial head", TRICEPS),
    FOREARM_FLEXORS("Flexors", FOREARMS), FOREARM_EXTENSORS("Extensors", FOREARMS),
    UPPER_TRAPS("Upper traps", TRAPS), LOWER_TRAPS("Lower traps", TRAPS),
    RHOMBOIDS("Rhomboids", UPPER_BACK),
    UPPER_ABS("Upper abs", ABS), LOWER_ABS("Lower abs", ABS),
    RECTUS_FEMORIS("Rectus femoris", QUADS), VASTUS_LATERALIS("Vastus lateralis", QUADS), VASTUS_MEDIALIS("Vastus medialis", QUADS),
    BICEPS_FEMORIS("Biceps femoris", HAMSTRINGS),
    // Semitendinosus and semimembranosus, which lie together on the inner side and work as one.
    INNER_HAMSTRINGS("Inner hamstrings", HAMSTRINGS),
    GLUTEUS_MAXIMUS("Gluteus maximus", GLUTES), GLUTEUS_MEDIUS("Gluteus medius", GLUTES),
    GASTROCNEMIUS("Gastrocnemius", CALVES), SOLEUS("Soleus", CALVES),
    // Added for the Detailed muscle view; appended, since heads are stored by name.
    MID_CHEST("Mid chest", CHEST), MIDDLE_TRAPS("Middle traps", TRAPS),
    UPPER_LATS("Upper lats", LATS), LOWER_LATS("Lower lats", LATS),
    TERES_MAJOR("Teres major", UPPER_BACK), BRACHIORADIALIS("Brachioradialis", FOREARMS),
    ADDUCTOR_MAGNUS("Adductor magnus", ADDUCTORS), SHORT_ADDUCTORS("Short adductors", ADDUCTORS),
}

/**
 * The parts the Detailed view shows for a group, in the order of [Head]. A group with a single part (neck, rotator cuff,
 * serratus, obliques, lower back, hip flexors, tibialis) has none: Detailed shows the group itself.
 */
fun detailedParts(m: Muscle): List<Head> = Head.entries.filter { it.group == m }.let { if (it.size > 1) it else emptyList() }

/*
 * The exercises that name heads, by the words in their name. Isolation work only: a squat, a row or
 * a press trains a whole group and names no head. The exception is the angle of a chest press or
 * fly, which is the point of it.
 *
 * One line per rule: `words | not | heads`. The first rule that fits and leaves a head standing wins,
 * so the more specific phrase goes first.
 * - words: alternatives, any one of which is enough; `a + b` needs both words. A plural counts.
 * - not: the name has none of these (`-` for nothing).
 * - heads: `HEAD level`, level being main (1), supporting (0.5) or minor (0.25).
 * A head only counts where its group is main or supporting for the exercise ([headsFor]), which is
 * what keeps `leg raise` off Lateral Leg Raises (glutes), `kickback` apart for triceps and glutes,
 * and `incline` off Incline Row. A push up is the other way round to a press: hands raised (incline) loads the lower chest, feet raised (decline) the upper.
 */
private const val HEAD_RULES = """
seated + calf | leg press | SOLEUS main, GASTROCNEMIUS minor
calf | - | GASTROCNEMIUS main, SOLEUS supporting
incline + push up | - | LOWER_CHEST main
decline + push up | - | UPPER_CHEST main
incline + press, incline + fly, incline + bench, low to high | - | UPPER_CHEST main, LOWER_CHEST minor
decline + press, decline + fly, decline + bench, chest dip, high to low | - | LOWER_CHEST main, UPPER_CHEST minor
lateral raise, side raise | - | SIDE_DELT main
front raise | - | FRONT_DELT main
face pull | - | REAR_DELT main, RHOMBOIDS supporting
reverse fly, rear delt | - | REAR_DELT main
overhead + extension, french press | - | TRICEPS_LONG main
pushdown, pressdown | - | TRICEPS_LATERAL main, TRICEPS_MEDIAL supporting
skullcrusher, skull crusher, lying + extension | - | TRICEPS_LONG main, TRICEPS_LATERAL supporting, TRICEPS_MEDIAL supporting
kickback | - | TRICEPS_LONG main, TRICEPS_LATERAL main, TRICEPS_MEDIAL supporting
reverse wrist curl, wrist extension | - | FOREARM_EXTENSORS main
wrist curl | - | FOREARM_FLEXORS main
reverse curl | - | BRACHIORADIALIS main, BRACHIALIS main, FOREARM_EXTENSORS supporting, BICEPS_LONG supporting
hammer | - | BRACHIALIS main
incline + curl, drag curl, bayesian | - | BICEPS_LONG main
shrug | - | UPPER_TRAPS main
y raise, prone trap raise | - | LOWER_TRAPS main
leg extension | - | RECTUS_FEMORIS main, VASTUS_LATERALIS main, VASTUS_MEDIALIS main
sissy squat | - | RECTUS_FEMORIS main
hip thrust, glute bridge, kickback | - | GLUTEUS_MAXIMUS main
hip abduction, hip abductor, clamshell, lateral band walk, side lying leg raise | - | GLUTEUS_MEDIUS main
leg curl, nordic | - | BICEPS_FEMORIS main, INNER_HAMSTRINGS main
reverse crunch, leg raise, knee raise | - | LOWER_ABS main
crunch, sit up | oblique, bicycle | UPPER_ABS main
"""

private class HeadRule(val alternatives: List<List<String>>, val not: List<String>, val heads: Map<Head, Double>)

private val PARSED_HEAD_RULES: List<HeadRule> by lazy {
    HEAD_RULES.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
        val parts = line.split('|').map { it.trim() }
        HeadRule(
            parts[0].split(',').map { alt -> alt.split('+').map { it.trim() } },
            parts[1].split(',').map { it.trim() }.filter { it != "-" },
            parts[2].split(',').associate { cell ->
                val (head, level) = cell.trim().split(' ')
                Head.valueOf(head) to when (level) { "main" -> 1.0; "supporting" -> SECONDARY_SHARE; else -> MINOR_SHARE }
            },
        )
    }.toList()
}

private val NOT_A_HEAD_WORD = Regex("[^a-z0-9]+")

private val HEADS_MADE = ConcurrentCache<Pair<String, MuscleUse>, Map<Head, Double>>()

/**
 * The heads the rules give an exercise by its name, keeping only those whose group is main or
 * supporting in [groups]. Asked for every set in a pass over the history, so answers are kept.
 */
fun headsFor(name: String, groups: MuscleUse): Map<Head, Double> {
    val bare = if (groups.heads.isEmpty()) groups else groups.copy(heads = emptyMap())
    return HEADS_MADE.getOrPut(name to bare) {
        val words = name.lowercase().replace(NOT_A_HEAD_WORD, " ").trim()
        var found = emptyMap<Head, Double>()
        for (rule in PARSED_HEAD_RULES) {
            if (rule.alternatives.none { alt -> alt.all { hasPhrase(words, it) } } || rule.not.any { hasPhrase(words, it) }) continue
            val kept = rule.heads.filterKeys { it.group in bare.primary || it.group in bare.secondary }
            if (kept.isNotEmpty()) { found = kept; break }
        }
        found
    }
}

/**
 * The heads an exercise names, first that applies: those stored with its muscles when the user's [use] has any; the heads on
 * the library's line for this exercise, when its groups are still the library's (the user has not changed them); else the
 * name rules' ([headsFor], which also covers exercises outside the library).
 * A variation the library does not list (`Squat (Barbell) (Tempo)`, `Calf Raise (Machine) (Seated)`) takes the name rules' heads when
 * a rule fits its name, so a rule can say what the variation changes; otherwise it inherits the line of the library exercise it
 * is a variation of ([libraryParent]), including that line's own variant list, again when its groups are still the library's.
 */
fun headsOf(name: String, use: MuscleUse): Map<Head, Double> {
    if (use.heads.isNotEmpty()) return use.heads
    val library = libraryExercise(name) ?: canonicalName(name)?.let(::libraryExercise)
    if (library != null) return if (library.muscles.heads.isNotEmpty() && sameGroups(library.muscles, use)) library.muscles.heads else headsFor(name, use)
    val named = headsFor(name, use)
    if (named.isNotEmpty()) return named
    val parent = libraryParent(name)?.muscles ?: return named
    return if (parent.heads.isNotEmpty() && sameGroups(parent, use)) parent.heads else named
}

/**
 * The library exercise a name outside the library is a variation of: the longest start of the name, cut at a bracket, that is a library
 * exercise or another name for one (`Squat (Barbell) (Tempo)` is a variation of `Squat (Barbell)`, `Pull Up (Wide Grip) (Tempo)` of
 * `Pull Up (Wide Grip)`). This takes in what [variationBase] (a rule-made variation) and [variationParent] (`Exercise (Equipment)`) find,
 * which are both starts of the name too, and so is what [suggest] gives such a name its groups from.
 */
private fun libraryParent(name: String): LibraryExercise? {
    var at = name
    while (at.endsWith(")") && at.lastIndexOf(" (") > 0) {
        at = at.take(at.lastIndexOf(" (")).trimEnd()
        (libraryExercise(at) ?: canonicalName(at)?.let(::libraryExercise))?.let { return it }
    }
    return null
}

private fun sameGroups(a: MuscleUse, b: MuscleUse) = a.primary == b.primary && a.secondary == b.secondary && a.minor == b.minor

/**
 * Sets worked per head since [from], like [muscleSets]: warm-ups do not count, and a working set adds the head's share
 * (a round of a left and right exercise is one set).
 */
fun headSets(workouts: List<Workout>, from: LocalDateTime?, musclesOf: (String) -> MuscleUse): Map<Head, Double> {
    val sets = HashMap<Head, Double>()
    for (w in workouts) {
        if (from != null && (parseStrongDate(w.date) ?: continue) < from) continue
        for (b in w.blocks) {
            val n = b.workingCount
            if (n > 0) for ((head, share) in musclesOf(b.exercise).heads) sets[head] = (sets[head] ?: 0.0) + share * n
        }
    }
    return sets
}

/** [headSets] by side, credited as [muscleSetsBySide] credits a muscle. */
fun headSetsBySide(workouts: List<Workout>, from: LocalDateTime?, musclesOf: (String) -> MuscleUse): Map<Head, SideCredit> {
    val sets = HashMap<Head, SideCredit>()
    for (w in workouts) {
        if (from != null && (parseStrongDate(w.date) ?: continue) < from) continue
        for (b in w.blocks) {
            val n = sideCounts(b)
            if (n.left == 0.0 && n.right == 0.0) continue
            for ((head, share) in musclesOf(b.exercise).heads) {
                val had = sets[head]
                sets[head] = SideCredit((had?.left ?: 0.0) + share * n.left, (had?.right ?: 0.0) + share * n.right)
            }
        }
    }
    return sets
}

/**
 * The sets of a [group] that came from exercises naming none of its heads, so a page can show the
 * heads and "Other work" beside them. The heads do not add up to the group: an exercise that names
 * one head still counts for the whole group.
 */
fun otherWork(group: Muscle, workouts: List<Workout>, from: LocalDateTime?, musclesOf: (String) -> MuscleUse): Double {
    var sets = 0.0
    for (w in workouts) {
        if (from != null && (parseStrongDate(w.date) ?: continue) < from) continue
        for (b in w.blocks) {
            val n = b.workingCount
            if (n == 0.0) continue
            val use = musclesOf(b.exercise)
            val share = use.shares[group] ?: continue
            if (use.heads.keys.none { it.group == group }) sets += share * n
        }
    }
    return sets
}

/*
 * Fatigue and retained strength per head, for the Detailed Body page. They are worked out exactly as the group ones are, with a head
 * standing where a group stood: an exercise's heads and their shares ([MuscleUse.heads]) are its parts, each head keeps its own "normal
 * session", and an exercise that names no head gives none. A head never trained reads ready, and as strong as the floor.
 */

/** [fatigue] per head, 0 to 1, every head present. */
fun headFatigue(workouts: List<Workout>, now: LocalDateTime, musclesOf: (String) -> MuscleUse, loadOf: LoadOf = LOGGED_LOAD): Map<Head, Double> {
    val sum = headFatigueSum(workouts, now, musclesOf, loadOf, null)
    return Head.entries.associateWith { 1 - exp(-(sum[it] ?: 0.0)) }
}

/** [fatigueBySide] per head. */
fun headFatigueBySide(workouts: List<Workout>, now: LocalDateTime, musclesOf: (String) -> MuscleUse, loadOf: LoadOf = LOGGED_LOAD): Map<Head, SideCredit> {
    val left = headFatigueSum(workouts, now, musclesOf, loadOf, Side.LEFT)
    val right = headFatigueSum(workouts, now, musclesOf, loadOf, Side.RIGHT)
    return Head.entries.associateWith { SideCredit(1 - exp(-(left[it] ?: 0.0)), 1 - exp(-(right[it] ?: 0.0))) }
}

private fun headFatigueSum(workouts: List<Workout>, now: LocalDateTime, musclesOf: (String) -> MuscleUse, loadOf: LoadOf, side: Side?): Map<Head, Double> =
    fatigueSumOf(workouts, now, loadOf, side) { musclesOf(it).heads }

/** [lastTrained] per head: when an exercise naming it was last done with a working set. */
fun headLastTrained(workouts: List<Workout>, musclesOf: (String) -> MuscleUse): Map<Head, LocalDateTime> = lastTrainedOf(workouts, null) { musclesOf(it).heads.keys }

/** [retainedStrength] per head, every head present. */
fun headRetainedStrength(workouts: List<Workout>, now: LocalDateTime, musclesOf: (String) -> MuscleUse): Map<Head, Double> =
    retainedOf(Head.entries, headLastTrained(workouts, musclesOf), now)

/** [retainedStrengthBySide] per head. */
fun headRetainedStrengthBySide(workouts: List<Workout>, now: LocalDateTime, musclesOf: (String) -> MuscleUse): Map<Head, SideCredit> {
    val left = retainedOf(Head.entries, lastTrainedOf(workouts, Side.LEFT) { musclesOf(it).heads.keys }, now)
    val right = retainedOf(Head.entries, lastTrainedOf(workouts, Side.RIGHT) { musclesOf(it).heads.keys }, now)
    return Head.entries.associateWith { SideCredit(left.getValue(it), right.getValue(it)) }
}

/** The exercises that name [head], like [muscleBreakdown] but for one head: each set counts as the head's share. */
fun headBreakdown(workouts: List<Workout>, from: LocalDateTime?, musclesOf: (String) -> MuscleUse, head: Head): List<MuscleExercise> {
    val exercises = LinkedHashMap<String, MuscleExercise>()
    for (w in workouts) {
        if (from != null && (parseStrongDate(w.date) ?: continue) < from) continue
        for (b in w.blocks) {
            val n = b.workingSets
            val share = musclesOf(b.exercise).heads[head] ?: continue
            if (n == 0) continue
            val had = exercises[b.exercise]
            exercises[b.exercise] = MuscleExercise(b.exercise, (had?.sets ?: 0) + n, share, w.date, (had?.weighted ?: 0.0) + b.workingCount)
        }
    }
    return exercises.values.sortedByDescending { it.counted }
}
