package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Round 49 (2026-12-04): records judged again only for what changed. All data invented. */
class Round49Test {
    private val lifts = listOf("Bench Press (Barbell)", "Squat (Barbell)", "Deadlift (Barbell)", "Pull Up")

    private fun row(n: Int, exercise: String, set: Int, kg: Double, reps: Int) =
        WorkoutRow(n.toString(), "2026-${(1 + n / 28).toString().padStart(2, '0')}-${(1 + n % 28).toString().padStart(2, '0')} 18:00:00", "Day", "3600", exercise, set.toString(), decimalText(kg), reps.toString(), "", "", "", "", "")

    /** Thirty workouts of two or three lifts each, rising and falling so that records come and go. */
    private fun history(): List<WorkoutRow> = (1..30).flatMap { n ->
        lifts.filterIndexed { i, _ -> (n + i) % 4 != 0 }.flatMap { e -> (1..2).map { s -> row(n, e, s, 40.0 + (n * 7 % 11) * 2.5 + lifts.indexOf(e) * 20, 5 + (n + s) % 4) } }
    }

    private fun check(builder: WorkoutBuilder, beforeRows: List<WorkoutRow>, afterRows: List<WorkoutRow>) {
        val before = builder.build(beforeRows)
        val prsBefore = prsOf(before, OneRm.DEFAULT)
        val after = builder.build(afterRows)
        assertEquals(prsOf(after, OneRm.DEFAULT), prsAfterChange(prsBefore, before, after, OneRm.DEFAULT))
    }

    @Test fun anEditInTheMiddleGivesWhatAFullPassGives() {
        val rows = history()
        check(WorkoutBuilder(), rows, rows.map { if (it.workoutNumber == "9" && it.exerciseName == lifts[0]) it.copy(weightKg = "200") else it })
        check(WorkoutBuilder(), rows, rows.map { if (it.workoutNumber == "4") it.copy(reps = "1") else it })
    }

    @Test fun aDeleteAndAnAddGiveWhatAFullPassGives() {
        val rows = history()
        check(WorkoutBuilder(), rows, rows.filter { it.workoutNumber != "12" })
        check(WorkoutBuilder(), rows, rows + listOf(row(31, lifts[3], 1, 300.0, 8)))
        // An exercise renamed in one workout: both names are judged again.
        check(WorkoutBuilder(), rows, rows.map { if (it.workoutNumber == "15" && it.exerciseName == lifts[1]) it.copy(exerciseName = "Front Squat (Barbell)") else it })
    }

    @Test fun nothingChangedIsTheSameResult() {
        val builder = WorkoutBuilder()
        val workouts = builder.build(history())
        val prs = prsOf(workouts, OneRm.DEFAULT)
        assertSame(prs, prsAfterChange(prs, workouts, builder.build(history()), OneRm.DEFAULT))
    }
}
