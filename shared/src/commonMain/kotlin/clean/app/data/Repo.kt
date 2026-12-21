package clean.app.data

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import clean.core.DateCutoff
import clean.core.ForeignWeight
import clean.core.ImportFrom
import clean.core.cutByDate
import clean.core.importCutoff
import clean.core.newestDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import clean.core.time.now
import clean.core.ImportFile
import clean.core.ImportSource
import clean.core.MeasurementEntry
import clean.core.Muscle
import clean.core.MeasurementFile
import clean.core.Measurements
import clean.core.NamePair
import clean.core.NewBlock
import clean.core.similarNames
import clean.core.STANDARD_MEASUREMENTS
import clean.core.WorkoutCsv
import clean.core.parseForeign
import clean.core.toRows
import clean.core.IdRow
import clean.core.IsoRowPlan
import clean.core.WorkoutRow
import clean.app.currentMillis
import clean.core.renameInProgram
import clean.core.membersOf
import clean.core.reordered
import clean.core.ProgramTemplateRow
import clean.core.renamedPlaces
import clean.core.rewrittenRows
import clean.core.renameRows
import clean.core.restoreRows
import clean.core.withSidesMarker
import clean.core.rowsFor
import clean.core.impossibleDates
import clean.core.DateAmbiguity
import clean.core.DateOrder
import clean.core.TextEncoding
import clean.core.splitUnreadableDates
import clean.core.UNREADABLE_DATE_REASON
import clean.core.UNREADABLE_DAY
import clean.core.workoutDay
import clean.core.parseStrongDate

/** What an import would add, shown to the user before anything is written. */
data class WorkoutImport(
    val rows: List<WorkoutRow>, val workouts: Int, val alreadyThere: Int, val from: String?, val to: String?,
    /** What kind of file it was, how many of its exercises this profile has not logged, what was left out and why, and the weigh-ins to add. */
    val label: String = "", val newExercises: Int = 0, val skipped: Map<String, Int> = emptyMap(), val weights: List<ForeignWeight> = emptyList(),
    /** The new workouts dated on a day their month does not have, as written in the file (read as the month's last day, kept as written). */
    val impossible: List<String> = emptyList(),
    /** The start of the newest workout already stored (for "since my last workout here"), and the exercise names in [rows] this profile has not logged. */
    val newestStored: String? = null, val newNames: Set<String> = emptySet(),
    /** Said when the file was not UTF-8 and was read as Windows text, so the names with accents are to be checked. */
    val readAs: String? = null,
    /** Set when the file's dates read two ways (03/04/2026) and the user has not said which: [clean.core.DateAmbiguity.assumed] was used. */
    val dateAmbiguity: DateAmbiguity? = null,
    /** The first row left out for each reason in [skipped] (the date as the file wrote it, or the exercise and date), and how many of the file's workouts are skipped only because the profile has a workout that day at another start (IP-11, counted in [alreadyThere]). */
    val skippedExamples: Map<String, String> = emptyMap(), val sameDay: Int = 0,
    /** The exercise names this profile has logged, so a name chosen on the check page is judged new or not. */
    val stored: Set<String> = emptySet(),
)
/** [newestStored] maps a file name to the date of its newest stored entry, for "since my last entry here". */
class MeasurementImport(val files: List<MeasurementFile>, val newEntries: List<MeasurementEntity>, val alreadyThere: Int, val newestStored: Map<String, String> = emptyMap())

/**
 * [import] cut to the workouts [choice] keeps as of [today] (import from a date): whole workouts by their start, weigh-ins by their own date, rows as they
 * were read. "All" gives [import] itself.
 */
fun WorkoutImport.cutTo(choice: ImportFrom, today: LocalDate, picked: LocalDate?): WorkoutImport {
    val cutoff = importCutoff(choice, today, picked, newestStored) ?: return this
    val kept = cutByDate(rows, cutoff) { it.date }
    val dates = kept.map { it.date }.distinct()
    return copy(
        rows = kept, workouts = dates.size, from = dates.minOrNull(), to = dates.maxOrNull(), newExercises = kept.map { it.exerciseName }.filter { it in newNames }.distinct().size,
        weights = cutByDate(weights, cutoff) { it.date }, impossible = impossibleDates(dates),
    )
}

/** [import] with only the entries [choice] keeps; "since my last" is judged per file, against that file's newest stored entry. */
fun MeasurementImport.cutTo(choice: ImportFrom, today: LocalDate, picked: LocalDate?): MeasurementImport {
    if (choice == ImportFrom.ALL) return this
    val cutoffs = HashMap<String, DateCutoff?>()
    val kept = newEntries.filter { e -> cutoffs.getOrPut(e.file) { importCutoff(choice, today, picked, newestStored[e.file]) }?.keeps(e.date) ?: true }
    return MeasurementImport(files, kept, alreadyThere, newestStored)
}

class Repo(private val db: CleanDb) {
    val dao = db.dao()

    suspend fun createProfile(name: String): Long = db.withTransaction {
        val id = dao.insert(Profile(name = name))
        dao.insertFiles(STANDARD_MEASUREMENTS.map { (file, header) -> MeasurementFileEntity(profileId = id, name = file, header = header) })
        id
    }

