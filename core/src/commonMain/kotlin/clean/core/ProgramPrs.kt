package clean.core

/*
 * Program PRs (2026-12-10, stage A; docs/domain.md "Program PRs"). Nothing here is stored except the era starts (`program.eras`):
 * which template a workout was done from, whether it followed it, its slots and the PRs against a slot are all worked out from the
 * workout rows, the templates as they are now and the eras, every time.
 */

/** A template as program PRs read it: its [name] (a workout carries it) and its exercises in order; an exercise's place in this list is its slot. */
data class SlotTemplate(val name: String, val exercises: List<String>)

/**
 * How a list of exercises done compares with a template's order. [slots] is parallel to the exercises given: the template place each stands in,
 * null for an exercise the template does not have. [follows] is the strict rule (Rohan, 2026-12-10: "not switching orders of exercises. But in
 * some cases, you could remove an exercise here or two"): the exercises done are in the template's order, any may be left out, and exercises
 * the template does not have come only after the last one it does (an extra in the middle, a replacement or a swap is a deviation). A card
 * split into runs (the same exercise twice in a row) is one place. Nothing in the template done is not following (nothing to count).
 */
data class SlotMatch(val follows: Boolean, val slots: List<Int?>)

fun matchSlots(done: List<String>, template: List<String>): SlotMatch {
    val slots = ArrayList<Int?>(done.size)
    var next = 0
    var follows = true
    var extra = false
    var matched = false
    var previous: String? = null
    var previousSlot: Int? = null
    for (e in done) {
        if (e == previous && previousSlot != null) { slots += previousSlot; continue }
        val at = (next until template.size).firstOrNull { template[it] == e }
        if (at != null) {
            if (extra) follows = false
            slots += at
            next = at + 1
            matched = true
        } else {
            slots += null
            // Done out of the template's order (a swap, or an exercise already used up), or a stranger before the last template exercise.
            if (e in template) follows = false else extra = true
        }
        previous = e
        previousSlot = at
    }
    return SlotMatch(follows && matched, slots)
}

/** [matchSlots] for a finished [workout]: blocks with no set are nothing; the result's slots are parallel to `workout.blocks` (null for those). */
fun slotsOf(workout: Workout, template: SlotTemplate): SlotMatch {
    val withSets = workout.blocks.indices.filter { workout.blocks[it].sets.isNotEmpty() }
    val match = matchSlots(withSets.map { workout.blocks[it].exercise }, template.exercises)
    val slots = MutableList<Int?>(workout.blocks.size) { null }
    withSets.forEachIndexed { i, b -> slots[b] = match.slots[i] }
    return SlotMatch(match.follows, slots)
}

// --- Eras ---

/**
 * One line of the stored list (`program.eras:<profileId>`): from [from] (`YYYY-MM-DD`) the program was [label] ("Current split", "Program", ...)
 * made of the templates [templates] (by name, as a workout carries it). No templates means the program was stopped on that day.
 */
data class EraEntry(val from: String, val label: String, val templates: List<String>, val programId: Long = 0) {
    val stopped: Boolean get() = templates.isEmpty()

    /**
     * Whether [other] is the same program as this one: by id when both have one (a rename changes the label, not the program), else by label (the
     * entries written before programs had ids, and a live program that has none).
     */
    fun sameProgram(other: EraEntry): Boolean = if (programId != 0L && other.programId != 0L) programId == other.programId else label == other.label
}

/** The `from` of the first entry written when a program was already followed before any era was kept: since the beginning of the log. */
const val ERA_BEGINNING = "0000-01-01"

/**
 * `2026-11-03|Current split|Push A,Pull A;2026-12-01||` (a stop has no label and no templates); `\` escapes `\ | ; ,`. A program with an id has it as a
 * fourth field (`2026-11-03|Current split|Push A,Pull A|4`); the entries written before programs had ids have three, and read as before.
 */
fun encodeEras(entries: List<EraEntry>): String = entries.joinToString(";") { e ->
    e.from + "|" + escape(e.label) + "|" + e.templates.joinToString(",") { escape(it) } + if (e.programId != 0L) "|${e.programId}" else ""
}

/** The entries [encodeEras] wrote, oldest first; one that cannot be read is dropped. */
fun decodeEras(text: String?): List<EraEntry> = text.orEmpty().split(';').mapNotNull { part ->
    val f = part.split('|')
    if ((f.size != 3 && f.size != 4) || f[0].length != 10) null
    else EraEntry(f[0], unescape(f[1]), if (f[2].isEmpty()) emptyList() else f[2].split(',').map(::unescape), f.getOrNull(3)?.toLongOrNull() ?: 0)
}.sortedBy { it.from }

