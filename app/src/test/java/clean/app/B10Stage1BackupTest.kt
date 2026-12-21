package clean.app

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import clean.app.android.AutoBackup
import clean.app.android.Backup
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.open
import clean.core.isAutoBackupName
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.After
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

/**
 * B10 stage 1 (Rohan's Q15): the scheduled backup keeps 10 in its folder and makes no new one when the data is the same as in the last, so an old
 * backup is never rotated out for an identical copy. A backup the user deleted by hand is made again. Data is written by hand.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B10Stage1BackupTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun startFresh() = CleanDb.close()
    @After fun putSeamsBack() { AutoBackup.writeZip = { c, out, now -> Backup.write(c, out, now = now) } }

    private fun put(key: String, value: String) = runBlocking { CleanDb.open(context).dao().put(Kv(key, value)) }
    private fun folder(): Pair<File, DocumentFile> {
        val dir = File(context.cacheDir, "b10-" + System.nanoTime()).apply { mkdirs() }
        return dir to DocumentFile.fromFile(dir)
    }
    private fun zips(dir: File) = dir.list().orEmpty().filter(::isAutoBackupName).sorted()
    private fun at(day: Int, hour: Int = 8) = LocalDateTime.of(2026, 11, day, hour, 0)

    @Test fun `a second run with the data unchanged writes nothing and the folder is as it was`() {
        val (dir, folder) = folder()
        put("marker", "squat day")
        val first = AutoBackup.backupInto(context, folder, at(1))
        val before = zips(dir)
        val again = AutoBackup.backupInto(context, folder, at(2))
        assertEquals(listOf(first), before)
        assertEquals("the unchanged run names the backup that already holds this data", first, again)
        assertEquals(before, zips(dir))
    }

    @Test fun `recording the last backup does not make the next run think the data changed`() {
        val (dir, folder) = folder()
        put("marker", "a")
        AutoBackup.backupInto(context, folder, at(1))
        put(clean.app.AutoBackupKeys.LAST, "2026-11-01 08:00:00")
        AutoBackup.backupInto(context, folder, at(2))
        assertEquals(1, zips(dir).size)
    }

    @Test fun `changed data makes a new backup and the old one stays`() {
        val (dir, folder) = folder()
        put("marker", "a")
        AutoBackup.backupInto(context, folder, at(1))
        put("marker", "b")
        AutoBackup.backupInto(context, folder, at(2))
        assertEquals(2, zips(dir).size)
    }

    @Test fun `eleven different backups leave ten and the oldest goes`() {
        val (dir, folder) = folder()
        for (day in 1..11) { put("marker", "day $day"); AutoBackup.backupInto(context, folder, at(day)) }
        val left = zips(dir)
        assertEquals(10, left.size)
        assertFalse("the oldest should be the one removed", left.any { "2026-11-01" in it })
        assertTrue(left.any { "2026-11-11" in it })
    }

    @Test fun `unchanged runs never rotate anything out of a full folder`() {
        val (dir, folder) = folder()
        for (day in 1..10) { put("marker", "day $day"); AutoBackup.backupInto(context, folder, at(day)) }
        val full = zips(dir)
        for (day in 11..20) AutoBackup.backupInto(context, folder, at(day))
        assertEquals(full, zips(dir))
    }

    @Test fun `a backup deleted by hand is made again even if the data is the same`() {
        val (dir, folder) = folder()
        put("marker", "a")
        val name = AutoBackup.backupInto(context, folder, at(1))
        File(dir, name).delete()
        AutoBackup.backupInto(context, folder, at(2))
        assertEquals(1, zips(dir).size)
    }

    @Test fun `a changed photo file counts as a change`() {
        val (dir, folder) = folder()
        put("marker", "a")
        AutoBackup.backupInto(context, folder, at(1))
        File(context.filesDir, "photos/1").apply { mkdirs() }.let { File(it, "a.jpg").writeBytes(ByteArray(300) { n -> n.toByte() }) }
        AutoBackup.backupInto(context, folder, at(2))
        assertEquals(2, zips(dir).size)
    }

    // --- "Back up now": the same data as the latest backup is warned about, not copied ---

    private fun allZips(dir: File) = dir.walkTopDown().filter { it.isFile && it.name.endsWith(".zip") }.map { it.relativeTo(dir).path }.sorted().toList()

    @Test fun `back up now says the data is the same as the latest backup and writes nothing, unless it is forced`() {
        val (dir, folder) = folder()
        AutoBackup.openFolder = { _, _ -> folder }
        put(AutoBackupKeys.FOLDER, "content://fake/tree")
        try {
            put("marker", "a")
            assertEquals(null, runBlocking { AutoBackup.attempt(context) })
            val written = allZips(dir)
            assertEquals(1, written.size)
            assertEquals(AutoBackupKeys.SAME, runBlocking { AutoBackup.attempt(context) })
            assertEquals(written, allZips(dir))
            // The warning is not an error and the scheduled run counts it as done.
            assertEquals(null, runBlocking { CleanDb.open(context).dao().get(AutoBackupKeys.ERROR) })
            assertTrue(runBlocking { AutoBackup.run(context) })
            // After a change a new backup is made as usual (in the same minute it takes the place of the first).
            put("marker", "b")
            assertEquals(null, runBlocking { AutoBackup.attempt(context) })
            // Back up anyway writes even though nothing changed.
            assertEquals(null, runBlocking { AutoBackup.attempt(context, force = true) })
        } finally {
            AutoBackup.openFolder = { c, tree -> DocumentFile.fromTreeUri(c, android.net.Uri.parse(tree)) }
        }
    }
}
