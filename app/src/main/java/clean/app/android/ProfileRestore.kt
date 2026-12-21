package clean.app.android

import android.content.Context
import androidx.room.Room
import clean.app.data.CleanDb
import clean.app.data.DB_FILE
import clean.app.data.Kv
import clean.app.data.Profile
import clean.app.data.ProfileData
import clean.app.data.open
import clean.app.data.withTransaction
import java.io.File
import java.util.zip.ZipFile

/**
 * Putting one profile's backup (B10, Rohan's Q15) back, either as a new profile (nothing on the phone changes) or over a profile that is on the phone. The
 * zip's database is brought to the current schema in a copy, read, and written into the live database in one transaction, so a failure leaves the phone as it
 * was; the profile's photos, moments and avatar are staged first and moved in inside that transaction, and put back if it fails. Ids are new (rows,
 * templates and programs), and the kv keys that mention a program id are rewritten with it. A running workout, its rest and the other drafts are not carried.
 */
object ProfileRestore {
    /** A step run inside the transaction, after the rows are written; a seam for tests, which make it fail. */
    internal var midWrite: () -> Unit = {}

    private val KINDS = listOf("photos", "moments", "avatars")

    /** What [apply] did: the profile that now holds the data, and the name it has. */
    class Done(val profileId: Long, val name: String)

    /**
     * Restores the profile zip at [file]: as a new profile ([replace] null) or over profile [replace]. Blocking. Throws [Backup.Refused] with a sentence fit to
     * show; nothing is changed then, or when anything else fails.
     */
    fun apply(context: Context, file: File, replace: Long?): Done {
        val stage = File(context.cacheDir, "profile-restore").apply { deleteRecursively(); mkdirs() }
        val staged = File(stage, "db").apply { mkdirs() }
        val files = File(stage, "files").apply { mkdirs() }.canonicalFile
        val dbFile = File(staged, "backup.db")
        try {
            val manifest = ZipFile(file).use { zip ->
                val m = try { Backup.readManifest(zip.getInputStream(zip.getEntry(Backup.MANIFEST) ?: throw Backup.Refused("This zip is not a Clean backup")).use { it.readBytes().decodeToString() }) }
                    catch (e: Backup.Refused) { throw e }
                if (!m.isProfile) throw Backup.Refused("This is a backup of the whole app, not of one profile")
                zip.getInputStream(zip.getEntry("clean.db") ?: throw Backup.Refused("This backup has no database in it")).use { i -> dbFile.outputStream().use { i.copyTo(it) } }
                for (entry in zip.entries()) {
                    val name = entry.name
                    if (entry.isDirectory || !name.startsWith("files/")) continue
                    val target = File(files, name.removePrefix("files/")).canonicalFile
                    if (!target.path.startsWith(files.path + File.separator)) continue
                    if (target.relativeTo(files).invariantSeparatorsPath.substringBefore('/') !in KINDS) continue
                    target.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { i -> target.outputStream().use { i.copyTo(it) } }
                }
                m
            }
            val oldId = manifest.profileId ?: throw Backup.Refused("This backup does not say which profile it holds")
            val live = CleanDb.open(context)
            if (replace != null) {
                if (kotlinx.coroutines.runBlocking { live.dao().profilesNow() }.none { it.id == replace }) throw Backup.Refused("That profile is not on this phone any more")
                if (kotlinx.coroutines.runBlocking { live.dao().get("draft:$replace") } != null) throw Backup.Refused("A workout is running in that profile. Finish or discard it first")
            }
            val read = openCopy(context, dbFile)
            try {
                val dao = read.dao()
                val data = kotlinx.coroutines.runBlocking {
                    val profile = dao.profilesNow().firstOrNull { it.id == oldId } ?: dao.profilesNow().firstOrNull() ?: throw Backup.Refused("This backup holds no profile")
                    Loaded(
                        profile, dao.rowsNow(profile.id), dao.filesNow(profile.id), dao.measurementsNow(profile.id), dao.settingsNow(profile.id),
                        dao.templatesNow(profile.id), dao.programsNow(profile.id), dao.kvNow(),
                    )
                }
                if (replace != null) Backup.setAside(context, context.getDatabasePath(DB_FILE))
                return write(context, live, data, replace, files, oldId)
            } finally {
                runCatching { read.close() }
            }
        } finally {
            for (suffix in listOf("", "-wal", "-shm", "-journal")) File(dbFile.path + suffix).delete()
            stage.deleteRecursively()
        }
    }

    private class Loaded(
        val profile: Profile, val rows: List<clean.app.data.RowEntity>, val files: List<clean.app.data.MeasurementFileEntity>, val measurements: List<clean.app.data.MeasurementEntity>,
        val settings: List<clean.app.data.ExerciseSetting>, val templates: List<clean.app.data.TemplateEntity>, val programs: List<clean.app.data.ProgramEntity>, val kv: List<Kv>,
    )

    /** The backup's database, brought to the current schema by Room's migrations in the copy, opened apart from the live one. */
    private fun openCopy(context: Context, dbFile: File): CleanDb = try {
        Room.databaseBuilder<CleanDb>(context.applicationContext, dbFile.path).addMigrations(*CleanDb.MIGRATIONS).build()
    } catch (e: Exception) {
        throw Backup.Refused("The database in this backup could not be read")
    }