    suspend fun deleteProfile(id: Long) = db.withTransaction {
        dao.deleteRows(id)
        dao.deleteMeasurements(id)
        dao.deleteFiles(id)
        dao.deleteSettings(id)
        dao.deleteTemplates(id)
        dao.deletePrograms(id)
        dao.removeAll(ProfileData.exactKeys(id))
        for (prefix in ProfileData.prefixKeys(id)) dao.removePrefix(prefix)
        dao.deleteProfileRow(id)
    }

    // --- Workouts ---

    /** A workout is the same workout if it starts at the same second, so importing a file twice adds nothing. */
    suspend fun previewWorkouts(profileId: Long, bytes: ByteArray): WorkoutImport = previewRows(profileId, WorkoutCsv.parse(bytes), ImportSource.STRONG.label)

    /** A Strong file goes the exact way above; any other recognised file is read by `parseForeign` into the same kind of rows. */
    suspend fun previewImport(profileId: Long, file: ImportFile, lbs: Boolean, dateOrder: DateOrder? = null): WorkoutImport = withContext(Dispatchers.Default) {
        val readAs = if (file.encoding == TextEncoding.WINDOWS_1252) "Read as Windows text, not UTF-8: check the letters with accents in the names" else null
        // A Strong file as Strong wrote it is read strictly (it then exports byte for byte); one changed on the way (saved through another app) loosely.
        if (file.source == ImportSource.STRONG) try { previewWorkouts(profileId, file.bytes) } catch (e: clean.core.CsvFormatException) {
            previewRows(profileId, clean.core.readStrongLoosely(file.text), ImportSource.STRONG.label, readAs = readAs)
        }
        else parseForeign(file.text, lbs, dateOrder = dateOrder).let { previewRows(profileId, toRows(it), file.source.label, it.skipped, it.weights, readAs, it.dateAmbiguity, it.skippedExamples) }
    }

    private suspend fun previewRows(
        profileId: Long, all: List<WorkoutRow>, label: String, leftOut: Map<String, Int> = emptyMap(), weights: List<ForeignWeight> = emptyList(),
        readAs: String? = null, dateAmbiguity: DateAmbiguity? = null, leftOutExamples: Map<String, String> = emptyMap(),
    ): WorkoutImport {
        // A row whose date is not a date would be stored and then break every screen that dates a workout (KB-1): left out, and said.
        val (rows, unreadable) = splitUnreadableDates(all)
        val skipped = if (unreadable == 0) leftOut else leftOut + (UNREADABLE_DATE_REASON to (leftOut[UNREADABLE_DATE_REASON] ?: 0) + unreadable)
        val examples = if (unreadable == 0 || UNREADABLE_DATE_REASON in leftOutExamples) leftOutExamples else leftOutExamples + (UNREADABLE_DATE_REASON to all.first { r -> parseStrongDate(r.date) == null }.date)
        // Only the days and the names are needed, so they are asked for alone (SP-6), not the whole table.
        val have = dao.datesNow(profileId).toHashSet()
        // IP-11 (Rohan, 2026-12-16): a workout on a day this profile already has one, at another start second, is the same session logged twice: already here.
        val haveDays = have.mapNotNullTo(HashSet()) { d -> workoutDay(d).takeIf { it != UNREADABLE_DAY } }
        val sameDay = rows.map { it.date }.distinct().count { it !in have && workoutDay(it) in haveDays }
        val fresh = rows.filter { it.date !in have && workoutDay(it.date) !in haveDays }
        val dates = fresh.map { it.date }.distinct()
        val known = dao.exerciseNamesNow(profileId).toHashSet()
        // A weigh-in is skipped when its day has one already.
        val weighed = dao.measurementDatesNow(profileId, "weight.csv").mapTo(HashSet()) { it.take(10) }
        val newNames = fresh.map { it.exerciseName }.filter { it !in known }.toSet()
        return WorkoutImport(
            fresh, dates.size, rows.map { it.date }.distinct().size - dates.size, dates.minOrNull(), dates.maxOrNull(),
            label, newNames.size, skipped, weights.filter { it.date.take(10) !in weighed }.distinctBy { it.date.take(10) },
            impossibleDates(dates), newestDate(have), newNames, readAs, dateAmbiguity, examples, sameDay, known,
        )
    }

    /** The names in [import] that look like an exercise this profile has or the library knows (I-049); empty when every name is plain. */
    suspend fun similarNamesIn(profileId: Long, import: WorkoutImport): List<NamePair> = withContext(Dispatchers.Default) {
        val stored = dao.exerciseNamesNow(profileId).toHashSet()
        val incoming = HashMap<String, Int>()
        for (row in import.rows) if (row.setOrder != "Note" && row.setOrder != "Rest Timer") incoming[row.exerciseName] = (incoming[row.exerciseName] ?: 0) + 1
        similarNames(incoming, stored)
    }

