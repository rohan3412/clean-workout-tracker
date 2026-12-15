package clean.core

/*
 * The one-time move from template folders, the Current split and the weekly Program to programs (Room version 9 to 10; docs/domain.md "Programs").
 * Pure: the database step reads what it needs into [MigrationInput], and writes what [planProgramMigration] answers. Nothing is lost: the folder
 * column, the `split.on` switch and the weekly Program stay as they were.
 */

/** A template as the migration reads it: [folder] is the old filing, empty for none. */
data class MigrationTemplate(val id: Long, val profileId: Long, val name: String, val folder: String)

/**
 * What the migration reads: the templates (any order; the order of ids is the order kept), whether the Current split switch was on (kv `split.on`,
 * one for the app) and each profile's stored weekly program ([ProgramVersion]s, from kv `program:<profileId>`).
 */
class MigrationInput(val templates: List<MigrationTemplate>, val splitOn: Boolean, val weekly: Map<Long, List<ProgramVersion>>)

/** A program to make: its [members] are the ids of the templates whose copies it holds, in order. */
data class PlannedProgram(val profileId: Long, val name: String, val description: String, val current: Boolean, val members: List<Long>)

/** The name the program made from a weekly Program is given. */
const val WEEKLY_PROGRAM_NAME = "Weekly program"

/**
 * Every non-empty folder becomes a program of that name (case as written) holding copies of its templates in id order; the plain originals stay.
 * The folder named [splitFolder] (the Current split, any case) is the current program when [MigrationInput.splitOn] was on. A profile's weekly
 * Program becomes a program of its templates in weekday order, each once ([ProgramDay.templateId], else the template the day was named for);
 * it is not current, since the weekly Program keeps working beside it until its screens go. A name already taken in the profile gets " (2)".
 */
fun planProgramMigration(input: MigrationInput, splitFolder: String): List<PlannedProgram> {
    val out = ArrayList<PlannedProgram>()
    for ((profile, all) in input.templates.groupBy { it.profileId }.entries.sortedBy { it.key }.map { it.key to it.value }) {
        val mine = all.sortedBy { it.id }
        val taken = HashSet<String>()
        fun unique(name: String): String {
            var n = name
            var k = 2
            while (!taken.add(n)) n = "$name ($k)".also { k++ }
            return n
        }
        for ((folder, list) in mine.filter { it.folder.isNotEmpty() }.groupBy { it.folder }) {
            val current = input.splitOn && folder.equals(splitFolder, ignoreCase = true)
            out += PlannedProgram(profile, unique(folder), "", current, list.map { it.id })
        }
        val days = input.weekly[profile]?.lastOrNull()?.days?.filterNotNull().orEmpty()
        val ids = days.mapNotNull { d -> (mine.firstOrNull { it.id == d.templateId } ?: mine.firstOrNull { it.name == d.label })?.id }.distinct()
        if (ids.isNotEmpty()) out += PlannedProgram(profile, unique(WEEKLY_PROGRAM_NAME), "Made from your weekly program, in weekday order.", false, ids)
    }
    // One current program per profile.
    val seen = HashSet<Long>()
    return out.map { if (it.current && !seen.add(it.profileId)) it.copy(current = false) else it }
}
