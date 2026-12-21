package clean.app.data

import clean.app.plural
import clean.core.WorkoutRow
import clean.core.parseStrongDate
import kotlinx.datetime.LocalDateTime

/*
 * B5 stage 3 (audit IP-1, Rohan's choices 2026-12-16): what the last import into a profile added, so it can be taken back right after (Undo) and for
 * 7 days from Settings ("Last import ... Remove"). Kept in kv `import.last:<profile>`; one per profile, the next import replaces it. A workout is
 * remembered by its start and a fingerprint of its rows, a weigh-in by its id; Remove deletes only what is still exactly as it was imported.
 */

/** The steps an import goes through, in the words the progress sheet shows. */
enum class ImportStep(val label: String) {
    READING("Reading file"), CHECKING("Checking"), SAVING("Saving workouts"), NUMBERING("Numbering"), RECORDS("Working out your records"),
}

/** One imported workout: its start, a [fingerprint] of its rows when they were written, and how many sets it had. */
class ImportedDay(val date: String, val fingerprint: String, val sets: Int)

/** One imported weigh-in, as it was written. */
class ImportedWeight(val id: Long, val date: String, val value: String)

/** [whenText] is the local time of the import as `yyyy-MM-dd HH:mm:ss`. */
class ImportRecord(val whenText: String, val label: String, val workouts: List<ImportedDay>, val weighIns: List<ImportedWeight>) {
    fun encode(): String = buildString {
        append("v1\n").append(whenText).append('\n').append(label).append('\n')
        for (d in workouts) append("W\t").append(d.date).append('\t').append(d.fingerprint).append('\t').append(d.sets).append('\n')
        for (m in weighIns) append("M\t").append(m.id).append('\t').append(m.date).append('\t').append(m.value).append('\n')
    }

    companion object {
        fun decode(text: String?): ImportRecord? {
            val lines = text?.split('\n') ?: return null
            if (lines.size < 3 || lines[0] != "v1") return null
            val days = ArrayList<ImportedDay>()
            val weights = ArrayList<ImportedWeight>()
            for (line in lines.drop(3)) {
                val f = line.split('\t')
                when (f.firstOrNull()) {
                    "W" -> if (f.size == 4) days += ImportedDay(f[1], f[2], f[3].toIntOrNull() ?: 0)
                    "M" -> if (f.size == 4) weights += ImportedWeight(f[1].toLongOrNull() ?: continue, f[2], f[3])
                }
            }
            return ImportRecord(lines[1], lines[2], days, weights)
        }
    }
}

/** How long Settings keeps offering Remove. */
const val IMPORT_REMOVE_DAYS = 7

/** Whether an import made at [whenText] can still be removed from Settings at [now]. */
fun importRemovable(whenText: String, now: LocalDateTime): Boolean {
    val at = parseStrongDate(whenText) ?: return false
    fun seconds(t: LocalDateTime) = t.date.toEpochDays() * 86_400L + t.time.toSecondOfDay()
    return seconds(now) - seconds(at) < IMPORT_REMOVE_DAYS * 86_400L
}

/** What removing an import takes out ([workouts], their [sets], [weighIns]) and how many imported workouts are [kept] because they were changed since. */
class ImportRemoval(val workouts: Int, val sets: Int, val weighIns: Int, val kept: Int) {
    /** After the removal: "Removed 280 workouts; kept 7 you changed since". */
    fun said(): String =
        "Removed ${plural(workouts, "workout")}" + (if (weighIns > 0) " and ${plural(weighIns, "weigh-in")}" else "") + (if (kept > 0) "; kept $kept you changed since" else "")
}

fun importLastKey(profileId: Long) = "import.last:$profileId"

/** A fingerprint of the content of a workout's rows (not their stored number, which a later import or save renumbers): 64-bit FNV-1a over every field. */
fun fingerprint(rows: List<WorkoutRow>): String {
    var h = -0x340d631b7bdddcdbL // FNV offset basis
    fun mix(s: String) { for (c in s) { h = (h xor c.code.toLong()) * 0x100000001b3L }; h = (h xor 0x1F) * 0x100000001b3L }
    for (r in rows) for (s in listOf(r.date, r.workoutName, r.durationSeconds, r.exerciseName, r.setOrder, r.weightKg, r.reps, r.rpe, r.distanceMeters, r.seconds, r.notes, r.workoutNotes)) mix(s)
    return h.toULong().toString(16)
}

/** [this] as `yyyy-MM-dd HH:mm:ss`, the form Clean writes dates in. */
fun LocalDateTime.asText(): String {
    fun two(n: Int) = n.toString().padStart(2, '0')
    return "$date ${two(hour)}:${two(minute)}:${two(second)}"
}
