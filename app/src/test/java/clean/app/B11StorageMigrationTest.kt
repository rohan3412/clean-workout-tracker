package clean.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import java.io.File
import java.nio.file.Files

/**
 * B11 (audit AI-4, Q23): the iPhone's data moves once from Documents to Application Support. The move must never lose data, whenever it is interrupted:
 * checked with a fake file system that fails at each step.
 */
@Category(Regression::class)
class B11StorageMigrationTest {
    private class Disk(val top: File, var failMove: Boolean = false, var failCopyOf: String? = null) : MigrationFs {
        private fun f(p: String) = File(p)
        override fun exists(path: String) = f(path).exists()
        override fun mkdirs(path: String) { f(path).mkdirs() }
        override fun write(path: String, text: String): Boolean { f(path).parentFile.mkdirs(); f(path).writeText(text); return true }
        override fun copy(from: String, to: String): Boolean {
            if (failCopyOf != null && from.endsWith(failCopyOf!!)) return false
            f(to).parentFile.mkdirs(); return f(from).copyRecursively(f(to), overwrite = true)
        }
        override fun move(from: String, to: String): Boolean = !failMove && f(to).parentFile.let { it.mkdirs(); f(from).renameTo(f(to)) }
        override fun delete(path: String) { f(path).deleteRecursively() }
    }

    private fun scene(): Triple<File, File, File> {
        val top = Files.createTempDirectory("b11mig").toFile()
        val legacy = File(top, "Documents").apply { mkdirs() }
        File(legacy, "clean.db").writeText("db"); File(legacy, "clean.db-wal").writeText("wal"); File(legacy, "clean.db-shm").writeText("shm")
        File(legacy, "photos/1").mkdirs(); File(legacy, "photos/1/a.jpg").writeText("photo")
        File(legacy, "Strong backup.zip").writeText("not ours")
        return Triple(legacy, File(top, "Support/Clean"), File(top, "Support/Clean.staging"))
    }

    @Test fun `the data moves, the log with the database, and the old copies are gone`() {
        val (legacy, root, staging) = scene()
        val ok = StorageMigration.run(Disk(legacy.parentFile), legacy.path, root.path, staging.path)
        assertTrue(ok)
        assertEquals(listOf("db", "wal", "shm", "photo"), listOf("clean.db", "clean.db-wal", "clean.db-shm", "photos/1/a.jpg").map { File(root, it).readText() })
        assertTrue(File(root, StorageMigration.MARKER).exists())
        assertFalse(File(legacy, "clean.db").exists()); assertFalse(File(legacy, "photos").exists())
        assertTrue("a file that is not the app's is left where it was", File(legacy, "Strong backup.zip").exists())
        assertFalse(staging.exists())
    }

    @Test fun `killed while copying, nothing is lost and the next start moves it`() {
        val (legacy, root, staging) = scene()
        val disk = Disk(legacy.parentFile, failCopyOf = "photos")
        assertFalse(StorageMigration.run(disk, legacy.path, root.path, staging.path))
        assertTrue(File(legacy, "clean.db").exists() && File(legacy, "photos/1/a.jpg").exists())
        assertFalse("no half-made new folder", root.exists())
        disk.failCopyOf = null
        assertTrue(StorageMigration.run(disk, legacy.path, root.path, staging.path))
        assertEquals("db", File(root, "clean.db").readText())
    }

    @Test fun `killed at the rename, the old data stays in use and nothing half-new is taken for the real one`() {
        val (legacy, root, staging) = scene()
        val disk = Disk(legacy.parentFile, failMove = true)
        assertFalse(StorageMigration.run(disk, legacy.path, root.path, staging.path))
        assertTrue(File(legacy, "clean.db-wal").exists())
        assertFalse(root.exists())
        disk.failMove = false
        assertTrue(StorageMigration.run(disk, legacy.path, root.path, staging.path))
    }

    @Test fun `killed after the rename, the next start only finishes deleting the old copies`() {
        val (legacy, root, staging) = scene()
        val disk = Disk(legacy.parentFile)
        assertTrue(StorageMigration.run(disk, legacy.path, root.path, staging.path))
        File(root, "clean.db").writeText("newer db")
        File(legacy, "clean.db").writeText("stale copy left by the interruption")
        assertTrue(StorageMigration.run(disk, legacy.path, root.path, staging.path))
        assertEquals("what the new place holds is never overwritten by the old", "newer db", File(root, "clean.db").readText())
        assertFalse(File(legacy, "clean.db").exists())
    }

    @Test fun `a new install just gets the folder and a folder that is not ours is left alone`() {
        val top = Files.createTempDirectory("b11fresh").toFile()
        val legacy = File(top, "Documents").apply { mkdirs() }
        val root = File(top, "Support/Clean"); val staging = File(top, "Support/Clean.staging")
        assertTrue(StorageMigration.run(Disk(top), legacy.path, root.path, staging.path))
        assertTrue(File(root, StorageMigration.MARKER).exists())
        val other = File(top, "Support2/Clean").apply { mkdirs() }
        File(other, "x").writeText("someone else's")
        assertFalse(StorageMigration.run(Disk(top), legacy.path, other.path, File(top, "Support2/Clean.staging").path))
        assertEquals("someone else's", File(other, "x").readText())
    }
}