/** [entries] with [entry] added at its day; the same program as the last entry changes nothing, another entry of the same day replaces it. */
fun withEra(entries: List<EraEntry>, entry: EraEntry): List<EraEntry> {
    val last = entries.lastOrNull()
    if (last != null && last.sameProgram(entry) && last.templates.toSet() == entry.templates.toSet()) return entries
    return entries.filter { it.from != entry.from } + entry
}

/**
 * A stretch of one program: from [start] (the day of the first workout done with the program's templates, null while there is none) to
 * [end] (the day the next program began, exclusive; null for the running one). [current] is the one running now.
 */
data class ProgramEra(val start: String?, val end: String?, val label: String, val templates: Set<String>, val current: Boolean, val programId: Long = 0)

/**
 * The eras, oldest first: one per stored entry that is a program, each starting at its first workout done with its templates (so setting a
 * split up, or switching to another, starts nothing until it is trained: Rohan, 2026-12-10), ending where the next entry begins. [live] is the
 * program as it stands now (null when none is followed): when the stored list does not end with it yet (a first run of the feature, or a change not
 * written yet) it is taken as an entry from the beginning when nothing is stored, else from [today]. [workouts] oldest first.
 */
fun programEras(entries: List<EraEntry>, live: EraEntry?, workouts: List<Workout>, today: String): List<ProgramEra> {
    val last = entries.lastOrNull()
    val configs = entries.toMutableList()
    if (live != null) {
        if (last == null || !last.sameProgram(live) || last.templates.toSet() != live.templates.toSet()) configs += live.copy(from = if (last == null) "" else today)
    } else if (last != null && !last.stopped) configs += EraEntry(today, "", emptyList())
    return configs.mapIndexedNotNull { i, c ->
        if (c.stopped) return@mapIndexedNotNull null
        val end = configs.getOrNull(i + 1)?.from
        val names = c.templates.toSet()
        val start = workouts.firstOrNull { it.day >= c.from && (end == null || it.day < end) && it.name in names }?.day
        val current = i == configs.lastIndex
        if (start == null && !current) null else ProgramEra(start, end, c.label, names, current, c.programId)
    }
}

// --- Program PRs ---

/** Where a workout stands against the template it carries the name of: whether it followed it and the slot of each block (null where none). */
data class WorkoutProgram(val template: String, val follows: Boolean, val slots: List<Int?>)

/** The key a slot's history is kept under. */
fun slotKey(template: String, slot: Int): String = "$template\u0000$slot"

/**
 * What one era's workouts came to: the program PR kinds of each following workout's sets ([kinds], by the workout's date, in the order of
 * `workout.blocks.flatMap { it.sets }` as [prsOf] gives them; absent for a workout that is not in the era, not of a template of it, or deviated),
 * the [links] of every workout of the era's templates, and the [bests] of each slot at the end of the era, which judge a set being logged now.
 */
class ProgramPrs(
    val kinds: Map<String, List<Set<PrKind>>>, val links: Map<String, WorkoutProgram>, val bests: Map<String, SidedBests>,
    /** The era these were worked out for (null for none), its program PRs as History counts them ([recordCount]) and, per slot ([slotKey]), the date of the last workout of the era that followed the template and did it. */
    val era: ProgramEra? = null, val prCount: Double = 0.0, val lastInSlot: Map<String, String> = emptyMap(),
) {
    companion object { val NONE = ProgramPrs(emptyMap(), emptyMap(), emptyMap()) }
}

/**
 * The program PRs of [era] over [workouts] (oldest first). A set is judged by the one rule the overall PRs use ([SidedBests.judge], so the kinds, the
 * rules for warm-ups, holds, left and right, bodyweight and RPE are the same) against the sets done at the same place: the same slot of the
 * same template, in workouts of the era that followed the template. The first time a slot is done in the era there is nothing to beat, so it sets
 * no program PR, and a kind only matched is not one; first-session greys are never made here. Templates are read as they are now, so a workout
 * done before a template's order was edited counts only while it still follows the order that stands (which is how editing a template's
 * order starts its slots fresh: the older workouts that no longer fit drop out).
 */
