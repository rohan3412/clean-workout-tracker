package clean.core

/*
 * Programs (2026-12-15, program revamp stage 1; docs/domain.md "Programs"). A program is a named, ordered set of templates; one is the current
 * program. The templates in a program are its own copies: the same name as the template they were made from and a link back to it, so editing
 * one never touches the other. Nothing here is stored but the rows the app already keeps (the program, its template rows, the current one);
 * what belongs to which program, and what comes next, is worked out from them and the workouts every time.
 */

/** A program's own fields. [colour] is a name from the app's list, empty for none; every text is kept exactly as typed. */
data class TrainingProgram(
    val id: Long, val name: String, val author: String = "", val source: String = "", val description: String = "", val notes: String = "", val colour: String = "",
)

/**
 * A template row as programs see it. [programId] is 0 for a plain template (in no program); a copy has the program it is in, the template it
 * was made from ([copyOf], 0 for a template made in the program or read from a file), its place in the program ([position], from 0) and the
 * author's [note] for it.
 */
data class ProgramTemplateRow(val id: Long, val name: String, val programId: Long = 0, val copyOf: Long = 0, val position: Int = 0, val note: String = "")

/** The templates of [programId] in the program's order (position, then age). */
fun membersOf(rows: List<ProgramTemplateRow>, programId: Long): List<ProgramTemplateRow> =
    if (programId == 0L) emptyList() else rows.filter { it.programId == programId }.sortedWith(compareBy({ it.position }, { it.id }))

/** The program's templates as the rotation reads them, in order. */
fun rotationOf(rows: List<ProgramTemplateRow>, programId: Long): List<TemplateRef> = membersOf(rows, programId).map { TemplateRef(it.id, it.name, "") }

/**
 * Up next inside a program: the template after the one done most recently (the order wraps), so starting any template of the program moves Up
 * next on to the one after it. None done yet gives the first. [skipped] templates are passed over unless that leaves none. A workout belongs to
 * a template by its name, which a copy shares with its source. Null for a program with no template.
 */
fun nextInProgram(order: List<TemplateRef>, workouts: List<Workout>, today: kotlinx.datetime.LocalDate, skipped: Set<Long> = emptySet()): NextTemplate? {
    if (order.isEmpty()) return null
    val last = HashMap<String, String>()
    for (w in workouts) if (w.date > (last[w.name] ?: "")) last[w.name] = w.date
    var anchor = -1
    var newest = ""
    for ((i, t) in order.withIndex()) last[t.name]?.let { if (it > newest) { newest = it; anchor = i } }
    val after = (1..order.size).map { (anchor + it).mod(order.size) }
    val index = after.firstOrNull { order[it].id !in skipped } ?: after.first()
    val next = order[index]
    return NextTemplate(next, last[next.name]?.let { "last done ${agoText(it.take(10), today)}" } ?: "never done", true)
}

// --- Copies ---

/** What adding a template to a program comes to: the new row (id 0 until it is stored), or why it cannot be added. */
sealed class CopyPlan {
    class Copy(val row: ProgramTemplateRow) : CopyPlan()
    class Refused(val why: String) : CopyPlan()
}

/**
 * The copy that adding the template [sourceId] to [programId] makes: the same name, [ProgramTemplateRow.copyOf] pointing at the template it was copied
 * from (a copy can itself be copied into another program), last in the program's order, no note. A program holds one template of a name, since
 * a workout carries only the name; the same name twice is refused. Whatever else the template holds (its exercises, sets and values) is copied by
 * the caller; from then on the two are separate.
 */
fun planCopy(rows: List<ProgramTemplateRow>, programId: Long, sourceId: Long): CopyPlan {
    val source = rows.firstOrNull { it.id == sourceId } ?: return CopyPlan.Refused("That template is gone")
    val members = membersOf(rows, programId)
    if (members.any { it.name == source.name }) return CopyPlan.Refused("This program already has ${source.name}")
    return CopyPlan.Copy(ProgramTemplateRow(0, source.name, programId, sourceId, (members.maxOfOrNull { it.position } ?: -1) + 1))
}

/** The plain template a copy came from, following copies of copies to the first; null for a template that is not a copy or whose source is deleted. */
fun originalOf(rows: List<ProgramTemplateRow>, id: Long): ProgramTemplateRow? {
    val byId = rows.associateBy { it.id }
    var at = byId[id] ?: return null
    val seen = HashSet<Long>()
    while (at.copyOf != 0L && seen.add(at.id)) at = byId[at.copyOf] ?: return null
    return at.takeIf { it.id != id }
}

/** The members of [programId] with [id] moved to place [to] of the order, every position renumbered from 0; unchanged when [id] is not a member. */
fun reordered(rows: List<ProgramTemplateRow>, programId: Long, id: Long, to: Int): List<ProgramTemplateRow> {
    val members = membersOf(rows, programId).toMutableList()
    val from = members.indexOfFirst { it.id == id }
    if (from < 0) return members.mapIndexed { i, m -> m.copy(position = i) }
    members.add(to.coerceIn(0, members.size - 1), members.removeAt(from))
    return members.mapIndexed { i, m -> m.copy(position = i) }
}

// --- Whose workout it is ---

/** The program an era was: found by id, or for an era written before programs had ids by its label, which is the program's name. */
fun programOfEra(programId: Long, label: String, programs: List<TrainingProgram>): TrainingProgram? =
    programs.firstOrNull { it.id == programId && programId != 0L } ?: programs.firstOrNull { it.name == label }

/**
 * The template rows an era read, one per name in [names] in that order: the copy in the era's program, else the plain template of that name, else
 * none. What the program PRs of an era read their exercise order from.
 */
fun templatesOfEra(programId: Long, label: String, names: Collection<String>, programs: List<TrainingProgram>, rows: List<ProgramTemplateRow>): List<ProgramTemplateRow> {
    val program = programOfEra(programId, label, programs)
    return names.mapNotNull { n -> program?.let { p -> rows.firstOrNull { it.programId == p.id && it.name == n } } ?: rows.firstOrNull { it.programId == 0L && it.name == n } }
}

/**
 * The template a workout of [name] done on [day] belongs to: the copy, in the program that was current that day, of that name; a workout outside
 * every era (before any program, or of a template the era did not hold) belongs to the plain template of that name. The era is read the way
 * program PRs read it ([programEras]). Null when no template of that name is left.
 */
fun templateOfWorkout(
    name: String, day: String, eras: List<ProgramEra>, programs: List<TrainingProgram>, rows: List<ProgramTemplateRow>,
): ProgramTemplateRow? {
    val era = eras.firstOrNull { it.start != null && day >= it.start && (it.end == null || day < it.end) && name in it.templates }
    return era?.let { templatesOfEra(it.programId, it.label, listOf(name), programs, rows).firstOrNull() } ?: rows.firstOrNull { it.programId == 0L && it.name == name }
}

/** The era entry for the program [program] as it stands: its name, and the names of the templates it holds in order. Null with no template (nothing is followed). */
fun eraOf(program: TrainingProgram, rows: List<ProgramTemplateRow>): EraEntry? =
    membersOf(rows, program.id).map { it.name }.takeIf { it.isNotEmpty() }?.let { EraEntry("", program.name, it, program.id) }
