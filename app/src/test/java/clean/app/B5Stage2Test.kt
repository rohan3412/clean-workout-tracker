package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.app.data.WorkoutImport
import clean.core.ForeignWeight
import clean.core.ImportFrom
import kotlinx.datetime.LocalDate
import clean.core.WorkoutRow
import clean.core.readImportFile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B5 stage 2 (audit 2026-12-16), the "Check before importing" page: what it shows is what is written. IP-11: the same day at another start second is
 * already here; the page's choices (dates, exercises, warm-ups, weigh-ins, names, date order) cut exactly what `commit` stores.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B5Stage2Test {
    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    private val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""
    private fun strongFile(vararg sets: Triple<String, String, String>): ByteArray {
        val rows = sets.mapIndexed { n, (date, exercise, order) -> "\"${n + 1}\";\"$date\";\"Push\";\"3600\";\"$exercise\";\"$order\";\"60.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" }
        return (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()
    }
    private fun stored(n: Int, date: String) = WorkoutRow("$n", date, "Pull", "3000", "Barbell Row", "1", "50.0", "10", "", "", "", "", "")

    @Test fun sameDayAtAnotherStartSecondIsAlreadyHereAndSkipped() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Same day")
        repo.dao.insertRows(listOf(stored(1, "2026-03-02 18:04:11"), stored(2, "2026-03-05 07:30:00")).map { RowEntity.of(id, it) })
        val file = strongFile(
            Triple("2026-03-02 18:06:40", "Bench Press (Barbell)", "1"), // two minutes after the stored one: the same session
            Triple("2026-03-05 07:30:00", "Barbell Row", "1"),           // the very same start: as before
            Triple("2026-03-09 18:00:00", "Bench Press (Barbell)", "1"), // a new day
        )
        val import = repo.previewWorkouts(id, file)
        assertEquals(1, import.workouts)
        assertEquals(2, import.alreadyThere)
        assertEquals(listOf("2026-03-09 18:00:00"), import.rows.map { it.date })
    }

    @Test fun twoNewWorkoutsOnOneEmptyDayAreBothNew() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Two a day")
        val import = repo.previewWorkouts(id, strongFile(Triple("2026-03-02 07:00:00", "Squat (Barbell)", "1"), Triple("2026-03-02 19:00:00", "Bench Press (Barbell)", "1")))
        assertEquals(2, import.workouts)
        assertEquals(0, import.alreadyThere)
    }
}

