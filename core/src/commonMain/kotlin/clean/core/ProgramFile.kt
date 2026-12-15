package clean.core

/*
 * A program as one file to share (2026-12-15): its name, author, source, description and notes, and its templates with their exercises, sets and
 * reps. No weights of the user's go in: a template's values are written as reps only, and a weight in a file read is ignored. Text is kept exactly
 * as typed (never trimmed). Common code, so both platforms read and write the same file.
 */

/** A template of a program file: its [note] is the author's note for it in the program. */
data class SharedTemplate(val name: String, val note: String, val blocks: List<TemplateBlock>)

/** A program file's content. */
data class SharedProgram(
    val name: String, val author: String, val source: String, val description: String, val notes: String, val colour: String, val templates: List<SharedTemplate>,
)

/** A program file that cannot be read; the message says why, for the user. */
class ProgramFileException(message: String) : Exception(message)

/** The version [writeProgramFile] writes (the value of `clean_program`); a file with a higher one was made by a newer Clean. */
const val PROGRAM_FILE_VERSION = 1

fun writeProgramFile(p: SharedProgram): String {
    fun q(s: String) = Json.quote(s)
    val templates = p.templates.joinToString(",\n    ") { t ->
        val blocks = t.blocks.joinToString(",") { b ->
            val reps = b.targets.map { it?.reps?.toString() ?: "null" }
            "{\"exercise\":${q(b.exercise)},\"sets\":[${b.sets.joinToString(",") { q(it.letter) }}]" +
                (b.superset?.let { ",\"superset\":${q(it)}" } ?: "") +
                (if (reps.any { it != "null" }) ",\"reps\":[${reps.joinToString(",")}]" else "") + "}"
        }
        "{\"name\":${q(t.name)},\"note\":${q(t.note)},\"exercises\":[$blocks]}"
    }
    return "{\n  \"clean_program\":$PROGRAM_FILE_VERSION,\n  \"name\":${q(p.name)},\"author\":${q(p.author)},\"source\":${q(p.source)},\n" +
        "  \"description\":${q(p.description)},\"notes\":${q(p.notes)},\"colour\":${q(p.colour)},\n  \"templates\":[\n    $templates\n  ]\n}\n"
}

private fun bad(what: String): Nothing = throw ProgramFileException("That is not a Clean program file: $what")

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.text(key: String, required: Boolean = false, where: String = "the file"): String = when (val v = this[key]) {
    null -> if (required) bad("$where has no $key") else ""
    is String -> if (required && v.isEmpty()) bad("$where has an empty $key") else v
    else -> bad("$key in $where is not text")
}

@Suppress("UNCHECKED_CAST")
fun readProgramFile(text: String): SharedProgram {
    val root = try { Json.parse(text) } catch (e: CsvFormatException) { bad("it is not valid JSON") } catch (e: RuntimeException) { bad("it is not valid JSON") }
    val o = root as? Map<String, Any?> ?: bad("it does not hold a program")
    val version = o["clean_program"] ?: bad("it has no program version")
    val v = (version as? Double)?.takeIf { it == it.toInt().toDouble() }?.toInt() ?: bad("its version is not a whole number")
    if (v < 1) bad("its version is $v")
    if (v > PROGRAM_FILE_VERSION) throw ProgramFileException("This program was made by a newer version of Clean")
    val list = o["templates"] as? List<Any?> ?: bad("it has no list of templates")
    val templates = list.mapIndexed { i, t ->
        val where = "template ${i + 1}"
        val to = t as? Map<String, Any?> ?: bad("$where is not an object")
        val exercises = to["exercises"] as? List<Any?> ?: bad("$where has no exercises")
        SharedTemplate(to.text("name", true, where), to.text("note"), exercises.mapIndexed { n, e ->
            val at = "exercise ${n + 1} of $where"
            val eo = e as? Map<String, Any?> ?: bad("$at is not an object")
            val sets = (eo["sets"] as? List<Any?> ?: bad("$at has no sets")).map { s ->
                SetType.entries.firstOrNull { it.letter == s } ?: bad("$at has an unknown kind of set")
            }
            val reps = (eo["reps"] as? List<Any?>)?.map { r ->
                when (r) {
                    null -> null
                    is Double -> r.takeIf { it >= 0 && it == it.toInt().toDouble() }?.toInt() ?: bad("$at has reps that are not a whole number")
                    else -> bad("$at has reps that are not numbers")
                }
            }.orEmpty()
            if (reps.size > sets.size) bad("$at has more reps than sets")
            TemplateBlock(eo.text("exercise", true, at), sets, eo["superset"]?.let { eo.text("superset", where = at) }, tidyTargets(reps.map { it?.let { n -> SetTarget(null, n) } }))
        })
    }
    return SharedProgram(o.text("name", true), o.text("author"), o.text("source"), o.text("description"), o.text("notes"), o.text("colour"), templates)
}

/** [blocks] as a file carries them: no weights. */
fun withoutWeights(blocks: List<TemplateBlock>): List<TemplateBlock> = blocks.map { b -> b.copy(targets = tidyTargets(b.targets.map { t -> t?.reps?.let { SetTarget(null, it) } })) }
