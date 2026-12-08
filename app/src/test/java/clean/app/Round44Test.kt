package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Repo
import clean.app.data.open
import clean.core.NameLikeness
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Round 44 (2026-12-02, I-049): a file with names close to ones the profile or the library has is reviewed before it is added. The review lists each such name with
 * the one it looks like; the user's choices rename only those names in the rows to add, and with no choices the file's own spelling is written as it is.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Round44Test {
    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""

    private fun csv(day: String, vararg lifts: String): ByteArray {
        val rows = lifts.flatMapIndexed { n, lift -> (1..2).map { set -> "\"${n + 1}\";\"$day 18:00:00\";\"Push\";\"3600\";\"$lift\";\"$set\";\"60.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" } }
        return (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()
    }

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    @Test fun aSimilarNameIsOfferedAndTheChoiceRenamesOnlyItsRows() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Review")
        // The profile already logs "Zottman Curl (Dumbbell)" under that spelling.
        repo.commit(id, repo.previewWorkouts(id, csv("2026-01-05", "Zottman Curl (Dumbbell)")))
        val import = repo.previewWorkouts(id, csv("2026-02-05", "Zotman Curl Dumbbell", "Chest Fly Machine", "Bench Press (Barbell)"))
        val pairs = repo.similarNamesIn(id, import)
        // The exact library name is not reviewed; the two close ones are, the one with more words before (both have two sets).
        assertEquals(setOf("Zotman Curl Dumbbell", "Chest Fly Machine"), pairs.map { it.incoming }.toSet())
        assertEquals("Zottman Curl (Dumbbell)", pairs.first { it.incoming == "Zotman Curl Dumbbell" }.suggested)
        assertEquals(NameLikeness.SAME_WORDS, pairs.first { it.incoming == "Chest Fly Machine" }.why)
        assertEquals(3, import.newExercises)

        // One chosen, one left as it is.
        val renamed = repo.renameIncoming(id, import, mapOf("Zotman Curl Dumbbell" to "Zottman Curl (Dumbbell)"))
        assertEquals(setOf("Zottman Curl (Dumbbell)", "Chest Fly Machine", "Bench Press (Barbell)"), renamed.rows.map { it.exerciseName }.toSet())
        assertEquals(2, renamed.newExercises)
        assertEquals(import.rows.size, renamed.rows.size)
        // Nothing but the name changed on the renamed rows.
        val before = import.rows.filter { it.exerciseName == "Zotman Curl Dumbbell" }
        val after = renamed.rows.filter { it.exerciseName == "Zottman Curl (Dumbbell)" }
        assertEquals(before.map { it.copy(exerciseName = "Zottman Curl (Dumbbell)") }, after)

        repo.commit(id, renamed)
        val stored = repo.rows(id).map { it.exerciseName }
        assertEquals(4, stored.count { it == "Zottman Curl (Dumbbell)" })
        assertEquals(2, stored.count { it == "Chest Fly Machine" })
        assertTrue("Zotman Curl Dumbbell" !in stored)
    }

    @Test fun withNoChoiceTheFilesOwnSpellingIsWrittenAsItIs() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Skip")
        val import = repo.previewWorkouts(id, csv("2026-03-05", "Chest Fly Machine"))
        assertEquals(1, repo.similarNamesIn(id, import).size)
        assertTrue(repo.renameIncoming(id, import, emptyMap()) === import)
        repo.commit(id, import)
        assertEquals(setOf("Chest Fly Machine"), repo.rows(id).map { it.exerciseName }.toSet())
    }

    @Test fun aFileWithOnlyPlainNamesHasNothingToReview() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Plain")
        val import = repo.previewWorkouts(id, csv("2026-04-05", "Bench Press (Barbell)", "Squat (Barbell)"))
        assertTrue(repo.similarNamesIn(id, import).isEmpty())
    }
}