fun programPrsOf(
    workouts: List<Workout>,
    era: ProgramEra,
    templates: List<SlotTemplate>,
    rule: OneRm,
    loadTypeOf: (String) -> LoadType = { LoadType.NORMAL },
    bodyweightAt: (String) -> Double? = { null },
): ProgramPrs {
    val start = era.start ?: return ProgramPrs.NONE
    val byName = templates.filter { it.name in era.templates }.associateBy { it.name }
    if (byName.isEmpty()) return ProgramPrs.NONE
    val best = HashMap<String, SidedBests>()
    val kinds = HashMap<String, List<Set<PrKind>>>()
    val links = HashMap<String, WorkoutProgram>()
    val lastIn = HashMap<String, String>()
    var count = 0.0
    for (w in workouts) {
        if (w.day < start || (era.end != null && w.day >= era.end)) continue
        val template = byName[w.name] ?: continue
        val match = slotsOf(w, template)
        links[w.date] = WorkoutProgram(template.name, match.follows, match.slots)
        if (!match.follows) continue
        val first = w.blocks.runningFold(0) { n, b -> n + b.sets.size }
        val result = MutableList(first.last()) { emptySet<PrKind>() }
        val bodyweightOf = { type: LoadType -> if (type == LoadType.BODYWEIGHT || type == LoadType.ASSISTED) bodyweightAt(w.date) else null }
        for ((slot, blocks) in match.slots.withIndex().filter { it.value != null }.groupBy({ it.value!! }, { it.index })) {
            val exercise = template.exercises[slot]
            val flat = blocks.flatMap { b -> w.blocks[b].sets.indices.map { i -> (first[b] + i) to w.blocks[b].let { blk -> blk.sets[i].prSet() to blk.setSides[i] } } }
            val type = loadTypeOf(exercise)
            val key = slotKey(template.name, slot)
            val had = key in best
            lastIn[key] = w.date
            val judged = best.getOrPut(key) { SidedBests() }.judge(flat.map { it.second.first }, flat.map { it.second.second }, type, bodyweightOf(type), rule)
            if (had) for ((n, entry) in flat.withIndex()) result[entry.first] = judged[n].filterTo(LinkedHashSet()) { !it.matched && !it.first }
        }
        kinds[w.date] = result
        count += recordCount(w, result)
    }
    // Settled once, here, so a set judged later (read only) never has a side to bring up to date.
    best.values.forEach { it.right }
    return ProgramPrs(kinds, links, best, era, count, lastIn)
}

/**
 * The program PRs of the running era, or none: with the switch [on] off, with no program followed ([live] null), or before its first workout.
 * [entries] are the stored eras, [live] the program as it stands now, [templates] every template as it is now.
 */
fun programPrsNow(
    on: Boolean, workouts: List<Workout>, entries: List<EraEntry>, live: EraEntry?, templates: List<SlotTemplate>, today: String, rule: OneRm,
    loadTypeOf: (String) -> LoadType = { LoadType.NORMAL }, bodyweightAt: (String) -> Double? = { null },
): ProgramPrs {
    if (!on || live == null) return ProgramPrs.NONE
    val era = programEras(entries, live, workouts, today).firstOrNull { it.current } ?: return ProgramPrs.NONE
    return programPrsOf(workouts, era, templates, rule, loadTypeOf, bodyweightAt)
}

/**
 * What a set being logged now would earn against its slot ([ProgramPrs.bests] after the running era), committing nothing: [sets] are the
 * ticked sets of one card with their [sides], the card's slot in [template]. Empty when the slot has no history yet in the era.
 */
fun liveProgramKinds(
    prs: ProgramPrs, template: String, slot: Int, sets: List<PrSet>, sides: List<Side?>, loadType: LoadType, bodyweight: Double?, rule: OneRm,
): List<Set<PrKind>> {
    val bests = prs.bests[slotKey(template, slot)] ?: return sets.map { emptySet() }
    return bests.judge(sets, sides, loadType, bodyweight, rule, commit = false).map { k -> k.filterTo(LinkedHashSet()) { !it.matched && !it.first } }
}

/**
 * How many program PRs [workout] has that are no overall PR, counted as [recordCount] counts (a round of a left and right block is one): the
 * extra the History card names beside its (overall-only) count. A kind that is also an overall record is already in that count, as the
 * combined badge on the workout's page.
 */
