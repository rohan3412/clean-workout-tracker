package clean.app.android

import clean.app.*
import clean.core.time.*
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import clean.app.data.CleanDb
import clean.app.data.open
import clean.app.data.Kv
import clean.core.AUTO_BACKUP_KEEP
import clean.core.AutoBackupFrequency
import clean.core.STRONG_DATE_FORMAT
import clean.core.autoBackupName
import clean.core.autoBackupTempName
import clean.core.isAutoBackupLeftover
import clean.core.isAutoBackupName
import clean.core.autoBackupsToDelete
import clean.core.autoBackupNote
import clean.core.autoBackupUnchanged
import kotlinx.datetime.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * The scheduled backup (N15, round 7; Settings, Data, "Automatic backup"). The user picks a folder once (Storage Access Framework,
 * `OpenDocumentTree`, with a persistable permission) and a frequency; WorkManager then runs [AutoBackupWorker] on the phone, daily or
 * weekly, which writes the same zip as the manual backup (`Backup.write`, without the imported animations, which are large and can be
 * brought back from their own zip) into the folder and keeps the newest [AUTO_BACKUP_KEEP]. Only files with the scheduled backup's own name
 * are ever deleted. The last success and the last error are kept in the database (kv) and shown quietly. Nothing here goes online.
 *
 * kv keys: `autobackup.folder` (the tree's Uri), `autobackup.freq` (`daily` or `weekly`; absent is off), `autobackup.last` (the start of the
 * last good backup, as a stored date), `autobackup.error` (what went wrong last time; absent when the last run was good).
 */
object AutoBackup {
    const val FOLDER = AutoBackupKeys.FOLDER
    const val FREQ = AutoBackupKeys.FREQ
    const val LAST = AutoBackupKeys.LAST
    const val ERROR = AutoBackupKeys.ERROR
    const val FINGERPRINT = AutoBackupKeys.FINGERPRINT
    private const val WORK = "auto-backup"

