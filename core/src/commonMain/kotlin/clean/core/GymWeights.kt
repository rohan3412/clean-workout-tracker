package clean.core

/** What an exercise is loaded with, for the weights a gym has: a barbell, a pair of dumbbells or a pin stack. */
enum class Gear { BARBELL, DUMBBELL, MACHINE }

/**
 * The gear of an exercise: [barbellFlag] is its own "uses a barbell" setting (1 yes, 0 no, -1 not set, then the name decides, as the plates line does);
 * otherwise the equipment the library writes in the name. Null when it is none of the three (bodyweight, cardio, anything unrecognised).
 */
fun gearOf(exercise: String, barbellFlag: Int = -1): Gear? {
    val name = exercise.lowercase()
    if (barbellFlag == 1 || (barbellFlag != 0 && "barbell" in name)) return Gear.BARBELL
    return when {
        "dumbbell" in name -> Gear.DUMBBELL
        "machine" in name || "cable" in name || "lever" in name || "smith" in name -> Gear.MACHINE
        else -> null
    }
}

/**
 * The weights a gym actually has, in the unit the lifter works in (kv `gym.db.kg` / `gym.stack.kg` / `gym.bar.kg`, and the same for `lb`):
 * the dumbbells that exist, the step of the pin stack, and whether a barbell's weights follow the plate kit. Nothing set is [NONE], which
 * changes no weight: stored numbers are never rewritten, and rounding happens only when a weight is suggested.
 */
data class GymWeights(val dumbbells: List<Double> = emptyList(), val stack: Double? = null, val kit: PlateKit? = null) {
    val isNone: Boolean get() = dumbbells.isEmpty() && stack == null && kit == null

    /** [weight] as the gym has it: the nearest dumbbell, pin or loadable bar weight (halves go up). A [gear] with nothing set, or none, keeps [weight]. */
    fun round(weight: Double, gear: Gear?): Double = when {
        weight <= 0 -> weight
        gear == Gear.DUMBBELL && dumbbells.isNotEmpty() -> dumbbells.minWithOrNull(compareBy<Double> { kotlin.math.abs(it - weight) }.thenByDescending { it })!!
        gear == Gear.MACHINE && stack != null -> maxOf(jRound(weight / stack) * stack, stack).clean()
        gear == Gear.BARBELL && kit != null -> nearestLoadable(weight, kit)
        else -> weight
    }

    /** The weight a step up or down from [weight] reaches, or null when the gym has nothing set for [gear] (the caller's own step then applies). Down from the lightest is 0; up from the heaviest stays. */
    fun step(weight: Double, up: Boolean, gear: Gear?): Double? = when {
        gear == Gear.DUMBBELL && dumbbells.isNotEmpty() ->
            if (up) dumbbells.firstOrNull { it > weight + EPS } ?: maxOf(dumbbells.last(), weight)
            else dumbbells.lastOrNull { it < weight - EPS } ?: 0.0
        gear == Gear.MACHINE && stack != null ->
            if (up) (kotlin.math.floor(weight / stack + EPS) + 1) * stack else maxOf(0.0, (kotlin.math.ceil(weight / stack - EPS) - 1) * stack)
        gear == Gear.BARBELL && kit != null -> loadableStep(weight, up, kit)
        else -> null
    }?.clean()

    companion object { val NONE = GymWeights() }
}

private const val EPS = 1e-6

/** Trims floating dust (31.250000000000004) to three decimals. */
private fun Double.clean(): Double = jRound(this * 1000) / 1000.0

private fun usablePlates(kit: PlateKit): List<Double> = kit.plates.filter { (_, n) -> n == null || n >= 2 }.keys.sorted()

private fun loadable(total: Double, kit: PlateKit): Boolean = loadPlates(total, kit)?.let { it.leftOver < 0.005 } == true

/** The weight nearest [total] that [kit] can make, the bar when [total] is under it. Halves go up. */
fun nearestLoadable(total: Double, kit: PlateKit): Double {
    val smallest = usablePlates(kit).firstOrNull() ?: return kit.bar
    if (total <= kit.bar) return kit.bar
    val load = loadPlates(total, kit) ?: return kit.bar
    val down = (total - load.leftOver).clean()
    if (load.leftOver < 0.005) return down
    var up: Double? = null
    var t = down
    for (i in 1..400) { t = (t + 2 * smallest).clean(); if (loadable(t, kit)) { up = t; break } }
    return if (up == null || total - down < up - total - EPS) down else up
}

private fun loadableStep(weight: Double, up: Boolean, kit: PlateKit): Double {
    val smallest = usablePlates(kit).firstOrNull() ?: return kit.bar
    var t = weight
    if (!up && weight <= kit.bar + EPS) return kit.bar
    for (i in 1..400) {
        t = (t + if (up) 2 * smallest else -2 * smallest).clean()
        if (t < kit.bar) return kit.bar
        if (loadable(t, kit)) return t
    }
    return weight
}

/**
 * The weights as typed or stored: numbers and ranges `a-b:s` (a to b in steps of s), separated by commas, spaces or new lines. Unreadable pieces
 * are left out. Sorted, without repeats, at most 200 weights.
 */
fun parseWeightList(text: String?): List<Double> {
    val out = LinkedHashSet<Double>()
    for (piece in text.orEmpty().split(',', ';', ' ', '\n', '\t')) {
        val p = piece.trim().replace("−", "-")
        if (p.isEmpty()) continue
        if ('-' in p.drop(1)) {
            val step = p.substringAfter(':', "").toDoubleOrNull()
            val range = p.substringBefore(':')
            val lo = range.substringBefore('-').toDoubleOrNull()
            val hi = range.substringAfter('-').toDoubleOrNull()
            if (step == null || lo == null || hi == null || step <= 0 || lo <= 0 || hi < lo || (hi - lo) / step > 400) continue
            var w = lo
            var n = 0
            while (w <= hi + EPS && n++ < 400) { out += w.clean(); w += step }
        } else p.toDoubleOrNull()?.takeIf { it > 0 && it < 10000 }?.let { out += it.clean() }
        if (out.size >= 200) break
    }
    return out.sorted().take(200)
}

/** The stored text of [weights]: sorted, comma separated; null (key removed) for none. */
fun encodeWeightList(weights: List<Double>): String? =
    weights.filter { it > 0 }.map { it.clean() }.distinct().sorted().takeIf { it.isNotEmpty() }?.joinToString(",") { shortNumber(it) }

/** The gym weights stored for a unit; [kit] is the plate kit, used only when the barbell switch is on. Unreadable values count as not set. */
fun parseGymWeights(dumbbells: String?, stack: String?, barOn: Boolean, kit: PlateKit): GymWeights =
    GymWeights(parseWeightList(dumbbells), stack?.toDoubleOrNull()?.takeIf { it > 0 }, kit.takeIf { barOn })

/** One line saying what a [weight] becomes, for the page's preview. */
fun gymPreview(weight: Double, gear: Gear, gym: GymWeights): String {
    val rounded = gym.round(weight, gear)
    val noun = when (gear) { Gear.DUMBBELL -> "dumbbell"; Gear.MACHINE -> "pin"; Gear.BARBELL -> "bar" }
    return if (rounded == weight) "A ${shortNumber(weight)} $noun is as it is." else "A ${shortNumber(weight)} $noun becomes ${shortNumber(rounded)}."
}