/** The choices of the page against realistic hand-written files: what the page counts is what `commit` stores. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B5Stage2SelectionTest {
    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
    private val today = LocalDate(2026, 12, 16)

    /** A Hevy export: nine sessions over eight months, warm-ups, a treadmill-only day, a warm-up-only day and a row with nothing in it. */
    private val hevy = """
title,start_time,end_time,description,exercise_title,superset_id,exercise_notes,set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Bench Press (Barbell),,,0,warmup,40,10,,,
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Bench Press (Barbell),,,1,normal,60,8,,,
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Bench Press (Barbell),,,2,normal,60,7,,,
Push,"5 Jan 2026, 18:30","5 Jan 2026, 19:35",,Cable Fly,,,0,normal,15,12,,,
Cardio,"9 Jan 2026, 07:10","9 Jan 2026, 07:40",,Treadmill,,,0,normal,,,3.2,1500,
Pull,"2 Feb 2026, 18:00","2 Feb 2026, 19:05",,Barbell Row,,,0,warmup,30,10,,,
Pull,"2 Feb 2026, 18:00","2 Feb 2026, 19:05",,Barbell Row,,,1,normal,55,8,,,
Pull,"2 Feb 2026, 18:00","2 Feb 2026, 19:05",,Lat Pulldown (Cable),,,0,normal,50,10,,,
Legs,"16 Feb 2026, 18:15","16 Feb 2026, 19:20",,Squat (Barbell),,,0,warmup,40,8,,,
Push,"2 Mar 2026, 18:30","2 Mar 2026, 19:30",,Bench Press (Barbell),,,0,normal,62.5,8,,,
Push,"2 Mar 2026, 18:30","2 Mar 2026, 19:30",,Cable Fly,,,0,normal,17.5,12,,,
Push,"2 Mar 2026, 18:30","2 Mar 2026, 19:30",,Seated Calf Raise,,,0,normal,40,15,,,
Legs,"30 Mar 2026, 18:15","30 Mar 2026, 19:20",,Squat (Barbell),,,0,normal,80,5,,,
Legs,"30 Mar 2026, 18:15","30 Mar 2026, 19:20",,Seated Calf Raise,,,0,normal,45,15,,,
Push,"4 May 2026, 18:30","4 May 2026, 19:30",,Bench Press (Barbell),,,0,normal,65,6,,,
Pull,"1 Jul 2026, 18:00","1 Jul 2026, 19:05",,Barbell Row,,,0,normal,60,8,,,
Pull,"1 Jul 2026, 18:00","1 Jul 2026, 19:05",,Barbell Row,,,1,normal,60,8,,,
Legs,"24 Aug 2026, 18:15","24 Aug 2026, 19:20",,Squat (Barbell),,,0,normal,85,5,,,
Legs,"24 Aug 2026, 18:15","24 Aug 2026, 19:20",,Seated Calf Raise,,,0,normal,,,,,
""".trimStart()

    private suspend fun preview(repo: Repo, id: Long, text: String = hevy, order: clean.core.DateOrder? = null) = repo.previewImport(id, readImportFile(text.encodeToByteArray()), lbs = false, dateOrder = order)
    private fun weighIn(date: String, kg: Double) = ForeignWeight(date, kg)
    /** Writes [chosen] and gives the stored rows, as `commit` does. */
    private suspend fun stored(repo: Repo, id: Long, chosen: WorkoutImport): List<WorkoutRow> { repo.commit(id, chosen); return repo.rows(id) }
    private fun sets(rows: List<WorkoutRow>) = rows.count { it.setOrder != "Note" && it.setOrder != "Rest Timer" }

    @Test fun theFileAsReadIsTheBaseline() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Baseline")
        val base = preview(repo, id)
        // Nine sessions; the empty Seated Calf Raise row on 24 Aug is left out, the day still has its squat.
        assertEquals(9, base.workouts)
        assertEquals(mapOf("no reps, time or distance" to 1), base.skipped)
        assertEquals("Seated Calf Raise, 24 Aug 2026, 18:15", base.skippedExamples["no reps, time or distance"])
        assertEquals(base, base.select(ImportPlan(), today))
    }

    @Test fun aPickedFromAndToKeepsWholeDaysBetweenThemAndTheirWeighIns() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Window")
        val base = preview(repo, id).copy(weights = listOf(weighIn("2026-01-20 07:00:00", 81.4), weighIn("2026-02-16 07:00:00", 80.9), weighIn("2026-03-30 06:50:00", 80.2), weighIn("2026-07-02 07:10:00", 79.5)))
        // From 2 Feb to 30 Mar: both end days count whole, whatever their start time.
        val chosen = base.select(ImportPlan(ImportFrom.PICK, LocalDate(2026, 2, 2), LocalDate(2026, 3, 30)), today)
        assertEquals(4, chosen.workouts)
        assertEquals("2026-02-02 18:00:00", chosen.from)
        assertEquals("2026-03-30 18:15:00", chosen.to)
        assertEquals(listOf("2026-02-16 07:00:00", "2026-03-30 06:50:00"), chosen.weights.map { it.date })
        val rows = stored(repo, id, chosen)
        assertEquals(chosen.rows, rows.map { r -> chosen.rows.first { it.date == r.date && it.exerciseName == r.exerciseName && it.setOrder == r.setOrder && it.reps == r.reps } })
        assertEquals(sets(chosen.rows), sets(rows))
        assertEquals(setOf("2026-02-02", "2026-02-16", "2026-03-02", "2026-03-30"), rows.map { it.date.take(10) }.toSet())
    }

    @Test fun lastYearAndSinceMyLastUseTheCutoffsOfTheOldDialog() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Cutoffs")
        repo.dao.insertRows(listOf(WorkoutRow("1", "2026-03-30 18:15:00", "Legs", "3600", "Squat (Barbell)", "1", "80.0", "5", "", "", "", "", "")).map { RowEntity.of(id, it) })
        val base = preview(repo, id)
        // 30 Mar is stored: that day is already here, the file's other 8 are new.
        assertEquals(8, base.workouts)
        assertEquals(1, base.alreadyThere)
        val since = base.select(ImportPlan(ImportFrom.SINCE_LAST), today)
        assertEquals(listOf("2026-05-04", "2026-07-01", "2026-08-24"), since.rows.map { it.date.take(10) }.distinct())
        val year = base.select(ImportPlan(ImportFrom.LAST_YEAR), LocalDate(2026, 12, 16))
        assertEquals(8, year.workouts)
        val late = base.select(ImportPlan(ImportFrom.LAST_YEAR), LocalDate(2027, 5, 1))
        assertEquals(listOf("2026-05-04", "2026-07-01", "2026-08-24"), late.rows.map { it.date.take(10) }.distinct())
    }

    @Test fun onlyTheExercisesLeftOnAreImportedAndADayWithNothingLeftIsLeftOut() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Exercises")
        val base = preview(repo, id)
        val chosen = base.select(ImportPlan(off = setOf("Treadmill", "Cable Fly")), today)
        assertEquals(8, chosen.workouts) // 9 Jan was a treadmill day only
        val rows = stored(repo, id, chosen)
        assertEquals(false, rows.any { it.exerciseName == "Treadmill" || it.exerciseName == "Cable Fly" })
        assertEquals(base.rows.count { it.exerciseName != "Treadmill" && it.exerciseName != "Cable Fly" }, rows.size)
        assertEquals(false, rows.any { it.date.startsWith("2026-01-09") })
        assertEquals(setOf("Bench Press (Barbell)", "Barbell Row", "Lat Pulldown (Cable)", "Squat (Barbell)", "Seated Calf Raise"), rows.map { it.exerciseName }.toSet())
    }

    @Test fun warmUpsOffLeavesNoWarmUpAndAWarmUpOnlyDayGoes() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Warm-ups")
        val base = preview(repo, id)
        assertEquals(3, base.rows.count { it.setOrder == "W" })
        val chosen = base.select(ImportPlan(warmups = false), today)
        assertEquals(8, chosen.workouts) // 16 Feb held only a warm-up squat
        val rows = stored(repo, id, chosen)
        assertEquals(0, rows.count { it.setOrder == "W" })
        assertEquals(sets(base.rows) - 3, sets(rows))
    }

    @Test fun weighInsOffImportsNoWeighIn() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Weigh-ins")
        val base = preview(repo, id).copy(weights = listOf(weighIn("2026-02-16 07:00:00", 80.9), weighIn("2026-03-30 06:50:00", 80.2)))
        repo.commit(id, base.select(ImportPlan(weighIns = false), today))
        assertEquals(0, repo.dao.measurementsNow(id).count { it.file == "weight.csv" })
        repo.commit(id, base.select(ImportPlan(), today))
        assertEquals(2, repo.dao.measurementsNow(id).count { it.file == "weight.csv" })
    }

    @Test fun aChosenNameIsWrittenOverTheFilesAndOnlyThatOne() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Names")
        repo.dao.insertRows(listOf(WorkoutRow("1", "2025-12-01 18:00:00", "Push", "3600", "Chest Fly (Cable)", "1", "15.0", "12", "", "", "", "", "")).map { RowEntity.of(id, it) })
        val base = preview(repo, id)
        assertEquals(true, "Cable Fly" in base.newNames)
        val pairs = repo.similarNamesIn(id, base)
        assertEquals("Chest Fly (Cable)", pairs.firstOrNull { it.incoming == "Cable Fly" }?.suggested)
        val chosen = base.select(ImportPlan(renames = mapOf("Cable Fly" to "Chest Fly (Cable)")), today)
        assertEquals(false, "Cable Fly" in chosen.newNames)
        assertEquals(base.newExercises - 1, chosen.newExercises)
        val rows = stored(repo, id, chosen)
        assertEquals(0, rows.count { it.exerciseName == "Cable Fly" })
        assertEquals(2, rows.count { it.exerciseName == "Chest Fly (Cable)" && it.date >= "2026" })
        assertEquals(true, rows.any { it.exerciseName == "Bench Press (Barbell)" })
    }

    @Test fun anAmbiguousFileIsReReadTheOtherWayAndTheChoicesFollow() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Ambiguous")
        val csv = """
Date,Exercise,Weight,Reps
03/04/2026,Deadlift,100,5
03/04/2026,Row,60,8
05/06/2026,Deadlift,105,5
07/08/2026,Row,62.5,8
10/11/2026,Deadlift,110,3
""".trimStart()
        val day = preview(repo, id, csv)
        assertEquals("03/04/2026", day.dateAmbiguity?.sample)
        assertEquals(listOf("2026-04-03", "2026-06-05", "2026-08-07", "2026-11-10"), day.rows.map { it.date.take(10) }.distinct())
        val month = preview(repo, id, csv, clean.core.DateOrder.MONTH_FIRST)
        assertEquals(listOf("2026-03-04", "2026-05-06", "2026-07-08", "2026-10-11"), month.rows.map { it.date.take(10) }.distinct())
        // The window is judged on the re-read dates: from 1 Jun picks 5 Jun and 7 Aug of the day-first reading, but 6 May is out of the month-first one.
        assertEquals(3, day.select(ImportPlan(ImportFrom.PICK, LocalDate(2026, 6, 1)), today).workouts)
        assertEquals(2, month.select(ImportPlan(ImportFrom.PICK, LocalDate(2026, 6, 1)), today).workouts)
        val rows = stored(repo, id, month.select(ImportPlan(off = setOf("Row")), today))
        assertEquals(listOf("2026-03-04", "2026-05-06", "2026-10-11"), rows.map { it.date.take(10) }.distinct())
    }

    @Test fun everyChoiceAtOnceStoresExactlyWhatThePageCounted() = runBlocking {
        val repo = repo(); val id = repo.createProfile("All of it")
        val base = preview(repo, id).copy(weights = listOf(weighIn("2026-03-02 07:00:00", 80.9), weighIn("2026-08-24 07:00:00", 79.0)))
        val plan = ImportPlan(ImportFrom.PICK, LocalDate(2026, 2, 1), LocalDate(2026, 6, 30), off = setOf("Lat Pulldown (Cable)"), renames = mapOf("Seated Calf Raise" to "Calf Raise"), warmups = false, weighIns = true)
        val chosen = base.select(plan, today)
        val rows = stored(repo, id, chosen)
        assertEquals(chosen.workouts, rows.map { it.date }.distinct().size)
        assertEquals(sets(chosen.rows), sets(rows))
        assertEquals(chosen.rows.size, rows.size)
        assertEquals(listOf("2026-03-02 07:00:00"), repo.dao.measurementsNow(id).filter { it.file == "weight.csv" }.map { it.date })
        assertEquals(setOf("2026-02-02", "2026-03-02", "2026-03-30", "2026-05-04"), rows.map { it.date.take(10) }.toSet())
        assertEquals(true, rows.none { it.setOrder == "W" || it.exerciseName == "Seated Calf Raise" })
    }

    @Test fun theChartCountsWorkoutsPerMonthWithTheEmptyMonthsAndTheKeptOnes() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Chart")
        val base = preview(repo, id)
        val chosen = base.select(ImportPlan(ImportFrom.PICK, LocalDate(2026, 3, 1)), today)
        val bars = monthBars(base, chosen)
        assertEquals((1..8).map { "2026-0$it" }, bars.map { it.month })
        assertEquals(listOf(2, 2, 2, 0, 1, 0, 1, 1), bars.map { it.all })
        assertEquals(listOf(0, 0, 2, 0, 1, 0, 1, 1), bars.map { it.kept })
    }

    @Test fun reasonsComeWithTheirFirstExampleAsTheFileWroteIt() = runBlocking {
        val repo = repo(); val id = repo.createProfile("Examples")
        val csv = "Date,Exercise,Reps,Weight (kg)\n2026-03-02 18:00:00,Squat,5,80\n31/31/2026,Squat,5,80\nlast week,Squat,5,80\n2026-03-04 18:00:00,,5,80\n"
        val import = preview(repo, id, csv)
        assertEquals(2, import.skipped["the date could not be read"])
        assertEquals("31/31/2026", import.skippedExamples["the date could not be read"])
        assertEquals("2026-03-04 18:00:00", import.skippedExamples["no exercise name"])
        val strong = repo.previewWorkouts(id, B5Stage2Strong.file("2025-04-30 18:00:00", "31/03/2025 18:00", "x"))
        assertEquals("31/03/2025 18:00", strong.skippedExamples["the date could not be read"])
    }
}

private object B5Stage2Strong {
    fun file(vararg dates: String): ByteArray {
        val head = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""
        return (listOf(head) + dates.mapIndexed { n, d -> "\"${n + 1}\";\"$d\";\"Push\";\"3600\";\"Bench Press (Barbell)\";\"1\";\"60.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" }).joinToString("\n", postfix = "\n").toByteArray()
    }
}