    private fun write(context: Context, live: CleanDb, data: Loaded, replace: Long?, files: File, oldId: Long): Done {
        val root = context.filesDir
        val moved = ArrayList<Pair<File, File?>>() // new folder or file in place, and the old one kept aside (null when there was none)
        var done: Done? = null
        try {
            done = kotlinx.coroutines.runBlocking {
                live.withTransaction {
                    val dao = live.dao()
                    val names = dao.profilesNow().filter { it.id != replace }.map { it.name.lowercase() }.toSet()
                    var name = data.profile.name
                    var n = 2
                    while (replace == null && name.lowercase() in names) name = data.profile.name + " ($n)".also { n++ }
                    val target: Long
                    var keepUuid: String? = null
                    if (replace == null) {
                        target = dao.insert(Profile(name = name, unit = data.profile.unit, heightCm = data.profile.heightCm))
                    } else {
                        target = replace
                        keepUuid = dao.get("profile.uuid:$target")
                        dao.deleteRows(target); dao.deleteMeasurements(target); dao.deleteFiles(target); dao.deleteSettings(target)
                        // A program's templates go with the program; the plain ones with the profile.
                        dao.deleteTemplates(target); dao.deletePrograms(target)
                        dao.removeAll(ProfileData.exactKeys(target))
                        for (p in ProfileData.prefixKeys(target)) dao.removePrefix(p)
                        dao.update(dao.profilesNow().first { it.id == target }.copy(unit = data.profile.unit, heightCm = data.profile.heightCm))
                        name = dao.profilesNow().first { it.id == target }.name
                    }
                    dao.insertRows(data.rows.map { it.copy(id = 0, profileId = target) })
                    midWrite()
                    dao.insertFiles(data.files.map { it.copy(id = 0, profileId = target) })
                    dao.insertMeasurements(data.measurements.map { it.copy(id = 0, profileId = target) })
                    for (s in data.settings) dao.put(s.copy(profileId = target))
                    val programIds = HashMap<Long, Long>()
                    for (p in data.programs) programIds[p.id] = dao.insert(p.copy(id = 0, profileId = target))
                    val templateIds = HashMap<Long, Long>()
                    for (t in data.templates) templateIds[t.id] = dao.insert(t.copy(id = 0, profileId = target, programId = if (t.programId == 0L) 0L else programIds[t.programId] ?: 0L, copyOf = 0L))
                    for (t in data.templates) if (t.copyOf != 0L) templateIds[t.copyOf]?.let { copy -> dao.put(dao.templatesNow(target).first { it.id == templateIds[t.id] }.copy(copyOf = copy)) }
                    dao.putAll(carryKv(data.kv, oldId, target, programIds))
                    keepUuid?.let { dao.put(Kv("profile.uuid:$target", it)) }
                    // The files, inside the transaction: if a move fails the database is rolled back and the folders put back below.
                    for (kind in KINDS) {
                        val from = File(files, "$kind/$oldId").takeIf { it.exists() } ?: File(files, "$kind").listFiles { f -> f.name.startsWith("$oldId.") }?.firstOrNull() ?: continue
                        val dest = if (from.isDirectory) File(root, "$kind/$target") else File(root, "$kind/$target." + from.name.substringAfterLast('.'))
                        dest.parentFile?.mkdirs()
                        val old = if (dest.exists()) File(dest.path + ".before-restore").also { it.deleteRecursively(); if (!dest.renameTo(it)) throw IllegalStateException("The old pictures could not be set aside") } else null
                        moved += dest to old
                        if (!from.renameTo(dest)) { from.copyRecursively(dest, overwrite = true); from.deleteRecursively() }
                    }
                    Done(target, name)
                }
            }
        } catch (e: Throwable) {
            for ((now, old) in moved.reversed()) { now.deleteRecursively(); old?.renameTo(File(old.path.removeSuffix(".before-restore"))) }
            throw if (e is Backup.Refused) e else Backup.Refused("The profile could not be restored (${e.message ?: "an error"}). Nothing was changed")
        }
        for ((_, old) in moved) old?.deleteRecursively()
        return done!!
    }

    /** The backup's kv rows that belong to its profile, under the new profile's id; drafts are not carried, and a program id is the new one. */
    private fun carryKv(kv: List<Kv>, oldId: Long, target: Long, programIds: Map<Long, Long>): List<Kv> {
        val exact = ProfileData.exactKeys(oldId).zip(ProfileData.exactKeys(target)).toMap()
        val prefixes = ProfileData.prefixKeys(oldId).zip(ProfileData.prefixKeys(target))
        val out = ArrayList<Kv>()
        for (row in kv) {
            if (row.key.startsWith("draft:") || row.key.startsWith("profile.uuid:")) continue
            val key = exact[row.key] ?: prefixes.firstOrNull { (from, _) -> row.key.startsWith(from) }?.let { (from, to) -> to + row.key.removePrefix(from) } ?: continue
            when {
                key.startsWith("programs.current:") -> programIds[row.value.toLongOrNull()]?.let { out += Kv(key, it.toString()) }
                key.startsWith("checkin:$target:") -> programIds[key.removePrefix("checkin:$target:").substringBefore(':').toLongOrNull()]?.let { out += Kv("checkin:$target:$it" + key.removePrefix("checkin:$target:").substringAfter(':', "").let { rest -> if (rest.isEmpty()) "" else ":$rest" }, row.value) }
                else -> out += Kv(key, row.value)
            }
        }
        return out
    }
}
