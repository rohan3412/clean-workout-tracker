package clean.app.android

import clean.app.*

import clean.core.time.*
import java.time.format.DateTimeFormatter
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import clean.app.data.CleanDb
import clean.app.data.open
import clean.app.data.DB_VERSION
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.datetime.LocalDateTime
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess
import org.json.JSONObject

/**
 * Backing up, restoring and wiping the whole app (Settings, Data). A backup is one zip: a small manifest, the
 * database file itself (so every table, option, template and program is in it, and whatever is added later
 * with them) and the app's own files the database refers to. Restoring puts the database file back and lets
 * Room's migrations bring an older one up to date. No screen is needed for any of this; the restart is apart.
 * Layout and rules: docs/data-format.md, "The backup zip".
 */
object Backup {
    const val MANIFEST = "clean-backup.json"
    private const val DB = "clean.db"
    private const val FILES = "files/"
    private const val ASIDE = "before-restore"
    private const val FORMAT = "clean-backup"
    /** 1 is a whole-app backup; 2 is a profile backup, which a Clean before B10 refuses as "made by a newer version" rather than restore it over everything. */
    private const val VERSION = 2

    /** The folders of `filesDir` a backup carries (an imported font, a `font-…` file, was carried until 1.1.0 and is ignored now). */
    private val FOLDERS = listOf("photos", "moments", "places", "avatars")

    /** Seams for tests: how a file is copied aside, and a step run just after the database is closed. */
    internal var copyFile: (File, File) -> Unit = { from, to -> from.copyTo(to) }
    internal var afterClose: () -> Unit = {}

    /** Raised with a sentence fit to show the user. */
    class Refused(message: String) : Exception(message)

    fun manifestJson(db: Int, created: String, app: String, profile: BackupManifest? = null): String =
        JSONObject().put("format", FORMAT).put("version", if (profile != null) VERSION else 1).put("db", db).put("created", created).put("app", app).apply {
            if (profile != null) put("scope", "profile").put("profileId", profile.profileId ?: 0L).put("profileName", profile.profileName).put("profileUuid", profile.profileUuid)
        }.toString()

    /** Reads the manifest, refusing one that is not Clean's or comes from a newer Clean. */
    fun readManifest(json: String): BackupManifest {
        val o = try { JSONObject(json) } catch (e: Exception) { throw Refused("This zip is not a Clean backup") }
        val version = o.optInt("version", 0)
        val db = o.optInt("db", 0)
        if (o.optString("format") != FORMAT || version < 1 || db < 1) throw Refused("This zip is not a Clean backup")
        if (version > VERSION || db > DB_VERSION) throw Refused("This backup was made by a newer version of Clean")
        return if (o.optString("scope") == "profile") BackupManifest(db, o.optString("created"), o.optString("app"), "profile", o.optLong("profileId", 0L), o.optString("profileName"), o.optString("profileUuid"))
        else BackupManifest(db, o.optString("created"), o.optString("app"))
    }

    // --- Backing up ---

    /** The files a backup carries, by the name they have inside the zip. */
    private fun carried(context: Context, omit: Omit = Omit.NONE): List<Pair<String, File>> {
        val root = context.filesDir
        val inFolders = FOLDERS.filter { omit.photos || (it != "photos" && it != "moments") }.flatMap { File(root, it).walkTopDown().filter { f -> f.isFile }.toList() }
        val left = omit.profiles.flatMap { listOf("photos/$it/", "moments/$it/", "avatars/$it.") }
        return inFolders.map { FILES + it.relativeTo(root).invariantSeparatorsPath to it }.filter { (name, _) -> left.none { name.removePrefix(FILES).startsWith(it) } }
    }

