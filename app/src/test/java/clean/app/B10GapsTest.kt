package clean.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import clean.app.android.AutoBackup
import clean.app.android.Backup
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.FoundKind
import clean.core.WorkoutRow
import clean.core.groupBackups
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

/**
 * B10's leftovers (2026-12-21): the list of backups inside the app, the switches that leave pictures or a profile out of a backup, and Recently deleted for
 * templates. Two hand-written profiles; every file written is checked by opening it.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B10GapsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private var rohan = 0L
    private var anna = 0L
    private fun repo() = Repo(CleanDb.open(context))
    private fun at(day: Int) = LocalDateTime.of(2026, 11, day, 8, 0)
    private fun row(p: Long, date: String, exercise: String, kg: String) = RowEntity.of(p, WorkoutRow("1", date, "Push", "3600", exercise, "1", kg, "8", "", "", "", "", ""))
    private lateinit var dir: File
    private lateinit var root: DocumentFile

    @Before fun seed() {
        CleanDb.close()
        runBlocking {
            val r = repo()
            rohan = r.createProfile("Rohan"); anna = r.createProfile("Anna")
            r.dao.insertRows(listOf(row(rohan, "2026-12-08 18:00:00", "Bench Press (Barbell)", "60.0"), row(anna, "2026-12-09 07:00:00", "Zercher Squat Qx9", "45.0")))
            r.dao.put(Kv("active", anna.toString()))
        }
        for (id in listOf(rohan, anna)) {
            File(context.filesDir, "photos/$id").apply { mkdirs() }.let { File(it, "a.jpg").writeBytes(ByteArray(40) { b -> b.toByte() }) }
            File(context.filesDir, "moments/$id").apply { mkdirs() }.let { File(it, "m.jpg").writeBytes(ByteArray(30)) }
            File(context.filesDir, "avatars").apply { mkdirs() }.let { File(it, "$id.jpg").writeBytes(ByteArray(20)) }
        }
        dir = File(context.cacheDir, "gaps-" + System.nanoTime()).apply { mkdirs() }
        root = DocumentFile.fromFile(dir)
        AutoBackup.openFolder = { _, _ -> root }
    }

    @After fun reset() { AutoBackup.openFolder = { c, tree -> DocumentFile.fromTreeUri(c, android.net.Uri.parse(tree)) } }

    private fun names(zip: File) = ZipFile(zip).use { z -> z.entries().toList().map { it.name } }
    private fun <T> inDb(zip: File, read: (SQLiteDatabase) -> T): T {
        val db = File(context.cacheDir, "gaps-inspect.db")
        ZipFile(zip).use { z -> z.getInputStream(z.getEntry("clean.db")).use { i -> db.outputStream().use { i.copyTo(it) } } }
        return SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READONLY).use(read)
    }
    private fun count(db: SQLiteDatabase, sql: String) = db.rawQuery(sql, null).use { it.moveToFirst(); it.getInt(0) }
    private fun setKv(key: String, value: String) = runBlocking { repo().dao.put(Kv(key, value)) }

    // --- the list of backups ---

    @Test fun `the list finds every backup in the folder, newest first, and skips what is not one`() {
        AutoBackup.backupAll(context, root, at(1))
        runBlocking { repo().dao.insertRows(listOf(row(rohan, "2026-12-12 18:00:00", "Row", "50.0"))) }
        AutoBackup.backupAll(context, root, at(2))
        File(dir, "Clean auto backup 2026-10-01 0900.zip").writeBytes(ByteArray(10))
        File(dir, "holiday.zip").writeBytes(ByteArray(10))
        File(dir, "Rohan/notes.txt").writeText("x")
        val groups = groupBackups(AutoBackup.listBackups(context, "content://folder"))
        assertEquals(listOf("All profiles", "Rohan", "Anna", clean.core.OLDER_BACKUPS_TITLE), groups.map { it.title })
        assertEquals(listOf("Clean Rohan 2026-11-02 0800.zip", "Clean Rohan 2026-11-01 0800.zip"), groups.first { it.title == "Rohan" }.items.map { it.name })
        assertEquals(listOf("Clean Anna 2026-11-01 0800.zip"), groups.first { it.title == "Anna" }.items.map { it.name })
        assertEquals(listOf("Clean auto backup 2026-10-01 0900.zip"), groups.first { it.kind == FoundKind.OLDER }.items.map { it.name })
        assertTrue("sizes are real", groups.flatMap { it.items }.all { it.size > 0 || it.name.startsWith("Clean auto") })
    }

    @Test fun `a renamed profile is listed by the name in its profile json and an empty folder lists nothing`() {
        assertEquals(emptyList<Any>(), AutoBackup.listBackups(context, "content://folder"))
        AutoBackup.backupAll(context, root, at(1))
        runBlocking { repo().dao.setProfileName(rohan, "Rohan K") }
        AutoBackup.backupAll(context, root, at(2))
        assertTrue(groupBackups(AutoBackup.listBackups(context, "content://folder")).any { it.title == "Rohan K" })
    }

    // --- photos switch ---

    @Test fun `with photos off no backup carries pictures, and with it on they are all there`() {
        AutoBackup.backupAll(context, root, at(1))
        val withPhotos = names(File(dir, "Rohan/Clean Rohan 2026-11-01 0800.zip"))
        assertTrue(withPhotos.any { it.startsWith("files/photos/$rohan/") } && withPhotos.any { it.startsWith("files/moments/$rohan/") })
        setKv(AutoBackupKeys.PHOTOS, "off")
        val wrote = AutoBackup.backupAll(context, root, at(2))
        assertEquals("a changed choice is a changed backup", 3, wrote.size)
        for (zip in listOf("Rohan/Clean Rohan 2026-11-02 0800.zip", "Anna/Clean Anna 2026-11-02 0800.zip", "All profiles/Clean all 2026-11-02 0800.zip")) {
            val n = names(File(dir, zip))
            assertFalse(zip, n.any { it.startsWith("files/photos/") || it.startsWith("files/moments/") })
            assertTrue("avatars stay in $zip", n.any { it.startsWith("files/avatars/") })
        }
        assertEquals("nothing more is written while nothing changes", emptyList<String>(), AutoBackup.backupAll(context, root, at(3)))
    }

    @Test fun `the backup you make by hand ignores the switches`() {
        setKv(AutoBackupKeys.PHOTOS, "off"); setKv(AutoBackupKeys.LEAVE, anna.toString())
        val zip = File(context.cacheDir, "hand.zip").also { f -> f.outputStream().use { Backup.write(context, it) } }
        assertTrue(names(zip).any { it.startsWith("files/photos/$anna/") })
        assertEquals(2, inDb(zip) { count(it, "SELECT COUNT(*) FROM profile") })
    }

    // --- profile switch ---

    @Test fun `a profile left out has no folder written and nothing of it in the whole app zip`() {
        setKv(AutoBackupKeys.LEAVE, anna.toString())
        val wrote = AutoBackup.backupAll(context, root, at(1))
        assertEquals(setOf("Clean Rohan 2026-11-01 0800.zip", "Clean all 2026-11-01 0800.zip"), wrote.toSet())
        assertFalse(File(dir, "Anna").exists())
        val whole = File(dir, "All profiles/Clean all 2026-11-01 0800.zip")
        assertNull("no photos of Anna", names(whole).firstOrNull { it.startsWith("files/photos/$anna/") || it.startsWith("files/moments/$anna/") || it == "files/avatars/$anna.jpg" })
        assertTrue(names(whole).any { it.startsWith("files/photos/$rohan/") })
        val bytes = inDb(whole) { db ->
            assertEquals(listOf("Rohan"), db.rawQuery("SELECT name FROM profile", null).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() })
            assertEquals("the active profile was Anna: it falls back, not points at nothing", 0, count(db, "SELECT COUNT(*) FROM kv WHERE `key` = 'active'"))
            1
        }
        assertEquals(1, bytes)
        assertFalse("Anna's exercise is still in the file", "Zercher Squat Qx9" in File(context.cacheDir, "gaps-inspect.db").readBytes().decodeToString(throwOnInvalidSequence = false))
    }

    @Test fun `changes to a profile left out do not make a new whole app backup, and putting it back does`() {
        setKv(AutoBackupKeys.LEAVE, anna.toString())
        AutoBackup.backupAll(context, root, at(1))
        runBlocking { repo().dao.insertRows(listOf(row(anna, "2026-12-15 07:00:00", "Press", "30.0"))) }
        assertEquals(emptyList<String>(), AutoBackup.backupAll(context, root, at(2)))
        runBlocking { repo().dao.remove(AutoBackupKeys.LEAVE) }
        assertEquals(setOf("Clean Anna 2026-11-03 0800.zip", "Clean all 2026-11-03 0800.zip"), AutoBackup.backupAll(context, root, at(3)).toSet())
    }

    @Test fun `a profile's own Back up still works for one left out`() {
        setKv(AutoBackupKeys.LEAVE, anna.toString())
        AutoBackup.backupAll(context, root, at(1))
        setKv(AutoBackupKeys.FOLDER, "content://folder")
        assertNull(runBlocking { AutoBackup.attemptProfile(context, anna) })
        assertTrue(File(dir, "Anna").list().orEmpty().any { it.endsWith(".zip") })
    }

    // --- Recently deleted for templates ---

    private val day = 86_400_000L
    private val t0 = 1_800_000_000_000L

    @Test fun `a deleted template waits thirty days, keeps its place and can be restored`() {
        val id = runBlocking { repo().dao.insert(TemplateEntity(0, rohan, "Upper body", """[{"exercise":"Bench Press (Barbell)","sets":["W",""]}]""", "Push")) }
        runBlocking { repo().dao.insert(TemplateEntity(0, anna, "Annas Legs", "[]")) }
        assertTrue(runBlocking { repo().deleteTemplateKept(rohan, id, t0) })
        assertEquals(listOf("Annas Legs"), runBlocking { repo().dao.templatesNow(rohan) }.map { it.name }.filter { it != "Upper body" } + runBlocking { repo().dao.templatesNow(anna) }.map { it.name })
        val listed = runBlocking { repo().recentlyDeletedTemplates(rohan, t0 + day) }
        assertEquals(listOf("Upper body"), listed.map { it.name })
        assertEquals(29, listed.single().daysLeft(t0 + day))
        assertEquals("belongs to its own profile", 0, runBlocking { repo().recentlyDeletedTemplates(anna, t0) }.size)
        assertTrue(runBlocking { repo().restoreDeletedTemplate(rohan, id, t0 + day) })
        val back = runBlocking { repo().dao.templatesNow(rohan) }.single()
        assertEquals(listOf(id, "Upper body", "Push", """[{"exercise":"Bench Press (Barbell)","sets":["W",""]}]"""), listOf(back.id, back.name, back.folder, back.blocks))
        assertEquals(0, runBlocking { repo().recentlyDeletedTemplates(rohan, t0 + day) }.size)
    }

    @Test fun `a template is gone after thirty days, and deleting the profile takes its record too`() {
        val id = runBlocking { repo().dao.insert(TemplateEntity(0, rohan, "Pull", "[]")) }
        runBlocking { repo().deleteTemplateKept(rohan, id, t0) }
        assertEquals(1, runBlocking { repo().recentlyDeletedTemplates(rohan, t0 + 30 * day - 1) }.size)
        assertEquals(0, runBlocking { repo().recentlyDeletedTemplates(rohan, t0 + 30 * day) }.size)
        assertFalse(runBlocking { repo().restoreDeletedTemplate(rohan, id, t0 + 31 * day) })
        val again = runBlocking { repo().dao.insert(TemplateEntity(0, rohan, "Legs", "[]")) }
        runBlocking { repo().deleteTemplateKept(rohan, again, t0); repo().deleteProfile(rohan) }
        assertNull(runBlocking { repo().dao.get("draft:deletedtpl:$rohan") })
    }

    @Test fun `a taken id restores a template as a new row, and a template that is not there is not kept`() {
        val id = runBlocking { repo().dao.insert(TemplateEntity(0, rohan, "Pull", "[]")) }
        runBlocking { repo().deleteTemplateKept(rohan, id, t0) }
        runBlocking { repo().dao.put(TemplateEntity(id, rohan, "Something else", "[]")) }
        assertTrue(runBlocking { repo().restoreDeletedTemplate(rohan, id, t0) })
        assertEquals(listOf("Pull", "Something else"), runBlocking { repo().dao.templatesNow(rohan) }.map { it.name }.sorted())
        assertFalse("a template that does not exist is not kept", runBlocking { repo().deleteTemplateKept(rohan, 9999, t0) })
    }
}