    /** [import] with the exercise names in [names] (the file's spelling to the one chosen) written in its rows; the file's other names are untouched. */
    suspend fun renameIncoming(profileId: Long, import: WorkoutImport, names: Map<String, String>): WorkoutImport {
        if (names.isEmpty()) return import
        val known = dao.exerciseNamesNow(profileId).toHashSet()
        val rows = import.rows.map { row -> names[row.exerciseName]?.let { row.copy(exerciseName = it) } ?: row }
        val newNames = rows.map { it.exerciseName }.filter { it !in known }.toSet()
        return import.copy(rows = rows, newExercises = newNames.size, newNames = newNames)
    }

    /**
     * Writes [import] and returns what it added, kept under kv `import.last:<profile>` (the one before is replaced) for Undo and Settings' Remove (IP-1).
     * Rows go in in chunks of 500 and [progress] hears each step with how far it is (0 to 1); the numbers of the workouts follow the insert, in the same transaction.
     */
    suspend fun commit(
        profileId: Long, import: WorkoutImport, now: LocalDateTime = LocalDateTime.now(),
        progress: (ImportStep, Float) -> Unit = { _, _ -> },
    ): ImportRecord = db.withTransaction {
        val entities = import.rows.map { RowEntity.of(profileId, it) }
        var done = 0
        for (chunk in entities.chunked(500)) {
            dao.insertRows(chunk)
            done += chunk.size
            progress(ImportStep.SAVING, done / entities.size.toFloat())
        }
        progress(ImportStep.NUMBERING, 0f)
        renumber(profileId)
        progress(ImportStep.NUMBERING, 1f)
        val weights = import.weights.map { MeasurementEntity(profileId = profileId, file = "weight.csv", date = it.date, value = Measurements.newText(it.kg)) }
        val ids = dao.insertMeasurements(weights)
        val days = import.rows.groupBy { it.date }.map { (date, rows) -> ImportedDay(date, fingerprint(rows), rows.count { it.setOrder != "Note" && it.setOrder != "Rest Timer" }) }
        val record = ImportRecord(
            now.asText(), import.label, days,
            weights.mapIndexed { i, w -> ImportedWeight(ids[i], w.date, w.value) },
        )
        dao.put(Kv(importLastKey(profileId), record.encode()))
        record
    }

    /** What the profile's last import added and what is still as it was written: the counts Remove would take out and the changed workouts it would keep; null with no record. */
    suspend fun previewRemoval(profileId: Long): ImportRemoval? = classify(profileId)?.let { it.removal }

    /** Takes out what the last import added and has not been changed since (the workouts as written, the weigh-ins as written), renumbers, and forgets the record. */
    suspend fun removeImport(profileId: Long): ImportRemoval? = db.withTransaction {
        val found = classify(profileId) ?: return@withTransaction null
        for (date in found.dates) dao.deleteWorkout(profileId, date)
        found.weightIds.chunked(500).forEach { dao.deleteMeasurementsById(it) }
        if (found.dates.isNotEmpty()) renumber(profileId)
        dao.remove(importLastKey(profileId))
        found.removal
    }

    private class Classified(val dates: List<String>, val weightIds: List<Long>, val removal: ImportRemoval)

    private suspend fun classify(profileId: Long): Classified? {
        val record = ImportRecord.decode(dao.get(importLastKey(profileId))) ?: return null
        val dates = ArrayList<String>()
        var sets = 0
        var kept = 0
        for (day in record.workouts) {
            val rows = dao.rowsOn(profileId, day.date)
            // Gone (deleted or moved by an edit) is neither removed nor counted; present but different was changed since.
            if (rows.isEmpty()) continue
            if (fingerprint(rows.map { it.toRow() }) == day.fingerprint) { dates += day.date; sets += day.sets } else kept++
        }
        val weights = record.weighIns.chunked(500).flatMap { dao.measurementsById(it.map { w -> w.id }) }
        val same = record.weighIns.associateBy { it.id }
        val weightIds = weights.filter { m -> same[m.id]?.let { it.date == m.date && it.value == m.value && m.profileId == profileId && m.file == "weight.csv" } == true }.map { it.id }
        return Classified(dates, weightIds, ImportRemoval(dates.size, sets, weightIds.size, kept))
    }

    /** Every stored row in order, for the exports that are not Strong's. */
    suspend fun rows(profileId: Long): List<WorkoutRow> = dao.rowsNow(profileId).map { it.toRow() }

    suspend fun exportWorkouts(profileId: Long): ByteArray {
        val rows = dao.rowsNow(profileId)
        return withContext(Dispatchers.Default) { WorkoutCsv.serialise(rows.map { it.toRow() }) }
    }

