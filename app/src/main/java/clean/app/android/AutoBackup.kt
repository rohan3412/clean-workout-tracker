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
import clean.core.BackupNames
import clean.core.OLD_LOOSE_NAMES
import clean.core.WHOLE_NAMES
import clean.core.WHOLE_BACKUP_FOLDER
import clean.core.PROFILE_JSON
import clean.core.profileNames
import clean.core.backupFolderName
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
     * One backup into [dir] (the whole app, under the old loose name; the rules' seam and the old layout): see [backupZip].
     */
    fun backupInto(context: Context, dir: DocumentFile, now: LocalDateTime = LocalDateTime.now(), keep: Int = AUTO_BACKUP_KEEP, force: Boolean = false): String =
        backupZip(context, dir, now, keep, force, OLD_LOOSE_NAMES, null, FINGERPRINT).first

    /**
     * One backup into [dir]: the zip (the whole app, or one profile's when [profile] is given), then the older ones beyond [keep] taken away. Returns the
     * name, and whether a file was written: data the same as in the last backup (still in [dir]) writes nothing, so an old backup is never rotated out for an
     * identical copy (B10, Q15) unless [force]. [fpKey] is the kv key that holds the last fingerprint of this folder. Blocking; call it off the main
     * thread. Throws with a sentence fit to show when the folder cannot be written.
     */
    internal fun backupZip(context: Context, dir: DocumentFile, now: LocalDateTime, keep: Int, force: Boolean, names: BackupNames, profile: Long?, fpKey: String, omit: Backup.Omit = Backup.Omit.read(context)): Pair<String, Boolean> {
        if (!dir.exists() || !dir.isDirectory || !dir.canWrite()) throw IllegalStateException("The backup folder cannot be written to")
        // A damaged database is never written, so the older backups stay as they are.
        Backup.requireSound(context)
        // What a run that was killed part way left (written under a temporary name) is cleared, and is never one of the files counted below.
        val listing = dir.listFiles().mapNotNull { f -> f.name?.let { it to f } }
        for ((name, file) in listing) if (isAutoBackupLeftover(name)) file.delete()
        // Two backups in the same minute share a name: when the data is not the same as in the first, the newer one takes its place (after it is written and checked).
        val name = names.make(now)
        val existing = listing.filter { !isAutoBackupLeftover(it.first) }.toMap()
        val fingerprint = Backup.fingerprint(context, profile, omit)
        val dao = CleanDb.open(context).dao()
        val note = runBlocking { dao.get(fpKey) }
        if (!force && autoBackupUnchanged(fingerprint, note, existing.keys.filter(names.matches))) return note!!.substringAfter('|') to false
        // Written under a temporary name, checked, and only then given its own (KB-7): a backup cut off by a kill or a flat battery never looks like a good one.
        val file = dir.createFile("application/zip", autoBackupTempName(name)) ?: throw IllegalStateException("The backup file could not be made in that folder")
        try {
            context.contentResolver.openOutputStream(file.uri, "wt")!!.use { if (profile == null) writeZip(context, it, now) else Backup.writeProfile(context, it, profile, now, omit) }
            context.contentResolver.openInputStream(file.uri)!!.use { if (!Backup.isWhole(it)) throw IllegalStateException("The backup that was written is not complete, so it was not kept. Older backups are untouched") }
            existing[name]?.delete()
            if (!file.renameTo(name)) throw IllegalStateException("The backup could not be given its name in that folder")
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        runBlocking { dao.put(Kv(fpKey, autoBackupNote(fingerprint, name))) }
        for (old in autoBackupsToDelete(existing.keys + name, keep, names.matches)) existing[old]?.delete()
        return name to true
    }

    /**
     * The scheduled or "Back up now" backup into the chosen folder [root] (B10, Q15): each profile into its own subfolder, `<root>/<Profile>/Clean <name> <stamp>.zip`
     * (the folder is found by the `uuid` in its `profile.json`, renamed when the profile was, and never made twice for one profile), and the whole app into
     * `<root>/All profiles/`. Each folder keeps the newest [keep] and writes nothing when its data is as it was. A profile that fails does not stop the others; the
     * failures are raised together at the end. Files already loose in [root] (the single-folder layout) are never touched or counted. Returns the names written.
     */
    fun backupAll(context: Context, root: DocumentFile, now: LocalDateTime = LocalDateTime.now(), keep: Int = AUTO_BACKUP_KEEP, force: Boolean = false): List<String> {
        if (!root.exists() || !root.isDirectory || !root.canWrite()) throw IllegalStateException("The backup folder cannot be written to")
        val dao = CleanDb.open(context).dao()
        val omit = Backup.Omit.read(context)
        // A profile left out in Settings gets no folder written to; the folder it already has stays as it is.
        val profiles = runBlocking { dao.profilesNow() }.filter { it.id !in omit.profiles }
        val wrote = ArrayList<String>()
        val failed = ArrayList<String>()
        for (p in profiles) {
            try {
                val uuid = Backup.identity(context, p.id)
                val dir = profileFolder(context, root, p.id, uuid, p.name)
                val (name, written) = backupZip(context, dir, now, keep, force, profileNames(p.name), p.id, "$FINGERPRINT:$uuid", omit)
                if (written) wrote += name
            } catch (e: Exception) {
                failed += "${p.name}: ${e.message ?: "could not be backed up"}"
            }
        }
        try {
            val whole = root.findFile(WHOLE_BACKUP_FOLDER)?.takeIf { it.isDirectory } ?: root.createDirectory(WHOLE_BACKUP_FOLDER) ?: throw IllegalStateException("The folder for the whole-app backups could not be made")
            val (name, written) = backupZip(context, whole, now, keep, force, WHOLE_NAMES, null, "$FINGERPRINT:all", omit)
            if (written) wrote += name
        } catch (e: Exception) {
            failed += "All profiles: ${e.message ?: "could not be backed up"}"
        }
        if (failed.isNotEmpty()) throw IllegalStateException(failed.joinToString(". "))
        return wrote
    }

    /** One profile's backup into its own folder now (the profile's menu and Delete's "Back up first"); null when it worked or its data was already backed up, else the sentence that says why not. */
    suspend fun attemptProfile(context: Context, id: Long): String? {
        val dao = CleanDb.open(context).dao()
        val tree = dao.get(FOLDER)?.takeIf { it.isNotEmpty() } ?: return "No backup folder is chosen. Choose one in Settings, Backup"
        return try {
            val root = openFolder(context, tree) ?: throw IllegalStateException("The backup folder is not there any more")
            withContext(Dispatchers.IO) {
                val p = dao.profilesNow().firstOrNull { it.id == id } ?: throw IllegalStateException("That profile is not on this phone")
                val uuid = Backup.identity(context, id)
                backupZip(context, profileFolder(context, root, id, uuid, p.name), LocalDateTime.now(), AUTO_BACKUP_KEEP, false, profileNames(p.name), id, "$FINGERPRINT:$uuid", Backup.Omit.NONE)
            }
            null
        } catch (e: Exception) {
            if (e is SecurityException) AutoBackupKeys.FOLDER_LOST else e.message?.takeIf { it.isNotBlank() } ?: "The backup could not be made"
        }
    }

    /**
     * The folder of profile [id] inside [root]: the one whose `profile.json` has [uuid], renamed to the profile's present name when it can be (a provider that
     * refuses keeps the old name, and the old folder is still the one used); else a new one with its `profile.json`.
     */
    private fun profileFolder(context: Context, root: DocumentFile, id: Long, uuid: String, name: String): DocumentFile {
        val dirs = root.listFiles().filter { it.isDirectory && it.name != null && it.name != WHOLE_BACKUP_FOLDER }
        val mine = dirs.firstOrNull { d -> readIdentity(context, d) == uuid }
        if (mine != null) {
            val wanted = backupFolderName(name, dirs.filter { it.uri != mine.uri }.mapNotNull { it.name })
            if (mine.name != wanted) mine.renameTo(wanted)
            writeIdentity(context, mine, id, uuid, name)
            return mine
        }
        val folder = root.createDirectory(backupFolderName(name, dirs.mapNotNull { it.name })) ?: throw IllegalStateException("The folder for this profile's backups could not be made")
        writeIdentity(context, folder, id, uuid, name)
        return folder
    }

    private fun readIdentity(context: Context, dir: DocumentFile): String? = readProfileJson(context, dir, "uuid")

    private fun readProfileJson(context: Context, dir: DocumentFile, field: String): String? = runCatching {
        val f = dir.findFile(PROFILE_JSON) ?: return null
        org.json.JSONObject(context.contentResolver.openInputStream(f.uri)!!.use { it.readBytes().decodeToString() }).getString(field)
    }.getOrNull()

    /**
     * Every backup in the chosen folder [tree] for the in-app list (B10 gap, 2026-12-21): the profile folders (named as their `profile.json` says), `All profiles`,
     * and the old loose files of the single-folder layout. Only files with a backup's own name are listed. Blocking; empty when the folder cannot be read.
     */
    fun listBackups(context: Context, tree: String): List<clean.core.FoundBackup> = runCatching {
        val root = openFolder(context, tree) ?: return emptyList()
        val found = ArrayList<clean.core.FoundBackup>()
        fun add(file: DocumentFile, kind: clean.core.FoundKind, owner: String) {
            val name = file.name ?: return
            if (file.isFile && clean.core.isBackupZipName(name)) found += clean.core.FoundBackup(file.uri.toString(), name, kind, owner, file.length(), file.lastModified())
        }
        for (item in root.listFiles()) {
            if (item.isDirectory) {
                val whole = item.name == WHOLE_BACKUP_FOLDER
                val owner = if (whole) "" else readProfileJson(context, item, "name") ?: item.name.orEmpty()
                for (f in item.listFiles()) add(f, if (whole) clean.core.FoundKind.WHOLE else clean.core.FoundKind.PROFILE, owner)
            } else if (item.name?.let(::isAutoBackupName) == true) add(item, clean.core.FoundKind.OLDER, "")
        }
        found
    }.getOrDefault(emptyList())

    /** `profile.json`, rewritten only when it differs (the name changes with a rename). */
    private fun writeIdentity(context: Context, dir: DocumentFile, id: Long, uuid: String, name: String) {
        val text = org.json.JSONObject().put("id", id).put("uuid", uuid).put("name", name).toString()
        val old = dir.findFile(PROFILE_JSON)
        if (old != null && runCatching { context.contentResolver.openInputStream(old.uri)!!.use { it.readBytes().decodeToString() } }.getOrNull() == text) return
        old?.delete()
        // Written under a temporary name and then given its own, as a backup is (a provider may add an extension to a name it is given).
        dir.listFiles().filter { it.name?.startsWith("profile.tmp") == true }.forEach { it.delete() }
        val file = dir.createFile("application/json", "profile.tmp") ?: return
        context.contentResolver.openOutputStream(file.uri, "wt")!!.use { it.write(text.toByteArray()) }
        if (!file.renameTo(PROFILE_JSON)) file.delete()
    }

    /** Writes the zip; a seam for tests, which also make it fail or write something that is not a zip. */
    internal var writeZip: (Context, java.io.OutputStream, LocalDateTime) -> Unit = { context, out, now -> Backup.write(context, out, now = now, omit = Backup.Omit.read(context)) }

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
            val wrote = withContext(Dispatchers.IO) { backupAll(context, dir, now, force = force) }
            dao.remove(ERROR)
            // Every folder's data is the same as in its latest backup: nothing is written and the last-backup time stays (the scheduled run counts this as done; "Back up now" warns).
            if (wrote.isEmpty()) return AutoBackupKeys.SAME
            dao.put(Kv(LAST, now.withNano(0).format(STRONG_DATE_FORMAT)))
            null
        } catch (e: Exception) {
            // A permission refused part way (the folder's grant taken back) is said as the lost folder; anything else by its own sentence.
            val why = if (e is SecurityException) AutoBackupKeys.FOLDER_LOST else e.message?.takeIf { it.isNotBlank() } ?: "The backup could not be made"
            dao.put(Kv(ERROR, why))
            why
        }
    }
}