    /** Starts, changes or stops the schedule to match the frequency ([frequency] null is off). */
    fun schedule(context: Context, frequency: AutoBackupFrequency?) {
        val work = WorkManager.getInstance(context)
        if (frequency == null) {
            work.cancelUniqueWork(WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(frequency.days, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.HOURS).build()
        // Replaced only when the period changed, so opening Settings never pushes the next backup back.
        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /**
     * One backup into [dir]: the zip, then the older ones beyond [keep] taken away. Returns the name written. Blocking; call it off the main
     * thread. Throws with a sentence fit to show when the folder cannot be written.
     */
    fun backupInto(context: Context, dir: DocumentFile, now: LocalDateTime = LocalDateTime.now(), keep: Int = AUTO_BACKUP_KEEP, force: Boolean = false): String {
        if (!dir.exists() || !dir.isDirectory || !dir.canWrite()) throw IllegalStateException("The backup folder cannot be written to")
        // A damaged database is never written, so the five older backups stay as they are.
        Backup.requireSound(context)
        // What a run that was killed part way left (written under a temporary name) is cleared, and is never one of the files counted below.
        val listing = dir.listFiles().mapNotNull { f -> f.name?.let { it to f } }
        for ((name, file) in listing) if (isAutoBackupLeftover(name)) file.delete()
        // Two backups in the same minute would share a name: the second is not written.
        val name = autoBackupName(now)
        val existing = listing.filter { !isAutoBackupLeftover(it.first) }.toMap()
        // B10 (Q15): data that is the same as in the last backup (still in the folder) makes no new one, so an old backup is never rotated out for an identical copy.
        val fingerprint = Backup.fingerprint(context)
        val dao = CleanDb.open(context).dao()
        val note = runBlocking { dao.get(FINGERPRINT) }
        if (!force) existing.keys.filter(::isAutoBackupName).let { names -> if (autoBackupUnchanged(fingerprint, note, names)) return note!!.substringAfter('|') }
        if (name in existing) return name
        // Written under a temporary name, checked, and only then given its own (KB-7): a backup cut off by a kill or a flat battery never looks like a good one.
        val file = dir.createFile("application/zip", autoBackupTempName(name)) ?: throw IllegalStateException("The backup file could not be made in that folder")
        try {
            context.contentResolver.openOutputStream(file.uri, "wt")!!.use { writeZip(context, it, now) }
            context.contentResolver.openInputStream(file.uri)!!.use { if (!Backup.isWhole(it)) throw IllegalStateException("The backup that was written is not complete, so it was not kept. Older backups are untouched") }
            if (!file.renameTo(name)) throw IllegalStateException("The backup could not be given its name in that folder")
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        runBlocking { dao.put(Kv(FINGERPRINT, autoBackupNote(fingerprint, name))) }
        for (old in autoBackupsToDelete(existing.keys + name, keep)) existing[old]?.delete()
        return name
    }

    /** The name of the backup in [dir] that already holds the data as it is now, or null (B10: "Back up now" warns instead of writing a copy). Blocking. */
    fun sameAsLatest(context: Context, dir: DocumentFile): String? {
        val names = dir.listFiles().mapNotNull { it.name }.filter(::isAutoBackupName)
        val note = runBlocking { CleanDb.open(context).dao().get(FINGERPRINT) }
        return if (autoBackupUnchanged(Backup.fingerprint(context), note, names)) note!!.substringAfter('|') else null
    }

    /** Writes the zip; a seam for tests, which also make it fail or write something that is not a zip. */
    internal var writeZip: (Context, java.io.OutputStream, LocalDateTime) -> Unit = { context, out, now -> Backup.write(context, out, now = now) }

    /** How the chosen folder (the tree's Uri as stored) is opened. A seam for tests, which give a plain folder where the phone gives a document tree. */
    internal var openFolder: (Context, String) -> DocumentFile? = { context, tree ->
        // Round 57: without the phone's lasting permission for the folder every write fails, so that is said first, in words that say what to do.
        val uri = Uri.parse(tree)
        if (context.contentResolver.persistedUriPermissions.none { it.uri == uri && it.isWritePermission }) throw IllegalStateException(AutoBackupKeys.FOLDER_LOST)
        DocumentFile.fromTreeUri(context, uri)
    }

    /** Runs a backup into the chosen folder and records how it went. Blocking. */
    suspend fun run(context: Context): Boolean = attempt(context).let { it == null || it == AutoBackupKeys.SAME }

    /**
     * [run], saying why it failed: null when the backup was made, else the sentence kept as the error (Round 36: the "Back up now" button shows it). With no folder
     * chosen nothing is recorded and the sentence says so.
     */
    suspend fun attempt(context: Context, force: Boolean = false): String? {
        val dao = CleanDb.open(context).dao()
        val tree = dao.get(FOLDER)?.takeIf { it.isNotEmpty() } ?: return "No backup folder is chosen"
        return try {
            val dir = openFolder(context, tree) ?: throw IllegalStateException("The backup folder is not there any more")
            val now = LocalDateTime.now()
            // The data is the same as in the latest backup: nothing is written and the last-backup time stays that of the file (the scheduled run counts this as done; "Back up now" warns).
            if (!force && withContext(Dispatchers.IO) { sameAsLatest(context, dir) } != null) { dao.remove(ERROR); return AutoBackupKeys.SAME }
            withContext(Dispatchers.IO) { backupInto(context, dir, now, force = true) }
            dao.put(Kv(LAST, now.withNano(0).format(STRONG_DATE_FORMAT)))
            dao.remove(ERROR)
            null
        } catch (e: Exception) {
            // A permission refused part way (the folder's grant taken back) is said as the lost folder; anything else by its own sentence.
            val why = if (e is SecurityException) AutoBackupKeys.FOLDER_LOST else e.message?.takeIf { it.isNotBlank() } ?: "The backup could not be made"
            dao.put(Kv(ERROR, why))
            why
        }
    }
}
