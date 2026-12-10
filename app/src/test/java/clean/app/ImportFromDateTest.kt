package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Repo
import clean.app.data.cutTo
import clean.app.data.open
import clean.core.ImportFrom
import clean.core.MeasurementEntry
import clean.core.MeasurementFile
import clean.core.Measurements
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Import from a date (2026-12-10): a workout file or a measurements zip can be cut to the workouts or entries from a date on before anything is
 * written. Rows kept are stored as read; "All" is the import as it always was.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImportFromDateTest {
    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""
    private val today = LocalDate.now()
    private fun day(daysAgo: Int) = today.minusDays(daysAgo.toLong()).toString()

    /** One workout per entry of [daysAgo], oldest first as Strong writes them, two sets each; names carry a trailing space on purpose. */
    private fun csv(vararg daysAgo: Int): ByteArray {
        val rows = daysAgo.mapIndexed { n, d -> (1..2).map { set -> "\"${n + 1}\";\"${day(d)} 18:00:00\";\"Push \";\"3600\";\"Bench Press (Barbell) \";\"$set\";\"60.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" } }.flatten()
        return (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()
    }

    private fun repo(): Repo {
        if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext())
        return Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
    }

    @Test fun lastSixMonthsStoresOnlyTheNewerWorkoutsAndTheSentenceCountsThem() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("From")
        val bytes = csv(400, 300, 100, 10)
        val import = repo.previewWorkouts(id, bytes)
        assertEquals(4, import.workouts)
        val cut = import.cutTo(ImportFrom.LAST_6_MONTHS, today, null)
        assertEquals(2, cut.workouts)
        assertEquals("2 workouts from ${dayMonth(today.minusDays(100))} kept, 2 older skipped", workoutsFromSentence(import, cut))
        repo.commit(id, cut)
        val stored = repo.rows(id)
        assertEquals(4, stored.size)
        assertEquals(setOf("${day(100)} 18:00:00", "${day(10)} 18:00:00"), stored.map { it.date }.toSet())
        // Stored as read: no trimming.
        assertTrue(stored.all { it.workoutName == "Push " && it.exerciseName == "Bench Press (Barbell) " })
        // What was kept exports as exactly the matching lines of the file, in order (the workouts are numbered again from 1, so the first field is set aside).
        fun rest(text: String) = text.split('\n').drop(1).map { it.substringAfter(";") }
        assertEquals(rest(String(bytes)).drop(4), rest(String(repo.exportWorkouts(id))))
    }

    @Test fun allStoresEverythingAsBefore() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("All")
        val bytes = csv(400, 300, 100, 10)
        val import = repo.previewWorkouts(id, bytes)
        assertSame(import, import.cutTo(ImportFrom.ALL, today, null))
        assertNull(workoutsFromSentence(import, import))
        repo.commit(id, import.cutTo(ImportFrom.ALL, today, null))
        assertEquals(String(bytes), String(repo.exportWorkouts(id)))
    }

    @Test fun sinceMyLastNeedsStoredWorkoutsAndKeepsOnlyNewerOnes() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Since")
        val first = repo.previewWorkouts(id, csv(400, 300))
        assertNull(first.newestStored)
        assertEquals(2, first.cutTo(ImportFrom.SINCE_LAST, today, null).workouts)
        repo.commit(id, first)
        val next = repo.previewWorkouts(id, csv(400, 300, 100, 10))
        assertEquals("${day(300)} 18:00:00", next.newestStored)
        val cut = next.cutTo(ImportFrom.SINCE_LAST, today, null)
        assertEquals(2, cut.workouts)
        repo.commit(id, cut)
        assertEquals(8, repo.rows(id).size)
    }

    @Test fun aPickedDateKeepsThatDayAndAfter() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Pick")
        val import = repo.previewWorkouts(id, csv(400, 300, 100, 10))
        val cut = import.cutTo(ImportFrom.PICK, today, today.minusDays(300))
        assertEquals(3, cut.workouts)
        assertEquals("3 workouts from ${dayMonth(today.minusDays(300))} kept, 1 older skipped", workoutsFromSentence(import, cut))
        assertEquals("No workouts kept, 4 older skipped", workoutsFromSentence(import, import.cutTo(ImportFrom.PICK, today, today.plusDays(1))))
    }

    private fun zip(vararg weights: Pair<Int, String>, waist: List<Pair<Int, String>> = emptyList()): ByteArray = Measurements.writeZip(
        listOf(
            MeasurementFile("weight.csv", "Weight (kg)", weights.map { (d, v) -> MeasurementEntry("${day(d)} 07:00:00", v) }),
            MeasurementFile("waist.csv", "Waist (cm)", waist.map { (d, v) -> MeasurementEntry("${day(d)} 07:00:00", v) }),
        ), 0L,
    )

    @Test fun measurementsAreCutByTheirOwnDate() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Meas")
        val import = repo.previewMeasurements(id, zip(5 to "73.30000305175781", 200 to "74.0", 500 to "75.0"))
        assertEquals(3, import.newEntries.size)
        val cut = import.cutTo(ImportFrom.LAST_6_MONTHS, today, null)
        assertEquals("1 entry kept, 2 older skipped", measurementsFromSentence(import, cut))
        assertEquals(listOf("73.30000305175781"), cut.newEntries.map { it.value })
        assertSame(import, import.cutTo(ImportFrom.ALL, today, null))
        repo.commit(id, cut)
        assertEquals(1, repo.dao.measurementsNow(id).size)
    }

    @Test fun measurementsSinceMyLastAreJudgedPerKind() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("MeasSince")
        repo.commit(id, repo.previewMeasurements(id, zip(100 to "70.0")))
        val import = repo.previewMeasurements(id, zip(200 to "71.0", 100 to "70.0", 5 to "72.0", waist = listOf(300 to "80.0", 4 to "79.0")))
        assertEquals(mapOf("weight.csv" to "${day(100)} 07:00:00"), import.newestStored)
        val cut = import.cutTo(ImportFrom.SINCE_LAST, today, null)
        // Weight: only the one newer than the stored weigh-in; waist has nothing stored, so everything of it stays.
        assertEquals(setOf("weight.csv" to "72.0", "waist.csv" to "80.0", "waist.csv" to "79.0"), cut.newEntries.map { it.file to it.value }.toSet())
        assertEquals("3 entries kept, 1 older skipped", measurementsFromSentence(import, cut))
    }
}
