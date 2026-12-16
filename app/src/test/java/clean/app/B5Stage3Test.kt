package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.ImportRecord
import clean.app.data.ImportStep
import clean.app.data.MeasurementEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.WorkoutImport
import clean.app.data.asText
import clean.app.data.fingerprint
import clean.app.data.importRemovable
import clean.app.data.open
import clean.core.ForeignWeight
import clean.core.WorkoutRow
import clean.core.plainImportError
import clean.core.readImportFile
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B5 stage 3 (audit IP-1, IP-6, IP-7, SP-6): Undo and "Last import: Remove" take out what an import added and nothing else; workouts changed since are kept
 * and counted; a big file previews and imports in a sane time. Every file is written by hand.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B5Stage3Test {
    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
    @org.junit.Before fun platform() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""
    /** One Strong file: each workout is a start, a name and exercises with their sets (weight, reps). */
    private class W(val date: String, val name: String, vararg val lifts: Pair<String, List<Pair<String, Int>>>)
    private fun strong(vararg ws: W): ByteArray {
        val lines = ArrayList<String>()
        for ((n, w) in ws.withIndex()) for ((exercise, sets) in w.lifts) for ((i, s) in sets.withIndex())
            lines += "\"${n + 1}\";\"${w.date}\";\"${w.name}\";\"3600\";\"$exercise\";\"${i + 1}\";\"${s.first}\";\"${s.second}\";\"\";\"\";\"\";\"\";\"\""
        return (listOf(header) + lines).joinToString("\n", postfix = "\n").toByteArray()
    }
    private val bench = "Bench Press (Barbell)"
    private val squat = "Squat (Barbell)"
    private val row = "Barbell Row"

    /** Three workouts as a Hevy-free Strong file: 14 sets, with two weigh-ins attached by the caller. */
    private fun threeWorkouts() = strong(
        W("2026-03-02 18:04:11", "Push", bench to listOf("60.0" to 8, "60.0" to 8, "62.5" to 6), "Cable Fly" to listOf("15.0" to 12, "15.0" to 12)),
        W("2026-03-05 07:30:00", "Legs", squat to listOf("100.0" to 5, "100.0" to 5, "105.0" to 3, "105.0" to 3)),
        W("2026-03-09 18:00:00", "Pull", row to listOf("55.0" to 10, "55.0" to 10, "57.5" to 8), "Lat Pulldown (Cable)" to listOf("45.0" to 12, "45.0" to 10)),
    )

    private fun stored(n: Int, date: String, exercise: String = bench) = WorkoutRow("$n", date, "Pull", "3000", exercise, "1", "50.0", "10", "", "", "", "", "")

    private suspend fun withWeighIns(r: Repo, id: Long, bytes: ByteArray): WorkoutImport =
        r.previewWorkouts(id, bytes).copy(weights = listOf(ForeignWeight("2026-03-02 07:10:00", 81.2), ForeignWeight("2026-03-09 07:05:00", 80.9)))

    private suspend fun dates(r: Repo, id: Long) = r.rows(id).map { it.date }.distinct()

    @Test fun removeTakesOutTheImportAndNothingElse() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        r.dao.insertRows(listOf(stored(1, "2026-02-20 18:00:00")).map { RowEntity.of(id, it) })
        r.dao.insertMeasurements(listOf(MeasurementEntity(profileId = id, file = "weight.csv", date = "2026-02-20 07:00:00", value = "82.0")))
        r.commit(id, withWeighIns(r, id, threeWorkouts()))
        // A workout logged by hand after the import, on its own day.
        r.dao.insertRows(listOf(stored(5, "2026-03-12 19:00:00", row)).map { RowEntity.of(id, it) })
        assertEquals(5, dates(r, id).size)

        val plan = r.previewRemoval(id)!!
        assertEquals(3, plan.workouts); assertEquals(14, plan.sets); assertEquals(2, plan.weighIns); assertEquals(0, plan.kept)
        assertEquals(5, dates(r, id).size) // asking changed nothing

        val done = r.removeImport(id)!!
        assertEquals("Removed 3 workouts and 2 weigh-ins", done.said())
        assertEquals(listOf("2026-02-20 18:00:00", "2026-03-12 19:00:00"), dates(r, id))
        assertEquals(listOf("1", "2"), r.rows(id).map { it.workoutNumber }.distinct())
        assertEquals(listOf("2026-02-20 07:00:00"), r.dao.measurementsNow(id).map { it.date })
        assertNull(r.removeImport(id)) // there is nothing left to take back
    }

    @Test fun anImportedWorkoutChangedSinceIsKeptAndCounted() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        r.commit(id, r.previewWorkouts(id, threeWorkouts()))
        // The squat day was corrected on the phone: one rep count changed in place.
        val legs = r.dao.rowsOn(id, "2026-03-05 07:30:00")
        r.dao.updateRows(listOf(legs[0].copy(reps = "6")))
        val done = r.removeImport(id)!!
        assertEquals(2, done.workouts); assertEquals(1, done.kept)
        assertEquals("Removed 2 workouts; kept 1 you changed since", done.said())
        assertEquals(listOf("2026-03-05 07:30:00"), dates(r, id))
        assertEquals("6", r.rows(id).first().reps)
    }

    @Test fun aWorkoutCorrectedByTheCorrectPageOrDeletedIsNotRemovedEither() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        r.commit(id, r.previewWorkouts(id, threeWorkouts()))
        // The Correct page rewrites a workout's rows (new ids) and may move it; a deleted workout is gone.
        r.dao.deleteWorkout(id, "2026-03-02 18:04:11")
        r.dao.deleteWorkout(id, "2026-03-09 18:00:00")
        r.dao.insertRows(listOf(stored(9, "2026-03-09 18:30:00", squat)).map { RowEntity.of(id, it) })
        val done = r.removeImport(id)!!
        assertEquals(1, done.workouts)
        assertEquals(listOf("2026-03-09 18:30:00"), dates(r, id))
    }

    @Test fun aWeighInEditedSinceStays() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        r.commit(id, withWeighIns(r, id, threeWorkouts()))
        val first = r.dao.measurementsNow(id).first { it.date.startsWith("2026-03-02") }
        r.dao.updateMeasurement(first.copy(value = "79.0"))
        val done = r.removeImport(id)!!
        assertEquals(1, done.weighIns)
        assertEquals(listOf("79.0"), r.dao.measurementsNow(id).map { it.value })
    }

    @Test fun anotherProfilesImportIsLeftAlone() = runBlocking {
        val r = repo()
        val a = r.createProfile("Rohan")
        val b = r.createProfile("Guest")
        r.commit(a, r.previewWorkouts(a, threeWorkouts()))
        r.commit(b, r.previewWorkouts(b, threeWorkouts()))
        r.removeImport(a)
        assertEquals(0, r.rows(a).size)
        assertEquals(3, dates(r, b).size)
        assertNotNull(r.previewRemoval(b))
    }

    @Test fun theNextImportReplacesTheRecordSoRemoveTakesOnlyTheLastOne() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        r.commit(id, r.previewWorkouts(id, threeWorkouts()))
        r.commit(id, r.previewWorkouts(id, strong(W("2026-04-01 18:00:00", "Push", bench to listOf("65.0" to 5)))))
        assertEquals(1, r.removeImport(id)!!.workouts)
        assertEquals(3, dates(r, id).size)
    }

    @Test fun theRecordSurvivesTheRoundTripAndDeletingTheProfileForgetsIt() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        val record = r.commit(id, withWeighIns(r, id, threeWorkouts()), now = LocalDateTime(2026, 12, 1, 9, 5, 7))
        assertEquals("2026-12-01 09:05:07", record.whenText)
        val back = ImportRecord.decode(record.encode())!!
        assertEquals(record.workouts.map { Triple(it.date, it.fingerprint, it.sets) }, back.workouts.map { Triple(it.date, it.fingerprint, it.sets) })
        assertEquals(2, back.weighIns.size)
        assertNotNull(r.dao.get(clean.app.data.importLastKey(id)))
        r.deleteProfile(id)
        assertNull(r.dao.get(clean.app.data.importLastKey(id)))
    }

    @Test fun removeIsOfferedForSevenDays() {
        val at = "2026-12-01 09:00:00"
        assertTrue(importRemovable(at, LocalDateTime(2026, 12, 8, 8, 59, 59)))
        assertFalse(importRemovable(at, LocalDateTime(2026, 12, 8, 9, 0, 0)))
        assertFalse(importRemovable(at, LocalDateTime(2026, 12, 20, 9, 0, 0)))
        assertFalse(importRemovable("not a date", LocalDateTime(2026, 12, 2, 9, 0, 0)))
    }

    @Test fun theFingerprintIgnoresTheWorkoutNumberButNotTheContent() {
        val a = stored(1, "2026-03-02 18:00:00")
        assertEquals(fingerprint(listOf(a)), fingerprint(listOf(a.copy(workoutNumber = "77"))))
        assertTrue(fingerprint(listOf(a)) != fingerprint(listOf(a.copy(reps = "11"))))
        assertTrue(fingerprint(listOf(a)) != fingerprint(listOf(a.copy(notes = "felt heavy"))))
    }

    @Test fun commitReportsEachStepInOrder() = runBlocking {
        val r = repo()
        val id = r.createProfile("Rohan")
        // 70 workouts of 20 sets: 1,400 rows, so three chunks of 500.
        val ws = (0 until 70).map { d -> W("2026-01-%02d %02d:00:00".format(1 + d % 28, 6 + d / 28), "Day $d", bench to (0 until 20).map { "60.0" to 8 }) }
        val seen = ArrayList<Pair<ImportStep, Float>>()
        r.commit(id, r.previewWorkouts(id, strong(*ws.toTypedArray())), progress = { s, f -> seen += s to f })
        val saving = seen.filter { it.first == ImportStep.SAVING }.map { it.second }
        assertEquals(3, saving.size)
        assertEquals(saving.sorted(), saving)
        assertEquals(1f, saving.last(), 0f)
        assertEquals(listOf(ImportStep.NUMBERING, ImportStep.NUMBERING), seen.filter { it.first == ImportStep.NUMBERING }.map { it.first })
        assertTrue(seen.indexOfLast { it.first == ImportStep.SAVING } < seen.indexOfFirst { it.first == ImportStep.NUMBERING })
    }

    @Test fun outOfMemoryIsSaidAsTooBig() {
        val e = plainImportError(OutOfMemoryError("Failed to allocate a 412 MB array"))
        assertEquals("This file is too big for this phone to read in one go.", e.cause)
        assertTrue(e.steps.any { "year" in it })
        assertTrue("OutOfMemoryError" in e.details)
    }

    /** IP-7 / SP-6: 50,000 sets over 2,000 workouts in a Strong file; read, previewed and written. The bound is generous (a CI laptop under Robolectric). */
    @Test fun aFiftyThousandRowStrongFilePreviewsAndImportsInASaneTime() = runBlocking {
        val r = repo()
        val id = r.createProfile("Big")
        // Some history is already there, so the day, name and weigh-in checks have something to look at.
        r.dao.insertRows((0 until 200).map { d -> RowEntity.of(id, stored(d + 1, "2024-%02d-%02d 18:00:00".format(1 + d / 28 % 12, 1 + d % 28), squat)) })
        val names = listOf(bench, squat, row, "Overhead Press (Barbell)", "Lat Pulldown (Cable)", "Leg Press")
        val out = StringBuilder(header).append('\n')
        var rows = 0
        var day = 0
        while (rows < 50_000) {
            val date = "2025-%02d-%02d %02d:%02d:00".format(1 + day / 28 % 12, 1 + day % 28, 6 + day % 14, day % 60)
            for (k in 0 until 5) for (s in 1..5) {
                out.append("\"${day + 1}\";\"$date\";\"Day ${day % 4}\";\"3600\";\"${names[(day + k) % names.size]}\";\"$s\";\"${50 + k * 5 + s}.5\";\"${12 - s}\";\"\";\"\";\"\";\"\";\"\"\n")
                rows++
            }
            day++
        }
        val bytes = out.toString().toByteArray()
        val t0 = System.nanoTime()
        val file = readImportFile(bytes)
        val t1 = System.nanoTime()
        val preview = r.previewImport(id, file, lbs = false)
        val t2 = System.nanoTime()
        val record = r.commit(id, preview)
        val t3 = System.nanoTime()
        println("50k-row Strong file (${bytes.size / 1000} KB): read ${(t1 - t0) / 1_000_000} ms, preview ${(t2 - t1) / 1_000_000} ms, commit ${(t3 - t2) / 1_000_000} ms, ${preview.workouts} workouts")
        assertEquals(50_000, preview.rows.size)
        assertEquals(preview.workouts, record.workouts.size)
        assertEquals(50_000 + 200, r.dao.rowCount(id))
        assertTrue("too slow: ${(t3 - t0) / 1_000_000} ms", (t3 - t0) / 1_000_000 < 180_000)
        // And it comes straight back out.
        val back = r.removeImport(id)!!
        assertEquals(preview.workouts, back.workouts)
        assertEquals(200, r.dao.rowCount(id))
    }
}