fun programOnlyCount(workout: Workout, overall: List<Set<PrKind>>, program: List<Set<PrKind>>): Double {
    var at = 0
    var total = 0.0
    for (b in workout.blocks) for (set in b.sets) {
        val mine = overall.getOrNull(at)?.filter { !it.matched }?.toSet().orEmpty()
        total += b.weightOf(set) * (program.getOrNull(at)?.count { it !in mine } ?: 0)
        at++
    }
    return total
}

// --- Stage B (2026-12-10): Previous from the same slot, the Program page, the chart scopes ---

/** The date of the last workout of the running era that followed [template] and did its [slot], or null when the slot has no history in the era yet (then Previous falls back to the overall last time). */
fun previousInSlot(prs: ProgramPrs, template: String, slot: Int): String? = prs.lastInSlot[slotKey(template, slot)]

/** Where [exercise] stands in the templates of [era]: the (template name, slot) of every place it has, in the order of [templates]. */
fun exerciseSlots(templates: List<SlotTemplate>, era: ProgramEra, exercise: String): List<Pair<String, Int>> =
    templates.filter { it.name in era.templates }.flatMap { t -> t.exercises.withIndex().filter { it.value == exercise }.map { t.name to it.index } }

/** The chart and History scope "This program" (see [scopedWorkouts]); "" is All, anything else is a [slotKey]. */
const val SCOPE_PROGRAM = "program"

/**
 * The workouts an exercise's Charts and History tabs draw for [scope]: all of them, those of the running era done from a template of its program
 * ("This program"), or those of the era that followed one template and did the slot ("This slot"). Only selects; nothing is stored or changed.
 */
fun scopedWorkouts(workouts: List<Workout>, scope: String, prs: ProgramPrs): List<Workout> = when {
    scope.isEmpty() -> workouts
    scope == SCOPE_PROGRAM -> workouts.filter { it.date in prs.links }
    else -> {
        val at = scope.split('\u0000')
        val template = at[0]
        val slot = at.getOrNull(1)?.toIntOrNull()
        workouts.filter { w -> prs.links[w.date]?.let { it.follows && it.template == template && slot in it.slots } == true }
    }
}

/** One slot of one era for the Program page: its place, the exercise there and the best set done there by workouts that followed the template ([date] is that workout's). */
data class SlotBest(val template: String, val slot: Int, val exercise: String, val best: SetItem, val date: String)

/** What one era came to: its workouts of its templates, how many followed them, its program PRs as History counts them, and the best set of each slot. */
data class EraSummary(val era: ProgramEra, val workouts: Int, val following: Int, val prCount: Double, val slots: List<SlotBest>) {
    val offProgram: Int get() = workouts - following
}

/** [EraSummary] of each of [eras] (oldest first, as [programEras] gives them; ones that never started are left out), the way [programPrsOf] reads each. */
fun eraSummaries(
    workouts: List<Workout>, eras: List<ProgramEra>, templates: List<SlotTemplate>, rule: OneRm,
    loadTypeOf: (String) -> LoadType = { LoadType.NORMAL }, bodyweightAt: (String) -> Double? = { null },
    /** The templates an era reads its order from (the copies of its program, see [templatesOfEra]); [templates] for every era when not given. */
    templatesOf: (ProgramEra) -> List<SlotTemplate> = { templates },
): List<EraSummary> = eras.filter { it.start != null }.map { era ->
    val templates = templatesOf(era)
    val prs = programPrsOf(workouts, era, templates, rule, loadTypeOf, bodyweightAt)
    val byDate = HashMap<String, Workout>()
    for (w in workouts) if (w.date in prs.links) byDate[w.date] = w
    val sets = LinkedHashMap<Pair<String, Int>, MutableList<Pair<SetItem, String>>>()
    for (w in workouts) {
        val link = prs.links[w.date]?.takeIf { it.follows } ?: continue
        for ((b, slot) in link.slots.withIndex()) if (slot != null) for (s in w.blocks[b].sets) if (s.type != SetType.WARMUP) sets.getOrPut(link.template to slot) { ArrayList() } += s to w.date
    }
    val slots = templates.filter { it.name in era.templates }.flatMap { t ->
        t.exercises.indices.mapNotNull { slot ->
            val done = sets[t.name to slot] ?: return@mapNotNull null
            val best = bestSetOf(done.map { it.first }) ?: return@mapNotNull null
            SlotBest(t.name, slot, t.exercises[slot], best, done.first { it.first === best }.second)
        }
    }
    EraSummary(era, prs.links.size, prs.links.values.count { it.follows }, prs.prCount, slots)
}
