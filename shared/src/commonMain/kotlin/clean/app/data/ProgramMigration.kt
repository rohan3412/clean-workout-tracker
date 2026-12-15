package clean.app.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import clean.core.MigrationInput
import clean.core.MigrationTemplate
import clean.core.decodeEras
import clean.core.decodeProgram
import clean.core.encodeEras
import clean.core.planProgramMigration

/** The kv key of a profile's current program: its id; absent for none. */
fun currentProgramKey(profileId: Long) = "programs.current:$profileId"

/** The folder the Current split switch rotated through (`CURRENT_SPLIT` in the app, kept here so the migration never moves with it). */
private const val SPLIT_FOLDER = "Current split"

private inline fun <T> SQLiteConnection.query(sql: String, bind: (androidx.sqlite.SQLiteStatement) -> Unit = {}, row: (androidx.sqlite.SQLiteStatement) -> T): List<T> =
    prepare(sql).use { st ->
        bind(st)
        val out = ArrayList<T>()
        while (st.step()) out += row(st)
        out
    }

private fun SQLiteConnection.run(sql: String, bind: (androidx.sqlite.SQLiteStatement) -> Unit) = prepare(sql).use { st -> bind(st); st.step() }

/**
 * The data step of the version 10 migration (see `planProgramMigration`): every folder becomes a program holding copies of its templates (the
 * plain originals stay, with their folder), the Current split's folder is the current program when its switch was on, a weekly Program becomes a
 * program too. The era list is kept, with the program's id put on its last entry when that entry is the current program's, so renaming the program
 * later starts no era. `split.on`, the weekly Program and every era stay as they were.
 */
fun migrateToPrograms(connection: SQLiteConnection) {
    val templates = connection.query("SELECT id, profileId, name, folder FROM template ORDER BY id") { MigrationTemplate(it.getLong(0), it.getLong(1), it.getText(2), it.getText(3)) }
    if (templates.isEmpty()) return
    val splitOn = connection.query("SELECT value FROM kv WHERE `key` = 'split.on'") { it.getText(0) }.firstOrNull() == "on"
    val weekly = connection.query("SELECT `key`, value FROM kv WHERE `key` LIKE 'program:%'") { it.getText(0) to it.getText(1) }
        .mapNotNull { (key, value) -> key.removePrefix("program:").toLongOrNull()?.let { it to decodeProgram(value) } }.toMap()
    for (plan in planProgramMigration(MigrationInput(templates, splitOn, weekly), SPLIT_FOLDER)) {
        connection.run("INSERT INTO program (profileId, name, author, source, description, notes, colour) VALUES (?, ?, '', '', ?, '', '')") {
            it.bindLong(1, plan.profileId); it.bindText(2, plan.name); it.bindText(3, plan.description)
        }
        val id = connection.query("SELECT last_insert_rowid()") { it.getLong(0) }.single()
        for ((place, source) in plan.members.withIndex()) {
            connection.run("INSERT INTO template (profileId, name, blocks, folder, programId, copyOf, position, programNote) SELECT profileId, name, blocks, '', ?, id, ?, '' FROM template WHERE id = ?") {
                it.bindLong(1, id); it.bindLong(2, place.toLong()); it.bindLong(3, source)
            }
        }
        if (!plan.current) continue
        connection.run("INSERT OR REPLACE INTO kv (`key`, value) VALUES (?, ?)") { it.bindText(1, currentProgramKey(plan.profileId)); it.bindText(2, id.toString()) }
        val eraKey = "program.eras:${plan.profileId}"
        val eras = decodeEras(connection.query("SELECT value FROM kv WHERE `key` = ?", { it.bindText(1, eraKey) }) { it.getText(0) }.firstOrNull())
        val last = eras.lastOrNull() ?: continue
        if (last.programId == 0L && last.label == plan.name) {
            connection.run("INSERT OR REPLACE INTO kv (`key`, value) VALUES (?, ?)") { it.bindText(1, eraKey); it.bindText(2, encodeEras(eras.dropLast(1) + last.copy(programId = id))) }
        }
    }
}
