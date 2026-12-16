package clean.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO

/**
 * Each test here is a failure that happened once and was only caught late (on GitHub, at the sync, or by the user),
 * turned into a check that catches it in the local test run. See "Failure guards" in the build log.
 */
@Category(Regression::class)
class FailureGuardsTest {
    private val root: File = listOf(File(".."), File(".")).first { File(it, "core/src").exists() }

    /** 2026-12-15: a test name with a comma passed on the JVM but broke the iOS build on GitHub. */
    @Test fun `test names in common code compile on iOS`() {
        val illegal = Regex("""[,.;\[\]/<>:\\]""")
        val bad = File(root, "core/src/commonTest").walk().filter { it.extension == "kt" }.flatMap { f ->
            Regex("fun `([^`]*)`").findAll(f.readText()).map { it.groupValues[1] }
                .filter { illegal.containsMatchIn(it) }.map { "${f.name}: $it" }
        }.toList()
        assertTrue("Kotlin/Native rejects , . ; [ ] / < > : \\ in names:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    /** 2026-12-15: a tool script that names the assistant was not excluded, and the sync to public-repo refused. */
    @Test fun `files that go public never name the assistant`() {
        val exclude = File(root, "public-exclude.txt").takeIf { it.exists() }?.readLines().orEmpty()
            .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val words = listOf("clau" + "de", "anthro" + "pic")
        val cmd = listOf("git", "grep", "-I", "-i", "-l") + words.flatMap { listOf("-e", it) } +
            listOf("--", ".", ":(exclude)public-exclude.txt") + exclude.map { ":(exclude)$it" }
        val p = ProcessBuilder(cmd).directory(root).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        val code = p.waitFor()
        assertTrue("git grep failed: $out", code == 0 || code == 1)
        assertEquals("These files would go public and name the assistant; add them to public-exclude.txt or reword", "", out)
    }

    /**
     * 2026-12-16: the import page used `"%.1f".format(...)`, which exists only on the JVM, so the iPhone build failed on GitHub
     * while every local test passed. Common code may not call JVM-only formatting or import `java.*`.
     */
    @Test fun `common code uses nothing that exists only on the JVM`() {
        val bad = Regex("""\"\.format\(|String\.format\(|^import java\.""")
        val out = listOf("core/src/commonMain", "shared/src/commonMain").flatMap { dir ->
            File(root, dir).walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
                f.readLines().withIndex().filter { (_, l) -> bad.containsMatchIn(l) && !l.trimStart().startsWith("//") && !l.trimStart().startsWith("*") && !l.trimStart().startsWith("/*") }
                    .map { (i, l) -> "${f.relativeTo(root)}:${i + 1}: ${l.trim()}" }
            }.toList()
        }
        assertEquals("JVM-only calls in common code (the iPhone build cannot compile them)", "", out.joinToString("\n"))
    }

    /**
     * 2026-12-15: the placeholder icon (11A) was redrawn simplified instead of using the researcher's artwork.
     * The artwork's shape is locked: every accent icon has the same outline as the drawing, and keeps its shading. Since 2026-12-15 (evening)
     * the drawing is the spring-collar c Rohan chose (`tools/logo/art/spring_collar.png`, cut by `tools/logo/icon_spring.py`).
     */
    @Test fun `the launcher icon is the chosen artwork`() {
        val dir = File(root, "app/src/main/res/drawable-xxxhdpi")
        val fg = dir.listFiles { f -> f.name.startsWith("ic_launcher_foreground") }!!.sortedBy { it.name }
        assertEquals(9, fg.size)
        for (f in fg) {
            val img = ImageIO.read(f)
            assertEquals(f.name, FOREGROUND_MASK, alphaHash(f))
            val colours = HashSet<Int>()
            for (y in 0 until img.height) for (x in 0 until img.width) colours += img.getRGB(x, y)
            assertTrue("${f.name} has ${colours.size} colours; a flat redraw has far fewer", colours.size > 2000)
        }
        assertEquals(MONOCHROME_MASK, alphaHash(File(dir, "ic_launcher_monochrome.png")))
    }

    private fun alphaHash(f: File): String {
        val img = ImageIO.read(f)
        val a = ByteArray(img.width * img.height)
        var i = 0
        for (y in 0 until img.height) for (x in 0 until img.width) a[i++] = (img.getRGB(x, y) ushr 24).toByte()
        return MessageDigest.getInstance("SHA-256").digest(a).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val FOREGROUND_MASK = "746bdc9db575f861a4c1bd03e5fe78ef9af1296bcb1951b56fe87096f4d994da"
        const val MONOCHROME_MASK = "3e0dab3781a56c1c5d255971661ec151bc2f366ca9484b12ba930f9af94e0495"
    }
}

/** 2026-12-15: Round39Test aborted its test JVM on GitHub (native graphics first loaded off the test thread); see [TestCleanApplication]. */
@Category(Regression::class)
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35])
class NativeGraphicsGuardTest {
    @Test fun `every test app loads native graphics on the test thread first`() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals(TestCleanApplication::class.java, app.javaClass)
    }
}
