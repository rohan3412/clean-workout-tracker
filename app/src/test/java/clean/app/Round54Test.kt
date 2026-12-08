package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Repo
import clean.app.data.open
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Round 54 (2026-12-05): a file with a workout dated on a day its month does not have (31 April, 29 February in a common year) is
 * named in the import preview before anything is written. The rows are still added as written; only workouts new to the profile count.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Round54Test {
    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""

    private fun csv(vararg days: String): ByteArray {
        val rows = days.mapIndexed { n, day -> "\"${n + 1}\";\"$day 18:00:00\";\"Push\";\"3600\";\"Bench Press (Barbell)\";\"1\";\"60.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" }
        return (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()
    }

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    @Test fun anImpossibleDateIsNamedInThePreviewAndStillImported() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Dates")
        val import = repo.previewWorkouts(id, csv("2025-04-30", "2025-04-31", "2023-02-29", "2024-02-29"))
        assertEquals(listOf("2025-04-31 18:00:00", "2023-02-29 18:00:00"), import.impossible)
        assertEquals("2 workouts are dated on days their month does not have (31 April 2025, 29 February 2023): kept as written, shown on the month's last day", impossibleLine(import.impossible))
        repo.commit(id, import)
        // Kept as written: the stored text is the file's.
        assertTrue(repo.rows(id).any { it.date == "2025-04-31 18:00:00" })
        // Importing the file again adds nothing, so nothing is named.
        assertEquals(emptyList<String>(), repo.previewWorkouts(id, csv("2025-04-31")).impossible)
    }

    @Test fun theLineNamesThreeAndCountsTheRest() {
        assertNull(impossibleLine(emptyList()))
        assertEquals("1 workout is dated on a day its month does not have (31 June 2024): kept as written, shown on the month's last day", impossibleLine(listOf("2024-06-31 07:00:00")))
        val five = listOf("2024-06-31 07:00:00", "2024-09-31 07:00:00", "2024-11-31 07:00:00", "2023-02-30 07:00:00", "2023-04-31 07:00:00")
        assertEquals("5 workouts are dated on days their month does not have (31 June 2024, 31 September 2024, 31 November 2024 and 2 more): kept as written, shown on the month's last day", impossibleLine(five))
    }

    @Test fun anOrdinaryFileNamesNothing() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Plain")
        assertEquals(emptyList<String>(), repo.previewWorkouts(id, csv("2024-02-29", "2025-12-31")).impossible)
    }
}
