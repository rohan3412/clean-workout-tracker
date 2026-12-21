package clean.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import clean.app.android.Backup
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.MeasurementEntity
import clean.app.data.Profile
import clean.app.data.ProgramEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.WorkoutRow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
 * B10 stage 2 (Rohan's Q15, IP-15/17): a per-profile backup is a real zip of that profile only: its rows, templates, programs, kv keys, photos, moments and
 * avatar, and nothing of the others, not even in the file's free pages. Its manifest names the profile, and an older Clean refuses it instead of
 * restoring it over everything. Deleting a profile removes every key the registry names. Two hand-written profiles.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B10ProfileZipTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private var rohan = 0L
    private var anna = 0L
    private fun repo() = Repo(CleanDb.open(context))
    private fun row(p: Long, date: String, exercise: String, kg: String) = RowEntity.of(p, WorkoutRow("1", date, "Push", "3600", exercise, "1", kg, "8", "", "", "", "", ""))

    @Before fun seed() {
        CleanDb.close()
        runBlocking {
            val r = repo()
            rohan = r.createProfile("Rohan"); anna = r.createProfile("Anna")
            r.dao.insertRows(listOf(row(rohan, "2026-12-08 18:00:00", "Bench Press (Barbell)", "60.0"), row(anna, "2026-12-09 07:00:00", "Zercher Squat Qx9", "45.0")))
            r.dao.insert(TemplateEntity(0, rohan, "Upper body", "[]")); r.dao.insert(TemplateEntity(0, anna, "Annas Legs Qx9", "[]"))
            r.dao.insertMeasurements(listOf(MeasurementEntity(0, anna, "weight.csv", "2026-12-09 07:00:00", "58.5")))
            for (id in listOf(rohan, anna)) {
                r.dao.put(Kv("welcome:$id", "done")); r.dao.put(Kv("tag:$id:2026-12-08 18:00:00", "t$id")); r.dao.put(Kv("prog:$id:Bench", "x$id"))
                r.dao.put(Kv("goal.week:$id", "g$id")); r.dao.put(Kv("checkin:$id:5", "c$id")); r.dao.put(Kv("gym.main:$id", "Home$id"))
            }
            r.dao.put(Kv("theme", "crimson")); r.dao.put(Kv("autobackup.folder", "content://x"))
        }
        for ((id, n) in listOf(rohan to "a", anna to "b")) {
            File(context.filesDir, "photos/$id").apply { mkdirs() }.let { File(it, "$n.jpg").writeBytes(ByteArray(40) { b -> b.toByte() }) }
            File(context.filesDir, "moments/$id").apply { mkdirs() }.let { File(it, "$n.jpg").writeBytes(ByteArray(30)) }
            File(context.filesDir, "avatars").apply { mkdirs() }.let { File(it, "$id.jpg").writeBytes(ByteArray(20)) }
        }
    }

    private fun zipOf(id: Long): File = File(context.cacheDir, "p$id.zip").also { f -> f.outputStream().use { Backup.writeProfile(context, it, id) } }

    private fun <T> inDb(zip: File, read: (SQLiteDatabase) -> T): T {
        val db = File(context.cacheDir, "inspect.db")
        ZipFile(zip).use { z -> z.getInputStream(z.getEntry("clean.db")).use { i -> db.outputStream().use { i.copyTo(it) } } }
        return SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READONLY).use(read)
    }

    private fun count(db: SQLiteDatabase, sql: String) = db.rawQuery(sql, null).use { it.moveToFirst(); it.getInt(0) }

    @Test fun `the profile zip holds that profile only and the manifest names it`() {
        val zip = zipOf(rohan)
        val m = ZipFile(zip).use { z -> Backup.readManifest(z.getInputStream(z.getEntry(Backup.MANIFEST)).readBytes().decodeToString()) }
        assertTrue(m.isProfile); assertEquals(rohan, m.profileId); assertEquals("Rohan", m.profileName); assertTrue(m.profileUuid.length >= 32)
        inDb(zip) { db ->
            assertEquals(listOf("Rohan"), db.rawQuery("SELECT name FROM profile", null).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() })
            assertEquals(1, count(db, "SELECT COUNT(*) FROM workout_row"))
            assertEquals(1, count(db, "SELECT COUNT(*) FROM template"))
            assertEquals(0, count(db, "SELECT COUNT(*) FROM measurement"))
            assertEquals("none of Anna's keys", 0, count(db, "SELECT COUNT(*) FROM kv WHERE `key` IN ('welcome:$anna','goal.week:$anna','gym.main:$anna') OR `key` LIKE 'tag:$anna:%' OR `key` LIKE 'prog:$anna:%' OR `key` LIKE 'checkin:$anna:%'"))
            assertEquals(4, count(db, "SELECT COUNT(*) FROM kv WHERE `key` IN ('welcome:$rohan','goal.week:$rohan','gym.main:$rohan','profile.uuid:$rohan')"))
            assertEquals("the app-wide options stay", 1, count(db, "SELECT COUNT(*) FROM kv WHERE `key` = 'theme'"))
            assertEquals("the folder of the scheduled backup is not carried", 0, count(db, "SELECT COUNT(*) FROM kv WHERE `key` LIKE 'autobackup.%'"))
        }
    }

    @Test fun `nothing of the other profile is left in the file, not even in free pages`() {
        val zip = zipOf(rohan)
        val bytes = File(context.cacheDir, "inspect.db").also { inDb(zip) { } }.readBytes().decodeToString(throwOnInvalidSequence = false)
        assertFalse("Anna's exercise is still in the file", "Zercher Squat Qx9" in bytes)
        assertFalse("Anna's template is still in the file", "Annas Legs Qx9" in bytes)
    }

    @Test fun `only that profile's photos, moments and avatar are carried`() {
        val names = ZipFile(zipOf(anna)).use { z -> z.entries().toList().map { it.name }.filter { it.startsWith("files/") }.sorted() }
        assertEquals(listOf("files/avatars/$anna.jpg", "files/moments/$anna/b.jpg", "files/photos/$anna/b.jpg"), names)
    }

    @Test fun `the profile keeps one identity across backups`() {
        val a = ZipFile(zipOf(rohan)).use { z -> Backup.readManifest(z.getInputStream(z.getEntry(Backup.MANIFEST)).readBytes().decodeToString()).profileUuid }
        val b = ZipFile(zipOf(rohan)).use { z -> Backup.readManifest(z.getInputStream(z.getEntry(Backup.MANIFEST)).readBytes().decodeToString()).profileUuid }
        assertEquals(a, b)
        val other = ZipFile(zipOf(anna)).use { z -> Backup.readManifest(z.getInputStream(z.getEntry(Backup.MANIFEST)).readBytes().decodeToString()).profileUuid }
        assertTrue(a != other)
    }

    @Test fun `the live database is not changed by making a profile backup, apart from the identity`() {
        val before = runBlocking { repo().dao.rowsNow(anna) + repo().dao.rowsNow(rohan) }
        zipOf(rohan)
        assertEquals(before, runBlocking { repo().dao.rowsNow(anna) + repo().dao.rowsNow(rohan) })
        assertEquals(2, runBlocking { repo().dao.profilesNow() }.size)
    }

    @Test fun `a restore over everything refuses a profile backup and changes nothing`() {
        val zip = zipOf(rohan)
        try { Backup.apply(context, zip); org.junit.Assert.fail("should refuse") } catch (e: Backup.Refused) { assertTrue(e.message!!.contains("profile")) }
        assertEquals(2, runBlocking { repo().dao.profilesNow() }.size)
    }

    @Test fun `deleting a profile leaves none of its keys behind`() {
        runBlocking {
            val r = repo()
            for (k in listOf("gym.ask:$anna", "named:$anna", "glint.seen:$anna", "ring.closed:$anna", "breath.day:$anna", "weekpill:$anna", "checkin:$anna:7", "profile.uuid:$anna")) r.dao.put(Kv(k, "x"))
            r.deleteProfile(anna)
            val left = r.dao.profilesNow().size
            assertEquals(1, left)
            for (k in listOf("gym.ask:$anna", "named:$anna", "glint.seen:$anna", "ring.closed:$anna", "breath.day:$anna", "weekpill:$anna", "checkin:$anna:7", "profile.uuid:$anna", "goal.week:$anna", "gym.main:$anna", "welcome:$anna", "prog:$anna:Bench", "tag:$anna:2026-12-08 18:00:00"))
                assertNull("$k was left", r.dao.get(k))
            assertNotNull("Rohan's keys stay", r.dao.get("goal.week:$rohan"))
            assertNotNull(r.dao.get("checkin:$rohan:5"))
        }
    }
}