    /**
     * Saves a finished workout and removes the stored draft in one transaction, so a kill between the two
     * cannot leave a draft behind that would be finished (and saved) a second time. Rows identical to ones
     * already stored for [date] are not added again.
     */
    suspend fun saveWorkout(profileId: Long, date: String, name: String, durationSeconds: Long, blocks: List<NewBlock>, workoutNotes: String = "") = db.withTransaction {
        val rows = rowsFor(0, date, name, durationSeconds, blocks, workoutNotes).map { RowEntity.of(profileId, it) }
        fun RowEntity.content() = copy(id = 0, workoutNumber = "")
        val there = dao.rowsOn(profileId, date).map { it.content() }
        if (there != rows.map { it.content() }) {
            val newest = dao.newestDate(profileId)
            if (newest == null || newest < date) {
                // SP-1: a workout newer than every stored one takes the next number, which two light queries give; the whole-table pass is only for the other cases.
                val number = (dao.daysBefore(profileId, date) + 1).toString()
                dao.insertRows(rows.map { it.copy(workoutNumber = number) })
            } else {
                dao.insertRows(rows)
                renumber(profileId)
            }
        }
        dao.remove("draft:$profileId")
    }

    /**
     * Moves the blocks of [exercise] that open with the note [note] (compared without case or
     * surrounding spaces) to the exercise [to], by rewriting the exercise name on their rows. The
     * note itself stays where it is. Returns how many blocks moved.
     */
    suspend fun moveNoted(profileId: Long, exercise: String, note: String, to: String): Int = db.withTransaction {
        val changed = mutableListOf<RowEntity>()
        var moved = 0
        // A block is a run of rows of one exercise in one workout; a note after a set starts a new one.
        val block = mutableListOf<RowEntity>()
        fun close() {
            val opening = block.takeWhile { it.setOrder == "Note" }
            if (block.isNotEmpty() && block.first().exerciseName == exercise && opening.any { it.notes.trim().lowercase() == note }) {
                changed += block.map { it.copy(exerciseName = to) }
                moved++
            }
            block.clear()
        }
        for (row in dao.rowsNow(profileId)) {
            val last = block.lastOrNull()
            if (last != null && (last.date != row.date || last.exerciseName != row.exerciseName || (row.setOrder == "Note" && last.setOrder != "Note"))) close()
            block += row
        }
        close()
        changed.chunked(500).forEach { dao.updateRows(it) }
        moved
    }

    /**
     * Marks the [nth] block of [exercise] in the workout starting at [date] as left and right ([paired]), or takes the mark
     * off (docs/left-right.md): the marker row is the only row added or removed. The workout's rows are written again in the
     * same order (rows sort by date, then id, and a workout is the only one at its date), in one transaction. False, and
     * nothing done, when there is no such block or it is already so.
     */
    suspend fun markSides(profileId: Long, date: String, exercise: String, nth: Int, paired: Boolean): Boolean = db.withTransaction {
        val rows = withSidesMarker(dao.rowsOn(profileId, date).map { it.toRow() }, exercise, nth, paired) ?: return@withTransaction false
        dao.deleteWorkout(profileId, date)
        dao.insertRows(rows.map { RowEntity.of(profileId, it) })
        true
    }

    /**
     * Saves a correction of a finished workout (the Correct page): the workout that started at [oldDate] is replaced by these rows in
     * one transaction, and the correction kept for the page is dropped. The workout in progress, if any, is not touched.
     * False, and nothing done, when [date] is another workout's start: a workout is told apart by its start, so the two would merge (KB-2).
     */
    suspend fun correctWorkout(profileId: Long, oldDate: String, date: String, name: String, durationSeconds: Long, blocks: List<NewBlock>, workoutNotes: String): Boolean = db.withTransaction {
        if (date != oldDate && dao.rowsOn(profileId, date).isNotEmpty()) return@withTransaction false
        dao.deleteWorkout(profileId, oldDate)
        dao.insertRows(rowsFor(0, date, name, durationSeconds, blocks, workoutNotes).map { RowEntity.of(profileId, it) })
        renumber(profileId)
        dao.remove(correctionKey(profileId))
        dao.remove(correctionFromKey(profileId))
        true
    }

    // --- Programs: each edit is one transaction (KB-9) ---

    /** Makes [program] with [templates] as its copies, in the order given, and returns the program's id; all or nothing. */
    suspend fun importProgram(profileId: Long, program: ProgramEntity, templates: List<TemplateEntity>): Long = db.withTransaction {
        val id = dao.insert(program.copy(profileId = profileId))
        for (t in templates) dao.insert(t.copy(profileId = profileId, programId = id))
        id
    }

    /** Makes [made] a copy of the program [sourceId]: a copy of each of its templates, in order, linked to the one it copies. Null when the source is gone. */
    suspend fun copyProgram(profileId: Long, sourceId: Long, made: ProgramEntity): Long? = db.withTransaction {
        val have = dao.templatesNow(profileId)
        val id = dao.insert(made.copy(profileId = profileId))
        membersOf(have.map { it.row() }, sourceId).forEachIndexed { i, r ->
            have.firstOrNull { it.id == r.id }?.let { dao.insert(it.copy(id = 0, folder = "", programId = id, copyOf = it.id, position = i)) }
        }
        id
    }

    /** Deletes the program and its copies; the program stops being current when it was. */
    suspend fun deleteProgram(profileId: Long, id: Long) = db.withTransaction {
        if (dao.get(currentProgramKey(profileId))?.toLongOrNull() == id) dao.remove(currentProgramKey(profileId))
        dao.deleteProgramTemplates(id)
        dao.deleteProgram(id)
    }

