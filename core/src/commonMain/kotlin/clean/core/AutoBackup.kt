package clean.core

import clean.core.time.*
import kotlinx.datetime.LocalDateTime

/** How many scheduled backups are kept in the chosen folder; older ones are deleted after each new one. */
const val AUTO_BACKUP_KEEP = 10

/** How often the scheduled backup runs. [key] is what Settings stores; [days] is the period. */
enum class AutoBackupFrequency(val key: String, val label: String, val days: Long) {
    DAILY("daily", "Daily", 1), WEEKLY("weekly", "Weekly", 7);

    companion object {
        /** The frequency stored under [key]; null (the backup is off) for anything else. */
        fun of(key: String?): AutoBackupFrequency? = entries.firstOrNull { it.key == key }
    }
}

private const val PREFIX = "Clean auto backup "
private val STAMP = DatePattern("yyyy-MM-dd HHmm")
private val NAME = Regex("""Clean auto backup \d{4}-\d{2}-\d{2} \d{4}( \(\d+\))?\.zip""")

/** The name of the backup made at [now]: `Clean auto backup 2026-11-19 0930.zip`, which sorts by time. */
fun autoBackupName(now: LocalDateTime): String = PREFIX + now.format(STAMP) + ".zip"

/** Whether [name] is one a scheduled backup made (so anything else the user keeps in the folder is never touched). */
fun isAutoBackupName(name: String): Boolean = NAME.matches(name)

/** The temporary name a backup is written under before it is checked and given its own ([autoBackupName] less `.zip`, with `.tmp`; a provider may add `.zip` after it). */
fun autoBackupTempName(name: String): String = name.removeSuffix(".zip") + ".tmp"

/** Whether [name] is what a scheduled backup that was cut off left: its own prefix and `.tmp`, never a name [isAutoBackupName] accepts, so it is never kept or counted. */
fun isAutoBackupLeftover(name: String): Boolean = name.startsWith(PREFIX) && !isAutoBackupName(name) && ".tmp" in name

/**
 * The names to delete so that only the newest [keep] scheduled backups remain. Only names [isAutoBackupName] accepts count; the
 * newest are those that sort last, as the stamp in the name sorts by time.
 */
fun autoBackupsToDelete(names: Collection<String>, keep: Int = AUTO_BACKUP_KEEP): List<String> =
    names.filter(::isAutoBackupName).sortedDescending().drop(keep)

/** One table's rows as text (null for SQL null), in a fixed order, for [backupFingerprint]. */
class BackupTable(val name: String, val rows: List<List<String?>>)

/**
 * A fingerprint of the data a backup would hold: every table's rows and the carried files' names and sizes (B10, Q15). The backup's own bookkeeping
 * (kv keys starting `autobackup.`) is left out, so recording a backup never makes the data look changed. Two 64-bit FNV-1a hashes over a
 * length-prefixed stream, so cells that split differently differ.
 */
fun backupFingerprint(tables: List<BackupTable>, files: List<Pair<String, Long>>): String {
    var a = -3750763034362895579L // FNV offset basis
    var b = 7809847782465536322L
    fun feed(c: Char) {
        a = (a xor c.code.toLong()) * 1099511628211L
        b = (b xor (c.code.toLong() + 31)) * 6364136223846793005L
    }
    fun text(t: String) { for (c in (t.length.toString() + ":")) feed(c); for (c in t) feed(c) }
    for (t in tables) {
        feed('T'); text(t.name)
        for (row in t.rows) {
            if (t.name == "kv" && row.firstOrNull()?.startsWith("autobackup.") == true) continue
            feed('R')
            for (cell in row) if (cell == null) feed('N') else { feed('S'); text(cell) }
        }
    }
    for ((name, size) in files) { feed('F'); text(name); text(size.toString()) }
    return a.toULong().toString(16).padStart(16, '0') + b.toULong().toString(16).padStart(16, '0')
}

/** What is kept (kv `autobackup.fp`) after a backup: its fingerprint and name. */
fun autoBackupNote(fingerprint: String, name: String): String = "$fingerprint|$name"

/** Whether the data is the same as in the last backup [note] records, and that file is still in the folder ([names]); then no new backup is needed. */
fun autoBackupUnchanged(fingerprint: String, note: String?, names: Collection<String>): Boolean {
    val at = note?.indexOf('|') ?: return false
    if (at < 1) return false
    return note.substring(0, at) == fingerprint && note.substring(at + 1) in names
}
