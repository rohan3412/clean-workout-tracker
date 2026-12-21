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
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/**
 * B1 stage 3 (audit 2026-12-16): KB-4 an Android restore copies the old database aside before it closes it, and a failure after the close says the
 * app must start again; KB-7 a scheduled backup is written under a name no backup count looks at, checked, and only then given its name; KB-3 the
 * iPhone restore keeps a copy, stages everything, and only then replaces (its file calls are faked here: the iOS ones only compile on CI).
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B1BackupTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    // Each test has its own app folder under Robolectric, so the one shared database of the last test is let go first.
    @Before fun startFresh() = CleanDb.close()

    @After fun putSeamsBack() {
        Backup.copyFile = { from, to -> from.copyTo(to) }
        Backup.afterClose = {}
        AutoBackup.writeZip = { c, out, now -> Backup.write(c, out, now = now) }
    }

    private fun marker(value: String) = runBlocking { CleanDb.open(context).dao().put(Kv("marker", value)) }
    private fun marker() = runBlocking { CleanDb.open(context).dao().get("marker") }

    private fun backupFile(): File = File(context.cacheDir, "mine.zip").also { f -> f.outputStream().use { Backup.write(context, it) } }

    // --- KB-4 ---

    @Test fun `a restore that cannot copy the old database aside leaves the database open and the data as it was`() {
        marker("backup")
        val zip = backupFile()
        marker("now")
        val db = CleanDb.open(context)
        Backup.copyFile = { _, _ -> throw IOException("No space left on device") }
        try { Backup.apply(context, zip); fail("the restore should have stopped") } catch (e: IOException) { /* stopped before anything was closed */ }
        assertTrue("the database was closed before the copy failed", db.isOpen)
        assertEquals("now", marker())
    }

    @Test fun `a failure after the database is closed is reported as one the app must restart for`() {
        marker("backup")
        val zip = backupFile()
        marker("now")
        Backup.afterClose = { throw IOException("The storage went away") }
        try { Backup.apply(context, zip); fail("the restore should have stopped") } catch (e: BackupFormat.Interrupted) { assertTrue(e.message!!.isNotBlank()) }
    }

    @Test fun `a restore that works puts the backup's data back and keeps the old database aside`() {
        marker("backup")
        val zip = backupFile()
        marker("now")
        Backup.apply(context, zip)
        assertEquals("backup", marker())
        assertTrue(File(context.filesDir, "before-restore/clean.db").exists())
    }

    // --- KB-7 ---

    private fun folder(): Pair<File, DocumentFile> {
        val dir = File(context.cacheDir, "auto-" + System.nanoTime()).apply { mkdirs() }
        return dir to DocumentFile.fromFile(dir)
    }

    private val at = LocalDateTime.of(2026, 11, 7, 8, 0)

    @Test fun `while a scheduled backup is being written no file in the folder has a backup's name`() {
        val (dir, folder) = folder()
        var during: List<String> = emptyList()
        AutoBackup.writeZip = { c, out, now -> out.write("PK".toByteArray()); during = dir.list().orEmpty().toList(); Backup.write(c, out, now = now) }
        // The writer above leaves a stray header in front of a real zip, so the check at the end refuses it; only the folder during the write matters here.
        runCatching { AutoBackup.backupInto(context, folder, at, force = true) }
        assertEquals("a half-written file counted as a backup: $during", emptyList<String>(), during.filter { isAutoBackupName(it) })
    }

    @Test fun `a backup that stops part way leaves nothing behind and the older ones stay`() {
        val (dir, folder) = folder()
        for (day in 1..3) AutoBackup.backupInto(context, folder, LocalDateTime.of(2026, 11, day, 8, 0), force = true)
        val before = dir.list().orEmpty().sorted()
        AutoBackup.writeZip = { _, out, _ -> out.write("PK\u0003\u0004 and then the phone died".toByteArray()); throw IOException("killed") }
        try { AutoBackup.backupInto(context, folder, at, keep = 2, force = true); fail("the backup should have failed") } catch (e: IOException) { /* reported */ }
        assertEquals(before, dir.list().orEmpty().sorted())
    }

    @Test fun `a file that is not a whole zip is refused before older backups are deleted`() {
        val (dir, folder) = folder()
        for (day in 1..3) AutoBackup.backupInto(context, folder, LocalDateTime.of(2026, 11, day, 8, 0), force = true)
        val before = dir.list().orEmpty().sorted()
        AutoBackup.writeZip = { _, out, _ -> out.write("this is not a zip at all".toByteArray()) }
        try { AutoBackup.backupInto(context, folder, at, keep = 2, force = true); fail("a bad file should be refused") } catch (e: IllegalStateException) { assertTrue(e.message!!.isNotBlank()) }
        assertEquals(before, dir.list().orEmpty().sorted())
    }

    @Test fun `a leftover from a killed run is cleared at the next run and never counts as one of the kept`() {
        val (dir, folder) = folder()
        for (day in 1..2) AutoBackup.backupInto(context, folder, LocalDateTime.of(2026, 11, day, 8, 0), force = true)
        File(dir, "Clean auto backup 2026-11-03 0800.tmp").writeText("PK half")
        val name = AutoBackup.backupInto(context, folder, at, keep = 3, force = true)
        assertEquals(
            listOf("Clean auto backup 2026-11-01 0800.zip", "Clean auto backup 2026-11-02 0800.zip", name),
            dir.list().orEmpty().sorted(),
        )
    }

    // --- KB-3 ---

    /** Files by path in memory; [failWrite] and [failCopy] name a path whose write or copy is refused, [failMove] a destination whose move is. */
    private class FakeFs(val files: MutableMap<String, String> = LinkedHashMap(), val failWrite: String? = null, val failCopy: String? = null, val failMove: String? = null) : RestoreFs {
        val log = ArrayList<String>()
        override fun exists(path: String) = path in files || files.keys.any { it.startsWith("$path/") }
        override fun write(path: String, bytes: ByteArray): Boolean { log += "write $path"; if (failWrite != null && path.endsWith(failWrite)) return false; files[path] = bytes.decodeToString(); return true }
        override fun copy(from: String, to: String): Boolean { log += "copy $from"; if (failCopy != null && to.endsWith(failCopy)) return false; files[to] = files[from] ?: return false; return true }
        override fun move(from: String, to: String): Boolean {
            log += "move $from"
            if (failMove != null && to.endsWith(failMove)) return false
            val moved = files.keys.filter { it == from || it.startsWith("$from/") }
            if (moved.isEmpty()) return false
            for (k in moved) files[to + k.removePrefix(from)] = files.remove(k)!!
            return true
        }
        override fun delete(path: String) { log += "delete $path"; files.keys.filter { it == path || it.startsWith("$path/") }.forEach { files.remove(it) } }
    }

    private fun phone(vararg extra: Pair<String, String>) = FakeFs(linkedMapOf("/root/clean.db" to "old db", "/root/clean.db-wal" to "old log", "/root/photos/1/a.jpg" to "old photo", *extra))

    private fun restore(fs: FakeFs, closed: () -> Unit = {}, carried: List<Pair<String, String>> = listOf("photos/1/b.jpg" to "new photo")) =
        RestoreWrite.swap(fs, "/root", "/tmp", "clean.db", "new db".toByteArray(), listOf("photos", "moments"), carried.map { (n, c) -> n to { c.toByteArray() } }, closed)

    @Test fun `an iPhone restore keeps the old database and log aside, then holds the backup's files and nothing else`() {
        val fs = phone()
        restore(fs)
        assertEquals("new db", fs.files["/root/clean.db"])
        assertEquals("old db", fs.files["/root/before-restore/clean.db"])
        assertEquals("old log", fs.files["/root/before-restore/clean.db-wal"])
        assertEquals("new photo", fs.files["/root/photos/1/b.jpg"])
        assertFalse(fs.files.containsKey("/root/photos/1/a.jpg"))
        assertFalse(fs.files.containsKey("/root/clean.db-wal"))
        assertTrue("staging left behind: ${fs.files.keys}", fs.files.keys.none { it.startsWith("/tmp") })
    }

    @Test fun `an iPhone restore that cannot copy the old database aside changes nothing and closes nothing`() {
        val fs = FakeFs(phone().files, failCopy = "before-restore/clean.db")
        var closed = false
        try { restore(fs, { closed = true }); fail("the restore should have stopped") } catch (e: BackupFormat.Refused) { assertTrue(e.message!!.isNotBlank()) }
        assertFalse("the database was closed with no copy kept", closed)
        assertEquals("old db", fs.files["/root/clean.db"])
        assertEquals("old photo", fs.files["/root/photos/1/a.jpg"])
    }

    @Test fun `an iPhone restore whose photo cannot be written changes nothing and closes nothing`() {
        val fs = FakeFs(phone().files, failWrite = "b.jpg")
        var closed = false
        try { restore(fs, { closed = true }); fail("the restore should have stopped") } catch (e: BackupFormat.Refused) { assertTrue(e.message!!.isNotBlank()) }
        assertFalse(closed)
        assertEquals("old db", fs.files["/root/clean.db"])
        assertEquals("old photo", fs.files["/root/photos/1/a.jpg"])
        assertTrue(fs.files.keys.none { it.startsWith("/tmp") })
    }

    @Test fun `an iPhone restore that cannot put the new database in place puts the old one back`() {
        val fs = FakeFs(phone().files, failMove = "/root/clean.db")
        try { restore(fs); fail("the restore should have stopped") } catch (e: BackupFormat.Interrupted) { assertTrue(e.message!!.isNotBlank()) }
        assertEquals("old db", fs.files["/root/clean.db"])
    }
}
