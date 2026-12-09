package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Round 48 (2026-12-04): a saved workout is built alone and the others are kept. All data invented. */
class Round48Test {
    private fun row(n: Int, exercise: String, set: String, kg: String, reps: String, note: String = "") =
        WorkoutRow(n.toString(), "2026-11-${(n + 9).toString().padStart(2, '0')} 18:00:00", "Day $n", "3600", exercise, set, kg, reps, "", "", "", note, "")

    private fun history(): List<WorkoutRow> = (1..6).flatMap { n ->
        listOf(row(n, "Bench Press (Barbell)", "W", "20", "10"), row(n, "Bench Press (Barbell)", "1", "${60 + n}", "8"), row(n, "Squat (Barbell)", "1", "${80 + n}", "5"))
    }

    @Test fun anEditBuildsOnlyThatWorkout() {
        val builder = WorkoutBuilder()
        val rows = history()
        val before = builder.build(rows)
        assertEquals(buildWorkouts(rows), before)
        // Workout 3's squat goes up by 2.5 kg.
        val edited = rows.map { if (it.workoutNumber == "3" && it.exerciseName == "Squat (Barbell)") it.copy(weightKg = "85.5") else it }
        val after = builder.build(edited)
        assertEquals(buildWorkouts(edited), after)
        for (i in before.indices) if (i == 2) assertNotSame(before[i], after[i]) else assertSame(before[i], after[i])
    }

    @Test fun aFinishAndADeleteKeepTheRest() {
        val builder = WorkoutBuilder()
        val rows = history()
        val before = builder.build(rows)
        // A workout finished: its rows come last.
        val finished = rows + listOf(row(7, "Bench Press (Barbell)", "1", "70", "6"), row(7, "Bench Press (Barbell)", "", "", "", note = "Felt strong"))
        val more = builder.build(finished)
        assertEquals(buildWorkouts(finished), more)
        assertEquals(7, more.size)
        for (i in before.indices) assertSame(before[i], more[i])
        // Workout 1 deleted.
        val deleted = finished.filter { it.workoutNumber != "1" }
        val fewer = builder.build(deleted)
        assertEquals(buildWorkouts(deleted), fewer)
        for (i in fewer.indices) assertSame(more[i + 1], fewer[i])
    }

    @Test fun aRunningWorkoutIsTheSameEntriesAsTheOneSavedWhateverItsNumberAndDuration() {
        val running = buildWorkouts(history().filter { it.workoutNumber == "2" }.map { it.copy(workoutNumber = "0", durationSeconds = "0") }).single()
        val saved = buildWorkouts(history().filter { it.workoutNumber == "2" }).single()
        assertTrue(sameEntries(running, saved))
        assertTrue(running != saved)
        val heavier = buildWorkouts(history().filter { it.workoutNumber == "2" }.map { if (it.setOrder == "1" && it.exerciseName.startsWith("Squat")) it.copy(weightKg = "90") else it }).single()
        assertTrue(!sameEntries(heavier, saved))
    }

    @Test fun aRowListThatIsTheSameGivesTheSameWorkoutsEvenAsNewObjects() {
        val builder = WorkoutBuilder()
        val first = builder.build(history())
        // The database hands back new row objects with the same text each time.
        val second = builder.build(history().map { it.copy() })
        assertTrue(first.indices.all { first[it] === second[it] })
    }
}