    /** Moves the program's template [id] to place [to], reading the order as it is now. */
    suspend fun reorderProgram(profileId: Long, programId: Long, id: Long, to: Int) = db.withTransaction {
        val have = dao.templatesNow(profileId)
        val before = membersOf(have.map { it.row() }, programId).associate { it.id to it.position }
        for (r in reordered(have.map { it.row() }, programId, id, to)) if (before[r.id] != r.position) have.firstOrNull { it.id == r.id }?.let { dao.put(it.copy(position = r.position)) }
    }

    /** Takes the copy [id] out of its program and closes the gap in the order. */
    suspend fun removeFromProgram(profileId: Long, id: Long) = db.withTransaction {
        val have = dao.templatesNow(profileId)
        val gone = have.firstOrNull { it.id == id && it.programId != 0L } ?: return@withTransaction
        dao.deleteTemplate(id)
        membersOf(have.map { it.row() }, gone.programId).filter { it.id != id }.forEachIndexed { i, r -> if (r.position != i) have.firstOrNull { it.id == r.id }?.let { dao.put(it.copy(position = i)) } }
    }

    fun currentProgramKey(profileId: Long) = "programs.current:$profileId"

    /** Where a correction in progress is kept between starts of the app, and the workout as it was when it was opened. */
    fun correctionKey(profileId: Long) = "draft:correct:$profileId"
    fun correctionFromKey(profileId: Long) = "draft:correct0:$profileId"

    /**
     * Sets the Workout Notes field of every row of the workout starting at [date] to [note] and nothing else; returns the note it had
     * (the first non-empty one), or null when there is no such workout.
     */
    suspend fun setWorkoutNote(profileId: Long, date: String, note: String): String? = db.withTransaction {
        val rows = dao.rowsOn(profileId, date)
        if (rows.isEmpty()) return@withTransaction null
        dao.updateRows(rows.map { it.copy(workoutNotes = note) })
        rows.firstOrNull { it.workoutNotes.isNotEmpty() }?.workoutNotes ?: ""
    }

    /**
     * Returns the rows removed, exactly as stored, so [restoreWorkout] can put them back. B10 (Q16, KB-8, KB-12): in the same transaction the rows and the
     * workout's tag and gym go into "Recently deleted" (kept [RECENTLY_DELETED_DAYS] days) and the tag and gym keys leave the history, so a later workout at the
     * same start never inherits them.
     */
    suspend fun deleteWorkout(profileId: Long, date: String, now: Long = currentMillis()): List<RowEntity> = db.withTransaction {
        val removed = dao.rowsOn(profileId, date)
        if (removed.isNotEmpty()) {
            val tag = dao.get("tag:$profileId:$date")
            val gym = dao.get("gym:$profileId:$date")
            val kept = RecentlyDeleted.fromText(dao.get(RecentlyDeleted.key(profileId))).filter { !it.expired(now) && it.date != date }
            dao.put(Kv(RecentlyDeleted.key(profileId), RecentlyDeleted.toText(listOf(DeletedWorkout(now, tag, gym, removed)) + kept)))
            dao.removeAll(listOf("tag:$profileId:$date", "gym:$profileId:$date"))
        }
        dao.deleteWorkout(profileId, date)
        renumber(profileId)
        removed
    }

    /** The workouts [deleteWorkout] kept for [profileId] that are not gone yet, newest first; the ones older than 30 days are dropped from the record. */
    suspend fun recentlyDeleted(profileId: Long, now: Long = currentMillis()): List<DeletedWorkout> = db.withTransaction {
        val all = RecentlyDeleted.fromText(dao.get(RecentlyDeleted.key(profileId)))
        val live = all.filter { !it.expired(now) }
        if (live.size != all.size) { if (live.isEmpty()) dao.remove(RecentlyDeleted.key(profileId)) else dao.put(Kv(RecentlyDeleted.key(profileId), RecentlyDeleted.toText(live))) }
        live
    }

    /**
     * Puts back the workout that starts at [date] from "Recently deleted": the same rows with the same ids, its tag and gym, and the workouts numbered again.
     * False, and nothing changed, when it is gone (30 days) or a workout now starts at that time.
     */
    suspend fun restoreDeleted(profileId: Long, date: String, now: Long = currentMillis()): Boolean = db.withTransaction {
        val live = recentlyDeleted(profileId, now)
        val entry = live.firstOrNull { it.date == date } ?: return@withTransaction false
        if (dao.rowsOn(profileId, date).isNotEmpty()) return@withTransaction false
        dao.insertRows(entry.rows)
        entry.tag?.let { dao.put(Kv("tag:$profileId:$date", it)) }
        entry.gym?.let { dao.put(Kv("gym:$profileId:$date", it)) }
        renumber(profileId)
        val rest = live - entry
        if (rest.isEmpty()) dao.remove(RecentlyDeleted.key(profileId)) else dao.put(Kv(RecentlyDeleted.key(profileId), RecentlyDeleted.toText(rest)))
        true
    }