    /**
     * What a scheduled or "Back up now" backup leaves out (B10 gap, 2026-12-21; Settings, Backup): [photos] false drops the pictures (progress photos and moments),
     * [profiles] are left out altogether, so the whole-app zip holds nothing of them and no profile folder is written for them. A backup made by hand ("Back up
     * everything", a profile's own Back up) is [NONE].
     */
    class Omit(val photos: Boolean, val profiles: Set<Long>) {
        companion object {
            val NONE = Omit(true, emptySet())
            /** The choices as stored (kv `autobackup.photos`, `autobackup.leave`). Blocking. */
            fun read(context: Context): Omit {
                val dao = CleanDb.open(context).dao()
                return kotlinx.coroutines.runBlocking { Omit(dao.get(AutoBackupKeys.PHOTOS) != "off", clean.core.backupLeftOut(dao.get(AutoBackupKeys.LEAVE))) }
            }
        }
    }

    /**
     * A fingerprint of everything a backup would carry (B10): every table's rows, in table and row order, and the carried files' names and sizes;
     * the backup's own kv rows do not count. With [profileId], only what that profile's backup carries. Blocking.
     */
    fun fingerprint(context: Context, profileId: Long? = null, omit: Omit = Omit.NONE): String {
        val db = CleanDb.open(context).openHelper.readableDatabase
        val tables = db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT IN ('android_metadata', 'room_master_table') ORDER BY name").use { c ->
            generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList()
        }
        val exact = profileId?.let { clean.app.data.ProfileData.exactKeys(it).toSet() }
        val prefixes = profileId?.let { clean.app.data.ProfileData.prefixKeys(it) }
        // A whole-app backup that leaves profiles out is the same while only their data changes.
        val gone = if (profileId == null) omit.profiles else emptySet()
        val goneList = gone.joinToString(",")
        val goneKeys = gone.flatMap { clean.app.data.ProfileData.exactKeys(it) }.toSet()
        val gonePrefixes = gone.flatMap { clean.app.data.ProfileData.prefixKeys(it) }
        val data = tables.map { t ->
            val where = when {
                profileId == null && gone.isNotEmpty() && t == "profile" -> " WHERE id NOT IN ($goneList)"
                profileId == null && gone.isNotEmpty() && t in clean.app.data.ProfileData.TABLES -> " WHERE profileId NOT IN ($goneList)"
                profileId == null -> ""
                t == "profile" -> " WHERE id = $profileId"
                t in clean.app.data.ProfileData.TABLES -> " WHERE profileId = $profileId"
                else -> ""
            }
            clean.core.BackupTable(t, db.query("SELECT * FROM `$t`$where ORDER BY rowid").use { c ->
                val rows = ArrayList<List<String?>>()
                while (c.moveToNext()) {
                    if (t == "kv" && profileId != null) {
                        val key = c.getString(0)
                        if (key !in exact!! && prefixes!!.none { key.startsWith(it) }) continue
                    }
                    if (t == "kv" && gone.isNotEmpty()) {
                        val key = c.getString(0)
                        if (key in goneKeys || gonePrefixes.any { key.startsWith(it) }) continue
                    }
                    rows += (0 until c.columnCount).map { i ->
                        when (c.getType(i)) {
                            Cursor.FIELD_TYPE_NULL -> null
                            Cursor.FIELD_TYPE_BLOB -> c.getBlob(i).let { "blob:${it.size}:${it.contentHashCode()}" }
                            else -> c.getString(i)
                        }
                    }
                }
                rows
            })
        }
        val mine = profileId?.let { listOf("photos/$it/", "moments/$it/", "avatars/$it.") }
        val files = carried(context, omit).filter { (name, _) -> mine == null || mine.any { name.removePrefix(FILES).startsWith(it) } }
        return clean.core.backupFingerprint(data, files.map { (name, f) -> name to f.length() })
    }

    /** The stable identity of profile [id] (kv `profile.uuid:<id>`), made at the first backup of it. Blocking. */
    fun identity(context: Context, id: Long): String {
        val dao = CleanDb.open(context).dao()
        return kotlinx.coroutines.runBlocking { dao.get("profile.uuid:$id") ?: java.util.UUID.randomUUID().toString().also { dao.put(clean.app.data.Kv("profile.uuid:$id", it)) } }
    }

    /** Null when SQLite finds the database sound (`PRAGMA integrity_check` answers one row, "ok"), else the first problem it reports. */
    fun integrityProblem(query: (String) -> Cursor): String? =
        query("PRAGMA integrity_check").use { c ->
            val first = if (c.moveToFirst()) c.getString(0) else null
            if (first == "ok") null else first ?: "no answer"
        }

    /**
     * Refuses to back up a database that fails its own check: a damaged file kept as the newest backup would also push a good older one out
     * of the five kept. Call it before anything is written or truncated. Blocking.
     */
    fun requireSound(context: Context) {
        if (integrityProblem { CleanDb.open(context).openHelper.readableDatabase.query(it) } != null)
            throw Refused("The database failed its integrity check, so no backup was made. Older backups are untouched")
    }

    /**
     * A consistent copy of the live database in the cache, taken with `VACUUM INTO` through the open database (Android 11 and later, SQLite
     * 3.27): a write that lands between a checkpoint and a file copy can no longer tear it. Null below Android 11 or when it fails, and
     * [write] then copies the file as it always did.
     */
    private fun snapshot(context: Context): File? {
        if (Build.VERSION.SDK_INT < 30) return null
        val file = File(context.cacheDir, "backup-snapshot.db")
        deleteDb(file)
        return try {
            CleanDb.open(context).openHelper.writableDatabase.execSQL("VACUUM INTO '${file.path.replace("'", "''")}'")
            file
        } catch (e: Exception) {
            deleteDb(file)
            null
        }
    }

    /** Writes the backup zip to [out]. Blocking: call it off the main thread. */
    fun write(context: Context, out: OutputStream, now: LocalDateTime = LocalDateTime.now(), omit: Omit = Omit.NONE) {
        val snap = snapshot(context)
        // The copy that is cut down when profiles are left out, deleted at the end like the snapshot.
        var copy: File? = snap
        try {
            val dbFile = when {
                omit.profiles.isNotEmpty() -> (snap ?: run {
                    CleanDb.open(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                    File(context.cacheDir, "backup-snapshot.db").also { deleteDb(it); context.getDatabasePath(DB).copyTo(it) }
                }).also { copy = it; dropProfiles(it, omit.profiles) }
                snap != null -> snap
                else -> {
                    // Everything still in the write-ahead log is moved into the database file first, so the one file is complete.
                    CleanDb.open(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                    context.getDatabasePath(DB)
                }
            }
            val app = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST))
                zip.write(manifestJson(DB_VERSION, now.withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), app).toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(DB))
                dbFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                // SP-7: the files carried are photos, already compressed, so they are stored as they are (the database above, text, keeps deflating); they come last, so the level need not be put back.
                zip.setLevel(Deflater.NO_COMPRESSION)
                for ((name, file) in carried(context, omit)) {
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        } finally {
            copy?.let { deleteDb(it) }
        }
    }

    /**
     * One profile's backup (B10, Q15): the same zip layout with `scope: profile` in the manifest, the database cut down to [profileId] (every other profile's
     * rows and kv keys deleted by [ProfileData], then the file vacuumed so nothing of them is left in free pages), and only that profile's photos, moments and
     * avatar. A stable `profile.uuid` kv key is made at the first backup, so the folder and zips are recognised after a rename or a move to another phone.
     * Blocking. Throws [Refused] for a profile that is not there.
     */
    fun writeProfile(context: Context, out: OutputStream, profileId: Long, now: LocalDateTime = LocalDateTime.now(), omit: Omit = Omit.NONE) {
        val dao = CleanDb.open(context).dao()
        val profile = kotlinx.coroutines.runBlocking { dao.profilesNow().firstOrNull { it.id == profileId } } ?: throw Refused("That profile is not on this phone")
        val uuid = identity(context, profileId)
        val snap = snapshot(context) ?: run {
            CleanDb.open(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            File(context.cacheDir, "backup-snapshot.db").also { deleteDb(it); context.getDatabasePath(DB).copyTo(it) }
        }
        try {
            keepOnly(snap, profileId)
            val app = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            val who = BackupManifest(DB_VERSION, "", app, "profile", profileId, profile.name, uuid)
            val mine = listOf("photos/$profileId/", "moments/$profileId/", "avatars/$profileId.")
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST))
                zip.write(manifestJson(DB_VERSION, now.withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), app, who).toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(DB))
                snap.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                zip.setLevel(Deflater.NO_COMPRESSION)
                for ((name, file) in carried(context, omit)) {
                    if (mine.none { name.removePrefix(FILES).startsWith(it) }) continue
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        } finally {
            deleteDb(snap)
        }
    }

    /** Cuts the copy of a database at [db] down to [keep]: the other profiles' rows, kv keys and profile rows go, the bookkeeping of the scheduled backup goes, and the file is vacuumed. */
    private fun keepOnly(db: File, keep: Long) {
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
            d.beginTransaction()
            try {
                val others = d.rawQuery("SELECT id FROM profile WHERE id != ?", arrayOf(keep.toString())).use { c -> generateSequence { if (c.moveToNext()) c.getLong(0) else null }.toList() }
                for (id in others) removeProfileData(d, id)
                d.execSQL("DELETE FROM kv WHERE `key` LIKE 'autobackup.%'")
                d.setTransactionSuccessful()
            } finally {
                d.endTransaction()
            }
            d.execSQL("VACUUM")
        }
    }

    private fun removeProfileData(d: SQLiteDatabase, id: Long) {
        for (t in clean.app.data.ProfileData.TABLES) d.execSQL("DELETE FROM `$t` WHERE profileId = ?", arrayOf<Any>(id))
        for (k in clean.app.data.ProfileData.exactKeys(id)) d.execSQL("DELETE FROM kv WHERE `key` = ?", arrayOf<Any>(k))
        for (p in clean.app.data.ProfileData.prefixKeys(id)) d.execSQL("DELETE FROM kv WHERE `key` LIKE ? || '%'", arrayOf<Any>(p))
        d.execSQL("DELETE FROM profile WHERE id = ?", arrayOf<Any>(id))
    }

    /** Cuts the copy of a database at [db] down by the profiles [ids] (all they own goes, then the file is vacuumed so nothing of them is left in free pages); the active profile falls back to the first left when it was one of them. */
    internal fun dropProfiles(db: File, ids: Set<Long>) {
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
            d.beginTransaction()
            try {
                for (id in ids) removeProfileData(d, id)
                d.execSQL("DELETE FROM kv WHERE `key` = 'active' AND CAST(value AS INTEGER) IN (${ids.joinToString(",")})")
                d.setTransactionSuccessful()
            } finally {
                d.endTransaction()
            }
            d.execSQL("VACUUM")
        }
    }

    // --- Looking inside a backup ---

    /** Copies a picked file into the cache, where a zip can be opened by name. */
    fun copyToCache(context: Context, from: InputStream): File {
        val file = File(context.cacheDir, "picked.zip")
        from.use { input -> file.outputStream().use { input.copyTo(it) } }
        return file
    }

    /** Whether [input] is a whole backup zip: it reads to the end without error and holds the manifest and the database. Reads all of it, once. */
    fun isWhole(input: InputStream): Boolean = runCatching {
        val names = HashSet<String>()
        java.util.zip.ZipInputStream(input.buffered()).use { zip ->
            val sink = ByteArray(64 * 1024)
            while (true) {
                val entry = zip.nextEntry ?: break
                names += entry.name
                while (zip.read(sink) >= 0) { /* read through, so a cut-off entry fails here */ }
            }
        }
        MANIFEST in names && DB in names
    }.getOrDefault(false)

    fun isBackup(file: File): Boolean = runCatching { ZipFile(file).use { it.getEntry(MANIFEST) != null } }.getOrDefault(false)

    private fun openZip(file: File): ZipFile = try { ZipFile(file) } catch (e: Exception) { throw Refused("That file is not a zip") }

    private fun manifestOf(zip: ZipFile): BackupManifest {
        val entry = zip.getEntry(MANIFEST) ?: throw Refused("This zip is not a Clean backup")
        return readManifest(zip.getInputStream(entry).use { it.readBytes().decodeToString() })
    }

    private fun extract(zip: ZipFile, entry: ZipEntry, to: File) {
        to.parentFile?.mkdirs()
        zip.getInputStream(entry).use { input -> to.outputStream().use { input.copyTo(it) } }
    }

    /** The counts shown to the user, read with [query] (a backup's file, or the live database). A table an older file lacks counts as empty. */
    fun contents(query: (String) -> Cursor): BackupContents {
        fun <T> rows(sql: String, read: (Cursor) -> T): List<T> =
            try { query(sql).use { c -> generateSequence { if (c.moveToNext()) read(c) else null }.toList() } } catch (e: Exception) { emptyList() }
        fun count(sql: String) = rows(sql) { it.getInt(0) }.firstOrNull() ?: 0
        val span = rows("SELECT MIN(date), MAX(date) FROM workout_row") { it.getString(0) to it.getString(1) }.firstOrNull()
        return BackupContents(
            rows("SELECT name FROM profile ORDER BY id") { it.getString(0) },
            count("SELECT COUNT(*) FROM (SELECT DISTINCT profileId, date FROM workout_row)"),
            span?.first?.take(10), span?.second?.take(10),
            count("SELECT COUNT(*) FROM measurement WHERE file = 'weight.csv'"),
            count("SELECT COUNT(*) FROM template"),
        )
    }

    /** What the phone holds now, for the line that says what a restore or a wipe replaces. Blocking. */
    fun current(context: Context): BackupContents = contents { CleanDb.open(context).openHelper.readableDatabase.query(it) }

    /** Opens a copy of a backup's database and counts what is in it; the copy is opened read-write only because it is thrown away. */
    private fun read(db: File): BackupContents = try {
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use {
            if (it.version > DB_VERSION) throw Refused("This backup was made by a newer version of Clean")
            contents { sql -> it.rawQuery(sql, null) }
        }
    } catch (e: Refused) {
        throw e
    } catch (e: Exception) {
        throw Refused("The database in this backup could not be read")
    }

    private fun deleteDb(db: File) {
        for (suffix in listOf("", "-wal", "-shm", "-journal")) File(db.path + suffix).delete()
    }

    /** What the zip at [file] holds, or a [Refused] saying why it cannot be restored. Changes nothing. Blocking. */
    fun inspect(context: Context, file: File): BackupInspected = openZip(file).use { zip ->
        val manifest = manifestOf(zip)
        val entry = zip.getEntry(DB) ?: throw Refused("This backup has no database in it")
        val temp = File(context.cacheDir, "backup-check.db")
        try {
            extract(zip, entry, temp)
            val contents = read(temp)
            BackupInspected(manifest, contents)
        } finally {
            deleteDb(temp)
        }
    }

    // --- Restoring and wiping ---

    /**
     * Replaces the phone's database and files with the backup's. It is all extracted into the cache and checked first, so a
     * zip that fails halfway leaves the phone as it was, as does a failure to keep the old database aside, which comes before the database is
     * closed. The database is closed here; the app has to be [restart]ed afterwards, and a failure after the close is raised as
     * [BackupFormat.Interrupted] so the caller restarts instead of carrying on without a database.
     * Only the database and the files Clean keeps (photos, moments, places, avatars) are taken, and only from inside
     * `files/`: any other entry (the exercise animations older backups carried too), or a path that climbs out, is ignored.
     */
    fun apply(context: Context, file: File) {
        val stage = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            val stagedDb = File(stage, DB)
            val stagedFiles = File(stage, "files").apply { mkdirs() }.canonicalFile
            openZip(file).use { zip ->
                if (manifestOf(zip).isProfile) throw Refused("This is one profile's backup. Restore it as a new profile or over that profile, not over everything")
                extract(zip, zip.getEntry(DB) ?: throw Refused("This backup has no database in it"), stagedDb)
                // Looked at in a copy, so the file that goes in is exactly the one that was in the zip.
                File(stage, "check.db").let { copy -> stagedDb.copyTo(copy); try { read(copy) } finally { deleteDb(copy) } }
                for (entry in zip.entries()) {
                    if (entry.isDirectory || !entry.name.startsWith(FILES)) continue
                    val target = File(stagedFiles, entry.name.removePrefix(FILES)).canonicalFile
                    if (!target.path.startsWith(stagedFiles.path + File.separator)) continue
                    val parts = target.relativeTo(stagedFiles).invariantSeparatorsPath.split('/')
                    // A `font-*` file in an older backup is ignored: the font is Inter everywhere since 1.1.0.
                    if (parts.size > 1 && parts[0] in FOLDERS) extract(zip, entry, target)
                }
            }
            val live = context.getDatabasePath(DB)
            // The old database is kept before anything is closed or deleted: if the copy cannot be made the restore stops here, with the app as it was (KB-4).
            setAside(context, live)
            CleanDb.close()
            // From here the app has no database to write to, so a failure ends in a restart (BackupFormat.Interrupted), never in a screen that goes on.
            try {
                afterClose()
                deleteDb(live)
                move(stagedDb, live)
                // The photos and places belong to the database being put back, so the phone's own go either way (and a font file left by an older version goes).
                val root = context.filesDir
                root.listFiles { f -> f.name.startsWith("font-") }?.forEach { it.delete() }
                for (name in FOLDERS) File(root, name).deleteRecursively()
                for (f in stagedFiles.listFiles().orEmpty()) move(f, File(root, f.name))
            } catch (e: Exception) {
                throw BackupFormat.Interrupted("The restore stopped part way (${e.message ?: "an error"}). Clean starts again now; the data it had is kept in before-restore")
            }
        } finally {
            stage.deleteRecursively()
        }
    }

    /**
     * Keeps the database a restore is about to replace in `files/before-restore/` (the database and its write-ahead log), so a backup chosen by
     * mistake can be undone by hand. One copy only: the next restore replaces it. It is not part of a backup and a wipe removes it. If the copy
     * cannot be made the restore stops here, before anything is closed or deleted.
     */
    internal fun setAside(context: Context, live: File) {
        if (!live.exists()) return
        // Everything in the write-ahead log goes into the database file first, so the one file kept is complete.
        runCatching { CleanDb.open(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() } }
        val dir = File(context.filesDir, ASIDE).apply { deleteRecursively(); mkdirs() }
        for (suffix in listOf("", "-wal")) File(live.path + suffix).takeIf { it.exists() }?.let { copyFile(it, File(dir, DB + suffix)) }
    }

    /** Takes everything the app keeps off the phone: the database, photos, moments, places and the cache. Then [restart]. */
    fun wipe(context: Context) {
        CleanDb.close()
        deleteDb(context.getDatabasePath(DB))
        File(context.filesDir, ASIDE).deleteRecursively()
        val root = context.filesDir
        root.listFiles { f -> f.name.startsWith("font-") }?.forEach { it.delete() }
        for (name in FOLDERS) File(root, name).deleteRecursively()
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun move(from: File, to: File) {
        if (!from.renameTo(to)) {
            from.copyRecursively(to, overwrite = true)
            from.deleteRecursively()
        }
    }

    /** Starts the app again in a new process, so everything is read afresh (and Room migrates an older file). Does not return. */
    fun restart(context: Context): Nothing {
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
        exitProcess(0)
    }
}
