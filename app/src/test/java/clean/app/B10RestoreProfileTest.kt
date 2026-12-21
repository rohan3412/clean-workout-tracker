package clean.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import clean.app.android.Backup
import clean.app.android.ProfileRestore
import clean.app.data.CleanDb
import clean.app.data.ExerciseSetting
import clean.app.data.Kv
import clean.app.data.MeasurementEntity
import clean.app.data.ProgramEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.core.WorkoutRow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * B10 stage 4 (Rohan's Q15, IP-15): a profile's backup is restored as a new profile (nothing on the phone changes) or over a profile (that profile becomes
 * the backup; the others are untouched; the phone's database is kept aside). Ids are new, program and template links and the kv keys that mention a program
 * follow them, photos go to the new profile's folder, drafts are not carried, and a failure part way leaves the phone exactly as it was. Hand-written data.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B10RestoreProfileTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private var rohan = 0L
    private var anna = 0L
    private var program = 0L
    private fun repo() = Repo(CleanDb.open(context))
    private fun dao() = repo().dao
    private fun row(p: Long, date: String, exercise: String, kg: String, n: String = "1") = RowEntity.of(p, WorkoutRow(n, date, "Push", "3600", exercise, "1", kg, "8", "", "", "", "", ""))
    private fun kv(key: String) = runBlocking { dao().get(key) }

    @After fun seamsBack() { ProfileRestore.midWrite = {} }

    @Before fun seed() {
        CleanDb.close()
        runBlocking {
            val r = repo()
            rohan = r.createProfile("Rohan"); anna = r.createProfile("Anna")
            r.dao.update(r.dao.profilesNow().first { it.id == rohan }.copy(unit = "lb", heightCm = 181.5))
            r.dao.insertRows(listOf(
                row(rohan, "2026-12-08 18:00:00", "Bench Press (Barbell)", "61.2349999", "1"), row(rohan, "2026-12-10 18:00:00", "Barbell Row", "70.0", "2"),
                row(anna, "2026-12-09 07:00:00", "Deadlift (Barbell)", "100.0", "1"),
            ))
            r.dao.insertMeasurements(listOf(MeasurementEntity(0, rohan, "weight.csv", "2026-12-08 07:00:00", "81.30000001")))
            r.dao.put(ExerciseSetting(rohan, "Barbell Row", unit = "kg"))
            program = r.dao.insert(ProgramEntity(0, rohan, "Push Pull"))
            val a = r.dao.insert(TemplateEntity(0, rohan, "Upper A", "[]", programId = program, position = 0))
            r.dao.insert(TemplateEntity(0, rohan, "Upper B", "[]", programId = program, copyOf = a, position = 1))
            r.dao.insert(TemplateEntity(0, rohan, "Plain", "[]"))
            r.dao.put(Kv("programs.current:$rohan", program.toString())); r.dao.put(Kv("checkin:$rohan:$program", "3"))
            r.dao.put(Kv("tag:$rohan:2026-12-08 18:00:00", "heavy")); r.dao.put(Kv("goal.week:$rohan", "4"))
            r.dao.put(Kv("draft:$rohan", """{"name":"Running"}""")); r.dao.put(Kv("draft:rest:$rohan", "1|2"))
            r.dao.put(Kv("goal.week:$anna", "2")); r.dao.put(Kv("theme", "crimson"))
        }
        File(context.filesDir, "photos/$rohan").apply { mkdirs() }.let { File(it, "a.jpg").writeBytes(ByteArray(40) { b -> b.toByte() }) }
        File(context.filesDir, "avatars").apply { mkdirs() }.let { File(it, "$rohan.jpg").writeBytes(ByteArray(20) { 7 }) }
    }

    private fun zipOf(id: Long): File = File(context.cacheDir, "p$id.zip").also { f -> f.outputStream().use { Backup.writeProfile(context, it, id) } }
    private fun profiles() = runBlocking { dao().profilesNow() }
    private fun content(p: Long) = runBlocking { dao().rowsNow(p).map { it.copy(id = 0, profileId = 0) } }

    @Test fun `as a new profile adds it beside the others and changes nothing that was there`() {
        val zip = zipOf(rohan)
        val before = runBlocking { dao().rowsNow(rohan) + dao().rowsNow(anna) }
        val done = ProfileRestore.apply(context, zip, null)
        assertEquals("Rohan (2)", done.name)
        assertEquals(3, profiles().size)
        assertEquals("nothing on the phone changed", before, runBlocking { dao().rowsNow(rohan) + dao().rowsNow(anna) })
        val p = profiles().first { it.id == done.profileId }
        assertEquals("lb", p.unit); assertEquals(181.5, p.heightCm!!, 0.0)
        assertEquals(content(rohan), content(done.profileId))
        assertEquals("the stored number is not rewritten", "61.2349999", runBlocking { dao().rowsNow(done.profileId) }.first().weightKg)
        assertEquals("81.30000001", runBlocking { dao().measurementsNow(done.profileId) }.single().value)
        assertEquals("Barbell Row", runBlocking { dao().settingsNow(done.profileId) }.single().name)
    }

    @Test fun `programs and templates keep their links under new ids and the keys that name a program follow`() {
        val done = ProfileRestore.apply(context, zipOf(rohan), null)
        val programs = runBlocking { dao().programsNow(done.profileId) }
        assertEquals(1, programs.size)
        assertNotEquals(program, programs.single().id)
        val templates = runBlocking { dao().templatesNow(done.profileId) }.associateBy { it.name }
        assertEquals(programs.single().id, templates.getValue("Upper A").programId)
        assertEquals(programs.single().id, templates.getValue("Upper B").programId)
        assertEquals(templates.getValue("Upper A").id, templates.getValue("Upper B").copyOf)
        assertEquals(0L, templates.getValue("Plain").programId)
        assertEquals(programs.single().id.toString(), kv("programs.current:${done.profileId}"))
        assertEquals("3", kv("checkin:${done.profileId}:${programs.single().id}"))
        assertEquals("heavy", kv("tag:${done.profileId}:2026-12-08 18:00:00"))
        assertEquals("4", kv("goal.week:${done.profileId}"))
        assertEquals("the original's program is untouched", program.toString(), kv("programs.current:$rohan"))
    }

    @Test fun `a running workout and the other drafts are not carried, and the identity is new`() {
        val done = ProfileRestore.apply(context, zipOf(rohan), null)
        assertNull(kv("draft:${done.profileId}")); assertNull(kv("draft:rest:${done.profileId}"))
        assertNotNull(kv("profile.uuid:$rohan"))
        assertNull("it gets its own identity at its first backup", kv("profile.uuid:${done.profileId}"))
    }

    @Test fun `photos and the avatar go to the new profile's own folder`() {
        val done = ProfileRestore.apply(context, zipOf(rohan), null)
        assertEquals(40, File(context.filesDir, "photos/${done.profileId}/a.jpg").length())
        assertEquals(20, File(context.filesDir, "avatars/${done.profileId}.jpg").length())
        assertTrue("the original's pictures stay", File(context.filesDir, "photos/$rohan/a.jpg").exists())
    }

    @Test fun `a failure part way leaves the phone and its files exactly as they were`() {
        val zip = zipOf(rohan)
        val before = runBlocking { dao().rowsNow(rohan) + dao().rowsNow(anna) }
        ProfileRestore.midWrite = { throw java.io.IOException("the storage went away") }
        try { ProfileRestore.apply(context, zip, null); fail("should have stopped") } catch (e: Backup.Refused) { assertTrue(e.message!!.contains("Nothing was changed")) }
        assertEquals(2, profiles().size)
        assertEquals(before, runBlocking { dao().rowsNow(rohan) + dao().rowsNow(anna) })
        assertEquals(1, runBlocking { dao().programsNow(rohan) }.size)
        assertEquals(0, runBlocking { dao().programsNow(anna) }.size)
        assertEquals(setOf(rohan.toString()), File(context.filesDir, "photos").list().orEmpty().toSet())
    }

    @Test fun `replace makes the profile the backup again, keeps the others and its identity, and keeps the old database aside`() {
        val zip = zipOf(rohan)
        val uuid = kv("profile.uuid:$rohan")
        runBlocking {
            dao().insertRows(listOf(row(rohan, "2026-12-15 18:00:00", "Squat (Barbell)", "120.0", "3")))
            dao().deleteTemplates(rohan)
            dao().remove("goal.week:$rohan")
            dao().put(Kv("draft:$rohan", "x").also { })
            dao().remove("draft:$rohan")
        }
        val annaBefore = runBlocking { dao().rowsNow(anna) }
        val done = ProfileRestore.apply(context, zip, rohan)
        assertEquals(rohan, done.profileId); assertEquals("Rohan", done.name)
        assertEquals(2, profiles().size)
        assertEquals(2, runBlocking { dao().rowsNow(rohan) }.size)
        assertEquals(3, runBlocking { dao().templatesNow(rohan) }.size)
        assertEquals("4", kv("goal.week:$rohan"))
        assertEquals(uuid, kv("profile.uuid:$rohan"))
        assertEquals(annaBefore, runBlocking { dao().rowsNow(anna) })
        assertEquals("2", kv("goal.week:$anna"))
        assertEquals("crimson", kv("theme"))
        assertTrue("a copy of the phone's database was kept", File(context.filesDir, "before-restore/clean.db").exists())
        val p = profiles().first { it.id == rohan }
        assertEquals("lb", p.unit)
        assertEquals(runBlocking { dao().programsNow(rohan) }.single().id.toString(), kv("programs.current:$rohan"))
    }

    @Test fun `replace is refused while that profile has a workout running`() {
        val zip = zipOf(rohan)
        try { ProfileRestore.apply(context, zip, rohan); fail("should refuse") } catch (e: Backup.Refused) { assertTrue(e.message!!.contains("running")) }
        assertEquals(2, runBlocking { dao().rowsNow(rohan) }.size)
    }

    @Test fun `a whole-app backup is not taken as a profile and a profile backup is not taken as the whole app`() {
        val whole = File(context.cacheDir, "whole.zip").also { f -> f.outputStream().use { Backup.write(context, it) } }
        try { ProfileRestore.apply(context, whole, null); fail("should refuse") } catch (e: Backup.Refused) { assertTrue(e.message!!.contains("whole app")) }
        try { Backup.apply(context, zipOf(rohan)); fail("should refuse") } catch (e: Backup.Refused) { assertTrue(e.message!!.contains("profile")) }
        assertEquals(2, profiles().size)
    }

    @Test fun `restoring the same backup twice as new gives two profiles with their own numbers`() {
        val zip = zipOf(rohan)
        val a = ProfileRestore.apply(context, zip, null); val b = ProfileRestore.apply(context, zip, null)
        assertEquals(setOf("Rohan", "Anna", "Rohan (2)", "Rohan (3)"), profiles().map { it.name }.toSet())
        assertEquals(content(a.profileId), content(b.profileId))
        assertFalse(a.profileId == b.profileId)
    }
}