    /**
     * Deletes the plain template [id] of [profileId] and keeps it in "Recently deleted" for [RECENTLY_DELETED_DAYS] days (B10 gap, 2026-12-21), all in one
     * transaction. A template in a program is deleted and not kept (its program is its home). False when there is no such template.
     */
    suspend fun deleteTemplateKept(profileId: Long, id: Long, now: Long = currentMillis()): Boolean = db.withTransaction {
        val t = dao.templatesNow(profileId).firstOrNull { it.id == id } ?: return@withTransaction false
        if (t.programId == 0L) {
            val kept = RecentlyDeletedTemplates.fromText(profileId, dao.get(RecentlyDeletedTemplates.key(profileId))).filter { !it.expired(now) && it.template.id != id }
            dao.put(Kv(RecentlyDeletedTemplates.key(profileId), RecentlyDeletedTemplates.toText(listOf(DeletedTemplate(now, t)) + kept)))
        }
        dao.deleteTemplate(id)
        true
    }

    /** The templates [deleteTemplateKept] kept for [profileId] that are not gone yet, newest first; the ones older than 30 days are dropped from the record. */
    suspend fun recentlyDeletedTemplates(profileId: Long, now: Long = currentMillis()): List<DeletedTemplate> = db.withTransaction {
        val key = RecentlyDeletedTemplates.key(profileId)
        val all = RecentlyDeletedTemplates.fromText(profileId, dao.get(key))
        val live = all.filter { !it.expired(now) }
        if (live.size != all.size) { if (live.isEmpty()) dao.remove(key) else dao.put(Kv(key, RecentlyDeletedTemplates.toText(live))) }
        live
    }

    /** Puts back the template deleted as [id]: the same row (a new id when another template has taken that one), and it leaves the record. False when it is gone (30 days). */
    suspend fun restoreDeletedTemplate(profileId: Long, id: Long, now: Long = currentMillis()): Boolean = db.withTransaction {
        val live = recentlyDeletedTemplates(profileId, now)
        val entry = live.firstOrNull { it.template.id == id } ?: return@withTransaction false
        val taken = dao.templatesNow(profileId).any { it.id == id }
        dao.put(if (taken) entry.template.copy(id = 0) else entry.template)
        val rest = live - entry
        val key = RecentlyDeletedTemplates.key(profileId)
        if (rest.isEmpty()) dao.remove(key) else dao.put(Kv(key, RecentlyDeletedTemplates.toText(rest)))
        true
    }

    /**
     * Puts back rows [deleteWorkout] returned: the same text and the same ids, so the same order, and the workouts are
     * numbered again as for any save. False, and nothing done, if a workout now starts at that time.
     */
    suspend fun restoreWorkout(profileId: Long, rows: List<RowEntity>): Boolean = db.withTransaction {
        if (rows.isEmpty() || dao.rowsOn(profileId, rows.first().date).isNotEmpty()) return@withTransaction false
        dao.insertRows(rows)
        renumber(profileId)
        true
    }

    // --- Iso-Lateral Row history fix ---

    private fun isoFixKey(profileId: Long) = "draft:isofix:$profileId"

    /** What the fix wrote over, if it can still be undone. */
    suspend fun isoFixSaved(profileId: Long): IsoFixSaved? = IsoFixSaved.fromText(dao.get(isoFixKey(profileId)))

    /**
     * Writes [plan] in one transaction: every workout it names has its rows deleted and the planned rows inserted in order, and
     * the workouts are numbered as for any save. The rows as they were are kept under kv `draft:isofix:<profile>` for [undoIsoRowFix],
     * and kv `isofix.done:<profile>` marks the one-time fix as done.
     */
    suspend fun applyIsoRowFix(profileId: Long, plan: IsoRowPlan): IsoFixSaved = db.withTransaction {
        val originals = ArrayList<RowEntity>()
        for (fix in plan.workouts) {
            originals += dao.rowsOn(profileId, fix.date)
            dao.deleteWorkout(profileId, fix.date)
            dao.insertRows(fix.rows.map { r ->
                RowEntity(
                    profileId = profileId, workoutNumber = r.workoutNumber, date = r.date, workoutName = r.workoutName, durationSeconds = r.durationSeconds,
                    exerciseName = r.exerciseName, setOrder = r.setOrder, weightKg = r.weightKg, reps = r.reps, rpe = r.rpe,
                    distanceMeters = r.distanceMeters, seconds = r.seconds, notes = r.notes, workoutNotes = r.workoutNotes,
                )
            })
        }
        renumber(profileId)
        dao.put(Kv("isofix.done:$profileId", "1"))
        IsoFixSaved(originals).also { dao.put(Kv(isoFixKey(profileId), it.toText())) }
    }

    /** Puts [saved] back: the rows of those workouts as they were stored, and the done mark goes with the saved copy. */
    suspend fun undoIsoRowFix(profileId: Long, saved: IsoFixSaved) = db.withTransaction {
        for (date in saved.rows.map { it.date }.distinct()) dao.deleteWorkout(profileId, date)
        dao.insertRows(saved.rows)
        renumber(profileId)
        dao.remove("isofix.done:$profileId")
        dao.remove(isoFixKey(profileId))
    }

    // --- Renaming and merging an exercise ---

