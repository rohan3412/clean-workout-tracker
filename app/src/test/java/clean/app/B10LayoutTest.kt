package clean.app

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import clean.app.android.AutoBackup
import clean.app.android.Backup
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.WorkoutRow
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * B10 stage 3 (Rohan's Q15, IP-16/17): the chosen folder gets one subfolder per profile (real per-profile zips, `profile.json` with its identity) and an
 * "All profiles" folder with the whole-app zips; each keeps 10 and writes nothing when its data is as it was; a rename follows; a deleted profile's
 * folder is left alone; files already loose in the folder are never touched. Two hand-written profiles.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B10LayoutTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private var rohan = 0L
    private var anna = 0L
    private fun repo() = Repo(CleanDb.open(context))
    private fun at(day: Int, hour: Int = 8) = LocalDateTime.of(2026, 11, day, hour, 0)
    private fun row(p: Long, date: String, exercise: String, kg: String) = RowEntity.of(p, WorkoutRow("1", date, "Push", "3600", exercise, "1", kg, "8", "", "", "", "", ""))

    private lateinit var dir: File
    private lateinit var root: DocumentFile

    @Before fun seed() {
        CleanDb.close()
        runBlocking {
            val r = repo()
            rohan = r.createProfile("Rohan"); anna = r.createProfile("Anna")
            r.dao.insertRows(listOf(row(rohan, "2026-12-08 18:00:00", "Bench Press (Barbell)", "60.0"), row(anna, "2026-12-09 07:00:00", "Deadlift (Barbell)", "100.0")))
        }
        dir = File(context.cacheDir, "layout-" + System.nanoTime()).apply { mkdirs() }
        root = DocumentFile.fromFile(dir)
    }

    private fun zips(sub: String) = File(dir, sub).list().orEmpty().filter { it.endsWith(".zip") }.sorted()
    private fun change(profile: Long, kg: String) = runBlocking { repo().dao.insertRows(listOf(row(profile, "2026-12-1${kg.take(1)} 18:00:00", "Row", kg))) }

    @Test fun `the first run makes a folder for each profile and one for the whole app`() {
        val wrote = AutoBackup.backupAll(context, root, at(1))
        assertEquals(3, wrote.size)
        assertEquals(setOf("Rohan", "Anna", "All profiles"), dir.list().orEmpty().toSet())
        assertEquals(listOf("Clean Rohan 2026-11-01 0800.zip"), zips("Rohan"))
        assertEquals(listOf("Clean Anna 2026-11-01 0800.zip"), zips("Anna"))
        assertEquals(listOf("Clean all 2026-11-01 0800.zip"), zips("All profiles"))
        // They are what they say: Rohan's zip holds Rohan only, the whole-app zip holds both.
        ZipFile(File(dir, "Rohan/Clean Rohan 2026-11-01 0800.zip")).use { z -> assertTrue(Backup.readManifest(z.getInputStream(z.getEntry(Backup.MANIFEST)).bufferedReader().readText()).isProfile) }
        ZipFile(File(dir, "All profiles/Clean all 2026-11-01 0800.zip")).use { z -> assertFalse(Backup.readManifest(z.getInputStream(z.getEntry(Backup.MANIFEST)).bufferedReader().readText()).isProfile) }
        assertTrue(File(dir, "Rohan/profile.json").readText().contains(""""name":"Rohan""""))
    }

    @Test fun `a second run with nothing changed writes nothing anywhere`() {
        AutoBackup.backupAll(context, root, at(1))
        val before = dir.walkTopDown().filter { it.isFile }.map { it.relativeTo(dir).path to it.length() }.sortedBy { it.first }.toList()
        assertEquals(emptyList<String>(), AutoBackup.backupAll(context, root, at(2)))
        assertEquals(before, dir.walkTopDown().filter { it.isFile }.map { it.relativeTo(dir).path to it.length() }.sortedBy { it.first }.toList())
    }

    @Test fun `a change to one profile backs up that profile and the whole app, and leaves the other profile's folder alone`() {
        AutoBackup.backupAll(context, root, at(1))
        change(rohan, "7")
        val wrote = AutoBackup.backupAll(context, root, at(2))
        assertEquals(setOf("Clean Rohan 2026-11-02 0800.zip", "Clean all 2026-11-02 0800.zip"), wrote.toSet())
        assertEquals(1, zips("Anna").size)
        assertEquals(2, zips("Rohan").size)
    }

    @Test fun `each folder keeps ten and an unchanged phone never rotates one out`() {
        for (d in 1..12) { change(rohan, "$d".padStart(2, '5')); AutoBackup.backupAll(context, root, at(d)) }
        assertEquals(10, zips("Rohan").size)
        assertEquals(10, zips("All profiles").size)
        assertEquals(1, zips("Anna").size)
        val before = zips("Rohan")
        for (d in 13..25) AutoBackup.backupAll(context, root, at(d))
        assertEquals(before, zips("Rohan"))
    }

    @Test fun `renaming a profile renames its folder and never makes a second one`() {
        AutoBackup.backupAll(context, root, at(1))
        runBlocking { repo().dao.setProfileName(rohan, "Rohan K") }
        AutoBackup.backupAll(context, root, at(2))
        assertEquals(setOf("Rohan K", "Anna", "All profiles"), dir.list().orEmpty().toSet())
        assertEquals("the old zip came with the folder", 2, zips("Rohan K").size)
        assertTrue(File(dir, "Rohan K/profile.json").readText().contains("Rohan K"))
    }

    @Test fun `two profiles with one name get two folders`() {
        runBlocking { repo().dao.setProfileName(anna, "Rohan") }
        AutoBackup.backupAll(context, root, at(1))
        assertEquals(setOf("Rohan", "Rohan (2)", "All profiles"), dir.list().orEmpty().toSet())
    }

    @Test fun `a deleted profile's folder and backups are left exactly as they were`() {
        AutoBackup.backupAll(context, root, at(1))
        val before = File(dir, "Anna").list().orEmpty().sorted()
        runBlocking { repo().deleteProfile(anna) }
        AutoBackup.backupAll(context, root, at(2))
        assertEquals(before, File(dir, "Anna").list().orEmpty().sorted())
    }

    @Test fun `files loose in the folder from the old layout are never touched`() {
        val old = File(dir, "Clean auto backup 2026-10-01 0800.zip").apply { writeText("an old whole-app backup") }
        val mine = File(dir, "holiday.zip").apply { writeText("not a backup of Clean") }
        for (d in 1..12) { change(rohan, "$d".padStart(2, '5')); AutoBackup.backupAll(context, root, at(d)) }
        assertEquals("an old whole-app backup", old.readText())
        assertEquals("not a backup of Clean", mine.readText())
    }

    @Test fun `one profile failing does not stop the others, and is said`() {
        AutoBackup.backupAll(context, root, at(1))
        File(dir, "Anna").listFiles()!!.forEach { it.delete() }
        File(dir, "Anna").delete()
        File(dir, "Anna").writeText("a file where the folder should be")
        runBlocking { repo().dao.put(Kv("marker", "x")) }
        change(rohan, "8")
        try { AutoBackup.backupAll(context, root, at(2)); org.junit.Assert.fail("the failure should be said") } catch (e: IllegalStateException) { assertTrue(e.message!!, e.message!!.isNotBlank()) }
        assertEquals("Rohan was still backed up", 2, zips("Rohan").size)
        assertEquals("and so was the whole app", 2, zips("All profiles").size)
    }
}
