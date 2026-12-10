package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Program PRs, stage B (2026-12-10): Previous from the same slot, era summaries, chart scopes. Hand-written workouts. */
class ProgramPrsStageBTest {
    private val rule = EPLEY_RULE
    private val a = "Bench Press"; private val b = "Incline Press"; private val c = "Fly"
    private val push = SlotTemplate("Push A", listOf(a, b, c))
    private val upper = SlotTemplate("Upper", listOf("Row", a))
    private val templates = listOf(push, upper)

    private fun workout(day: String, name: String, vararg sets: Pair<String, Pair<Double, Int>>): Workout {
        val date = "$day 10:00:00"
        val blocks = sets.map { (e, wr) -> Block(e, listOf(SetItem(WorkoutRow("1", date, name, "60", e, "1", wr.first.toString(), wr.second.toString(), "", "0.0", "0.0", "", ""), SetType.NORMAL))) }
        return Workout("1", date, name, 60, blocks)
    }
    private fun w(day: String, name: String, kg: Double, vararg e: String) = workout(day, name, *e.map { it to (kg to 5) }.toTypedArray())

    private val live = EraEntry("", "Current split", listOf("Push A"))
    private val ws = listOf(
        w("2026-11-02", "Push A", 50.0, a, b),
        w("2026-11-09", "Push A", 55.0, a, b), // a PR in both slots
        w("2026-11-12", "Push A", 55.0, b, a), // swapped: a deviation
        w("2026-11-16", "Push A", 60.0, b), // only slot 1
    )

    private fun now() = programPrsNow(true, ws, emptyList(), live, templates, "2026-12-10", rule)

    @Test fun previousInSlotIsTheLastFollowingWorkoutThatDidTheSlot() {
        val prs = now()
        assertEquals("2026-11-09 10:00:00", previousInSlot(prs, "Push A", 0)) // the swapped one on the 12th does not count
        assertEquals("2026-11-16 10:00:00", previousInSlot(prs, "Push A", 1))
    }

    @Test fun aSlotWithNoHistoryHasNoPrevious() {
        assertNull(previousInSlot(now(), "Push A", 2))
        assertNull(previousInSlot(now(), "Upper", 0))
        assertNull(previousInSlot(ProgramPrs.NONE, "Push A", 0))
    }

    @Test fun previousOnlyLooksAtTheCurrentEra() {
        val old = EraEntry("2026-09-01", "Current split", listOf("Upper"))
        val before = ws + w("2026-09-10", "Upper", 40.0, "Row", a)
        val prs = programPrsNow(true, before.sortedBy { it.date }, listOf(old), live, templates, "2026-12-10", rule)
        assertNull(previousInSlot(prs, "Upper", 1))
    }

    @Test fun exerciseSlotsListsEveryPlaceInTheEraTemplates() {
        val era = ProgramEra("2026-11-02", null, "x", setOf("Push A", "Upper"), true)
        assertEquals(listOf("Push A" to 0, "Upper" to 1), exerciseSlots(templates, era, a))
        assertEquals(listOf("Push A" to 2), exerciseSlots(templates, era, c))
        assertTrue(exerciseSlots(templates, era, "Curl").isEmpty())
        assertEquals(listOf("Push A" to 0), exerciseSlots(templates, era.copy(templates = setOf("Push A")), a))
    }

    @Test fun scopesSelectOnlyWhichWorkoutsAreDrawn() {
        val prs = now()
        assertEquals(ws, scopedWorkouts(ws, "", prs))
        assertEquals(4, scopedWorkouts(ws, SCOPE_PROGRAM, prs).size) // the deviating one is still of the program
        assertEquals(listOf("2026-11-02", "2026-11-09"), scopedWorkouts(ws, slotKey("Push A", 0), prs).map { it.day })
        assertEquals(listOf("2026-11-02", "2026-11-09", "2026-11-16"), scopedWorkouts(ws, slotKey("Push A", 1), prs).map { it.day })
        assertTrue(scopedWorkouts(ws, slotKey("Upper", 1), prs).isEmpty())
    }

    @Test fun scopesAreEmptyWithoutAProgram() {
        assertTrue(scopedWorkouts(ws, SCOPE_PROGRAM, ProgramPrs.NONE).isEmpty())
    }

    @Test fun theEraCountsItsProgramPrsAndItsBestSets() {
        val prs = now()
        assertEquals(prs.era?.start, "2026-11-02")
        // Nov 9: bench and incline are both program PRs (weight, volume, 1RM kinds count as History counts them); Nov 16 incline again.
        assertTrue(prs.prCount > 0)
        val summary = eraSummaries(ws, programEras(emptyList(), live, ws, "2026-12-10"), templates, rule).single()
        assertEquals(4, summary.workouts)
        assertEquals(3, summary.following)
        assertEquals(1, summary.offProgram)
        assertEquals(prs.prCount, summary.prCount)
        val bench = summary.slots.first { it.slot == 0 }
        assertEquals("Bench Press", bench.exercise)
        assertEquals(55.0, bench.best.weight)
        assertEquals(60.0, summary.slots.first { it.slot == 1 }.best.weight)
        assertTrue(summary.slots.none { it.slot == 2 })
    }

    @Test fun pastErasKeepTheirOwnFigures() {
        val old = EraEntry("2026-09-01", "Current split", listOf("Upper"))
        val all = (listOf(w("2026-09-10", "Upper", 40.0, "Row", a), w("2026-09-17", "Upper", 42.5, "Row", a)) + ws).sortedBy { it.date }
        val eras = programEras(listOf(old, EraEntry("2026-11-01", "Current split", listOf("Push A"))), live, all, "2026-12-10")
        assertEquals(2, eras.size)
        val sums = eraSummaries(all, eras, templates, rule)
        assertEquals(listOf("Upper", "Push A"), sums.map { it.slots.first().template })
        assertEquals(2, sums[0].workouts)
        assertEquals(2, sums[0].following)
        assertEquals(0, sums[0].offProgram)
        assertEquals(42.5, sums[0].slots.first { it.exercise == a }.best.weight)
        assertTrue(sums[1].era.current)
    }

    @Test fun anEraThatNeverStartedHasNoSummary() {
        val eras = programEras(emptyList(), live, listOf(w("2026-10-01", "Legs", 50.0, a)), "2026-12-10")
        assertTrue(eraSummaries(listOf(w("2026-10-01", "Legs", 50.0, a)), eras, templates, rule).isEmpty())
    }
}