    /**
     * Gives the exercise [from] the name [to], at the user's request, in one transaction: the exercise-name text of every row
     * named exactly [from] (no trimming, no case folding), and everything else keyed by that name: its settings row (and
     * any exercise whose overall exercise it is), the progression scheme, the templates' blocks and the weekly program.
     * The workout in progress is the caller's. [merged] says [to] is an exercise already: its settings and progression stay,
     * and [from]'s are kept only in the log. [automatic] is the settings row to make for a plain rename of an exercise that had
     * none, so that it is logged and trains as before. The entry in the log (`draft:renames:<profile>`, newest first, 20 kept)
     * is what [undoRename] needs; nothing in the workout numbers or any stored number changes.
     */
    suspend fun renameExercise(profileId: Long, from: String, to: String, merged: Boolean, automatic: ExerciseSetting?, draft: Boolean, at: String): RenameEntry = db.withTransaction {
        // The rows.
        val stored = dao.rowsNow(profileId)
        val (renamed, ids) = renameRows(stored.map { IdRow(it.id, it.toRow()) }, from, to)
        val moved = ids.toHashSet()
        renamed.filter { it.id in moved }.map { RowEntity.of(profileId, it.row).copy(id = it.id) }.chunked(500).forEach { dao.updateRows(it) }
        val workouts = stored.filter { it.id in moved }.mapTo(HashSet()) { it.date }.size

        // The settings row, and the exercises grouped under [from].
        val all = dao.settingsNow(profileId).associateBy { it.name }
        val source = all[from]
        val target = all[to]
        val adopted = if (target != null) null else source ?: automatic
        if (adopted != null) dao.put(adopted.copy(profileId = profileId, name = to, overall = if (adopted.overall == from) to else adopted.overall))
        if (source != null) dao.deleteSetting(profileId, from)
        val regrouped = all.values.filter { it.name != from && it.overall == from }
        regrouped.forEach { dao.put(it.copy(overall = to)) }

        // The progression scheme: [to] keeps its own when it has one.
        val fromKey = "prog:$profileId:$from"
        val toKey = "prog:$profileId:$to"
        val progFrom = dao.get(fromKey)
        var progMoved = false
        if (progFrom != null) {
            if (dao.get(toKey) == null) {
                dao.put(Kv(toKey, progFrom))
                progMoved = true
            }
            dao.remove(fromKey)
        }

        // Left and right: the flag follows the name, [to] keeping its own when it has one.
        val sidesFromKey = "sides:$profileId:$from"
        val sidesToKey = "sides:$profileId:$to"
        val sidesFrom = dao.get(sidesFromKey)
        var sidesMoved = false
        if (sidesFrom != null) {
            if (dao.get(sidesToKey) == null) {
                dao.put(Kv(sidesToKey, sidesFrom))
                sidesMoved = true
            }
            dao.remove(sidesFromKey)
        }

        // The templates, block by block.
        val templates = dao.templatesNow(profileId).mapNotNull { t ->
            renameInBlocks(t.blocks, from, to)?.also { dao.put(t.copy(blocks = it)) }?.let { TemplateChange(t.id, t.blocks, it) }
        }

        // The weekly program's snapshots of what each training day was planned with.
        val programKey = "program:$profileId"
        val programBefore = dao.get(programKey)
        val programAfter = renameInProgram(programBefore, from, to)
        if (programAfter != null) dao.put(Kv(programKey, programAfter))

        val entry = RenameEntry(
            at, from, to, merged, ids, workouts,
            source?.toJson(), target?.toJson(), adopted != null, regrouped.map { it.name },
            progFrom, progMoved, templates, programBefore.takeIf { programAfter != null }, programAfter, draft,
            sidesFrom, sidesMoved, renamedPlaces(stored.map { IdRow(it.id, it.toRow()) }, ids),
        )
        dao.put(Kv(renameLogKey(profileId), RenameEntry.toText((listOf(entry) + readRenameLog(profileId)).take(RenameEntry.KEEP))))
        entry
    }

    /** The renames that can still be taken back, newest first. */
    suspend fun renameLog(profileId: Long): List<RenameEntry> = readRenameLog(profileId)

    /**
     * Takes [entry] back in one transaction: [from][RenameEntry.from] on exactly the rows that were renamed (those still named
     * [to][RenameEntry.to]; rows logged under the new name since were never in the entry and stay), the settings rows, grouping,
     * progression, templates and program as they were. A template or the program edited since is left as it is. Returns the
     * number of rows that got the old name back.
     */
    suspend fun undoRename(profileId: Long, entry: RenameEntry): Int = db.withTransaction {
        val now = dao.rowsNow(profileId)
        val idRows = now.map { IdRow(it.id, it.toRow()) }
        // Rows a later rewrite gave new ids are found by their place in the workout (KB-13).
        val ids = entry.rows + rewrittenRows(idRows, entry.rows, entry.places, entry.to)
        val back = restoreRows(idRows, ids, entry.from, entry.to)
        val wasTo = now.filter { it.exerciseName == entry.to }.mapTo(HashSet()) { it.id }
        val restored = back.filter { it.id in wasTo && it.row.exerciseName == entry.from }
        restored.map { RowEntity.of(profileId, it.row).copy(id = it.id) }.chunked(500).forEach { dao.updateRows(it) }

        // Settings: the row made for the new name goes (or is replaced by the one it had), the old one comes back.
        val all = dao.settingsNow(profileId).associateBy { it.name }
        for (name in entry.regrouped) all[name]?.takeIf { it.overall == entry.to }?.let { dao.put(it.copy(overall = entry.from)) }
        if (entry.wroteTo) {
            if (entry.settingTo != null) dao.put(settingFromJson(entry.settingTo)) else dao.deleteSetting(profileId, entry.to)
        }
        if (entry.settingFrom != null) dao.put(settingFromJson(entry.settingFrom))

        if (entry.progFrom != null) {
            dao.put(Kv("prog:$profileId:${entry.from}", entry.progFrom))
            if (entry.progMoved) dao.remove("prog:$profileId:${entry.to}")
        }
        if (entry.sidesFrom != null) {
            dao.put(Kv("sides:$profileId:${entry.from}", entry.sidesFrom))
            if (entry.sidesMoved) dao.remove("sides:$profileId:${entry.to}")
        }
        for (change in entry.templates) {
            val template = dao.templatesNow(profileId).firstOrNull { it.id == change.id }
            if (template != null && template.blocks == change.after) dao.put(template.copy(blocks = change.before))
        }
        if (entry.programBefore != null && dao.get("program:$profileId") == entry.programAfter) dao.put(Kv("program:$profileId", entry.programBefore))

        dao.put(Kv(renameLogKey(profileId), RenameEntry.toText(readRenameLog(profileId).filterNot { it.sameAs(entry) })))
        restored.size
    }

    // Under a `draft:` key, which the options flow leaves out: the log can be large, and nothing on screen watches it.
    private fun renameLogKey(profileId: Long) = "draft:renames:$profileId"
    private suspend fun readRenameLog(profileId: Long) = RenameEntry.listFrom(dao.get(renameLogKey(profileId)))

    /** [blocks] (a template's stored JSON) with [from] named [to], or null when no block names it. */
    private fun renameInBlocks(blocks: String, from: String, to: String): String? = runCatching {
        val array = JSONArray(blocks)
        var changed = false
        for (i in 0 until array.length()) {
            val block = array.getJSONObject(i)
            if (block.optString("exercise") == from) {
                block.put("exercise", to)
                changed = true
            }
        }
        if (changed) array.toString() else null
    }.getOrNull()

    /** Workout # is 1-based and ascending in date order. Rows that already say so are left alone. */
    private suspend fun renumber(profileId: Long) {
        var number = 0
        var date: String? = null
        val changed = mutableListOf<RowEntity>()
        for (row in dao.rowsNow(profileId)) {
            if (row.date != date) {
                date = row.date
                number++
            }
            if (row.workoutNumber != number.toString()) changed += row.copy(workoutNumber = number.toString())
        }
        changed.chunked(500).forEach { dao.updateRows(it) }
    }

    // --- Measurements ---

    suspend fun previewMeasurements(profileId: Long, bytes: ByteArray): MeasurementImport {
        val files = Measurements.readZip(bytes)
        val have = dao.measurementsNow(profileId).mapTo(HashSet()) { it.file to it.date }
        val all = files.flatMap { f -> f.entries.map { MeasurementEntity(profileId = profileId, file = f.name, date = it.date, value = it.value) } }
        val fresh = all.filter { (it.file to it.date) !in have }
        val newest = dao.measurementsNow(profileId).groupBy { it.file }.mapNotNull { (file, stored) -> newestDate(stored.map { it.date })?.let { file to it } }.toMap()
        return MeasurementImport(files, fresh, all.size - fresh.size, newest)
    }

    suspend fun commit(profileId: Long, import: MeasurementImport) = db.withTransaction {
        val known = dao.filesNow(profileId).mapTo(HashSet()) { it.name }
        dao.insertFiles(import.files.filter { it.name !in known }.map { MeasurementFileEntity(profileId = profileId, name = it.name, header = it.valueHeader) })
        dao.insertMeasurements(import.newEntries)
    }

    suspend fun exportMeasurements(profileId: Long, timeMillis: Long): ByteArray {
        val entries = dao.measurementsNow(profileId).groupBy { it.file }
        val files = dao.filesNow(profileId).map { f ->
            MeasurementFile(f.name, f.header, entries[f.name].orEmpty().map { MeasurementEntry(it.date, it.value) })
        }
        return withContext(Dispatchers.Default) { Measurements.writeZip(files, timeMillis) }
    }

    /** Strong stores values as 32-bit floats, which is where `73.30000305175781` comes from; new entries are written the same way ([Measurements.newText]). */
    suspend fun addMeasurement(profileId: Long, file: String, date: String, value: Double) =
        dao.insertMeasurements(listOf(MeasurementEntity(profileId = profileId, file = file, date = date, value = Measurements.newText(value))))
}

/** The template as programs read it. */
private fun TemplateEntity.row() = ProgramTemplateRow(id, name, programId, copyOf, position, programNote)
