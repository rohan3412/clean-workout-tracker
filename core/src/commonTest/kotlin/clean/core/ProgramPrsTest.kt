package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Program PRs (2026-12-10, stage A): following a template, slots, eras and the PRs against a slot. Hand-written workouts. */
class ProgramPrsTest {
    private val rule = EPLEY_RULE
    private val a = "Bench Press"; private val b = "Incline Press"; private val c = "Fly"; private val d = "Dip"; private val x = "Curl"
    private val push = SlotTemplate("Push A", listOf(a, b, c))
    private val pull = SlotTemplate("Pull A", listOf("Row", "Pulldown"))

    /** One working set of 1 per exercise, as `exercise to (kg, reps)`. */
    private fun workout(day: String, name: String, vararg sets: Pair<String, Pair<Double, Int>>): Workout {
        val date = "$day 10:00:00"
        val blocks = sets.map { (e, wr) -> Block(e, listOf(SetItem(WorkoutRow("1", date, name, "60", e, "1", wr.first.toString(), wr.second.toString(), "", "0.0", "0.0", "", ""), SetType.NORMAL))) }
        return Workout("1", date, name, 60, blocks)
    }
    private fun done(day: String, name: String, vararg e: String) = workout(day, name, *e.map { it to (50.0 to 5) }.toTypedArray())

    // --- following ---

    @Test fun inOrderFollows() = assertTrue(matchSlots(listOf(a, b, c), push.exercises).follows)

    @Test fun omissionsAreAllowedAndKeepTheirSlots() {
        val m = matchSlots(listOf(a, c), push.exercises)
        assertTrue(m.follows)
        assertEquals(listOf(0, 2), m.slots)
        assertTrue(matchSlots(listOf(b), push.exercises).follows)
    }

    @Test fun aSwapIsADeviation() = assertFalse(matchSlots(listOf(b, a, c), push.exercises).follows)

    @Test fun aReplacementIsADeviation() {
        assertFalse(matchSlots(listOf(a, d, c), push.exercises).follows) // d instead of b, before c
        assertFalse(matchSlots(listOf(x, a, b, c), push.exercises).follows) // a stranger first
    }

    @Test fun extrasAfterTheLastTemplateExerciseAreFine() {
        val m = matchSlots(listOf(a, b, c, d, x), push.exercises)
        assertTrue(m.follows)
        assertEquals(listOf(0, 1, 2, null, null), m.slots)
    }

    @Test fun aRepeatedExerciseInARowIsOnePlace() {
        val m = matchSlots(listOf(a, a, b), push.exercises)
        assertTrue(m.follows)
        assertEquals(listOf(0, 0, 1), m.slots)
        assertFalse(matchSlots(listOf(a, b, a), push.exercises).follows)
    }

    @Test fun nothingOfTheTemplateIsNotFollowing() {
        assertFalse(matchSlots(listOf(d, x), push.exercises).follows)
        assertFalse(matchSlots(emptyList(), push.exercises).follows)
    }

    @Test fun slotsOfReadsBlocksWithSetsOnly() {
        val w = done("2026-11-01", "Push A", a, c)
        val empty = w.copy(blocks = listOf(Block(b, emptyList())) + w.blocks)
        val m = slotsOf(empty, push)
        assertTrue(m.follows)
        assertEquals(listOf(null, 0, 2), m.slots)
    }

    // --- eras ---

    private val live = EraEntry("", "Current split", listOf("Push A", "Pull A"))

    @Test fun theEraStartsAtTheFirstWorkoutDoneWithTheSplitsTemplates() {
        val ws = listOf(done("2026-10-01", "Legs", a), done("2026-10-05", "Other", a), done("2026-11-02", "Push A", a, b), done("2026-11-09", "Push A", a))
        val eras = programEras(emptyList(), live, ws, "2026-12-10")
        assertEquals(1, eras.size)
        assertEquals("2026-11-02", eras.single().start)
        assertTrue(eras.single().current)
        assertNull(eras.single().end)
    }

    @Test fun noSplitWorkoutYetMeansNoStart() {
        val e = programEras(emptyList(), live, listOf(done("2026-10-01", "Legs", a)), "2026-12-10").single()
        assertNull(e.start)
        assertEquals(ProgramPrs.NONE.kinds, programPrsOf(emptyList(), e, listOf(push), rule).kinds)
    }

    @Test fun changingTheSplitEndsTheOldEraAndStartsANewOneAtItsFirstWorkout() {
        val old = EraEntry("2026-09-01", "Current split", listOf("Push A"))
        val new = EraEntry("2026-11-20", "Current split", listOf("Pull A"))
        val ws = listOf(done("2026-09-03", "Push A", a), done("2026-11-22", "Pull A", "Row"), done("2026-11-25", "Push A", a))
        val eras = programEras(listOf(old, new), EraEntry("", "Current split", listOf("Pull A")), ws, "2026-12-10")
        assertEquals(2, eras.size)
        assertEquals("2026-09-03" to "2026-11-20", eras[0].start to eras[0].end)
        assertFalse(eras[0].current)
        assertEquals("2026-11-22", eras[1].start) // the 25th's Push A is not of the new split
        assertTrue(eras[1].current)
    }

    @Test fun stoppingTheProgramLeavesNoCurrentEra() {
        val entries = listOf(EraEntry("2026-09-01", "Program", listOf("Push A")), EraEntry("2026-10-01", "", emptyList()))
        val eras = programEras(entries, null, listOf(done("2026-09-03", "Push A", a)), "2026-12-10")
        assertEquals(1, eras.size)
        assertFalse(eras.single().current)
        assertEquals("2026-10-01", eras.single().end)
        // Stopped after the last entry is not written yet: it ends today.
        val unwritten = programEras(listOf(EraEntry("2026-09-01", "Program", listOf("Push A"))), null, listOf(done("2026-09-03", "Push A", a)), "2026-12-10")
        assertEquals("2026-12-10", unwritten.single().end)
        assertFalse(unwritten.single().current)
    }

    @Test fun theStoredListRoundTripsAndDoesNotRepeat() {
        val entries = listOf(EraEntry("2026-09-01", "Current split", listOf("Push, A", "Pull|B;C")), EraEntry("2026-10-01", "", emptyList()))
        assertEquals(entries, decodeEras(encodeEras(entries)))
        assertEquals(entries, withEra(entries, EraEntry("2026-10-02", "", emptyList())))
        assertEquals(1, withEra(emptyList(), EraEntry("2026-09-01", "S", listOf("A"))).size)
        assertEquals(listOf(EraEntry("2026-09-01", "S", listOf("B"))), withEra(listOf(EraEntry("2026-09-01", "S", listOf("A"))), EraEntry("2026-09-01", "S", listOf("B"))))
        assertEquals(emptyList(), decodeEras("nonsense;2026|x"))
    }

    // --- the PRs ---

    private fun run(ws: List<Workout>, templates: List<SlotTemplate> = listOf(push, pull), on: Boolean = true, entries: List<EraEntry> = emptyList(), live: EraEntry? = this.live) =
        programPrsNow(on, ws, entries, live, templates, "2026-12-10", rule)

    @Test fun theFirstTimeInASlotSetsNothingAndABetterSecondOneIsAProgramPr() {
        val ws = listOf(
            workout("2026-11-02", "Push A", a to (60.0 to 8)),
            workout("2026-11-09", "Push A", a to (62.5 to 8)),
        )
        val r = run(ws)
        assertEquals(setOf(emptySet()), r.kinds[ws[0].date]!!.toSet())
        assertTrue(PrKind.WEIGHT in r.kinds[ws[1].date]!![0] || PrKind.ONE_RM in r.kinds[ws[1].date]!![0])
        assertTrue(r.kinds[ws[1].date]!![0].none { it.matched })
    }

    @Test fun aProgramPrIsNotAnOverallPrWhenTheLifterDidBetterOutsideTheProgram() {
        // A heavy bench in a workout that is not Push A (overall best 100 x 5); in Push A 60 -> 62.5: a program PR, not an overall one.
        val ws = listOf(
            workout("2026-10-20", "Quick", a to (100.0 to 5)),
            workout("2026-11-02", "Push A", a to (60.0 to 8)),
            workout("2026-11-09", "Push A", a to (62.5 to 8)),
        )
        val overall = prsOf(ws, rule)
        val program = run(ws)
        assertTrue(overall[ws[2].date]!![0].none { !it.matched })
        assertTrue(program.kinds[ws[2].date]!![0].isNotEmpty())
    }

    @Test fun aSetCanBeBothAnOverallAndAProgramPr() {
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)), workout("2026-11-09", "Push A", a to (70.0 to 8)))
        val overall = prsOf(ws, rule)[ws[1].date]!![0].filter { !it.matched }.toSet()
        val program = run(ws).kinds[ws[1].date]!![0]
        assertTrue((overall intersect program).isNotEmpty())
    }

    @Test fun programPrsUseTheSameKindsAsTheOverallOnes() {
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)), workout("2026-11-09", "Push A", a to (70.0 to 10)))
        val program = run(ws).kinds[ws[1].date]!![0]
        assertEquals(prsOf(ws, rule)[ws[1].date]!![0].filter { !it.matched && !it.first }.toSet(), program)
    }

    @Test fun aSlotIsNotTheSameAsAnotherTemplatesSlot() {
        val other = SlotTemplate("Push B", listOf(a))
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)), workout("2026-11-09", "Push B", a to (70.0 to 8)))
        val r = run(ws, listOf(push, other), live = EraEntry("", "Current split", listOf("Push A", "Push B")))
        assertTrue(r.kinds[ws[1].date]!![0].isEmpty()) // the first Push B in the era: nothing to beat there
    }

    @Test fun aSlotKeepsItsHistoryWhenAnExerciseIsLeftOut() {
        val ws = listOf(
            workout("2026-11-02", "Push A", a to (60.0 to 8), c to (20.0 to 10)),
            workout("2026-11-09", "Push A", a to (60.0 to 8)),
            workout("2026-11-16", "Push A", a to (60.0 to 8), c to (25.0 to 10)),
        )
        val r = run(ws)
        assertTrue(r.kinds[ws[2].date]!![1].isNotEmpty())
        assertEquals(listOf<Int?>(0), r.links[ws[1].date]!!.slots)
    }

    @Test fun aDeviatingWorkoutCountsForNothingAndAddsNothing() {
        val ws = listOf(
            workout("2026-11-02", "Push A", a to (60.0 to 8)),
            workout("2026-11-09", "Push A", b to (40.0 to 8), a to (90.0 to 8)), // a swap: not counted, and its 90 is not the slot's best
            workout("2026-11-16", "Push A", a to (65.0 to 8)),
        )
        val r = run(ws)
        assertNull(r.kinds[ws[1].date])
        assertFalse(r.links[ws[1].date]!!.follows)
        assertTrue(PrKind.WEIGHT in r.kinds[ws[2].date]!![0] || PrKind.ONE_RM in r.kinds[ws[2].date]!![0])
    }

    @Test fun overallPrsAreUntouchedByProgramPrs() {
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)), workout("2026-11-09", "Push A", a to (70.0 to 8)))
        val before = prsOf(ws, rule)
        run(ws)
        assertEquals(before, prsOf(ws, rule))
    }

    @Test fun workoutsBeforeTheEraAreNotInTheSlotsHistory() {
        val ws = listOf(
            workout("2026-09-01", "Push A", a to (100.0 to 8)),
            workout("2026-11-02", "Push A", a to (60.0 to 8)),
            workout("2026-11-09", "Push A", a to (62.5 to 8)),
        )
        // The era began on 11-01: the 100 kg of September is not its best, so 62.5 is a program PR.
        val r = run(ws, entries = listOf(EraEntry("2026-11-01", "Current split", listOf("Push A", "Pull A"))))
        assertNull(r.kinds[ws[0].date])
        assertTrue(r.kinds[ws[2].date]!![0].isNotEmpty())
    }

    @Test fun whenTheEraChangesTheOldProgramPrsGoAway() {
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)), workout("2026-11-09", "Push A", a to (70.0 to 8)))
        assertTrue(run(ws).kinds.containsKey(ws[1].date))
        // The split changed to other templates: Push A workouts are not in the running era.
        val r = run(ws, live = EraEntry("", "Current split", listOf("Pull A")), entries = listOf(EraEntry("2026-09-01", "Current split", listOf("Push A"))))
        assertTrue(r.kinds.isEmpty())
        // And when the program is stopped, there is none at all.
        assertTrue(run(ws, live = null).kinds.isEmpty())
    }

    @Test fun editingATemplatesOrderStartsItsSlotsFresh() {
        val ws = listOf(
            workout("2026-11-02", "Push A", a to (60.0 to 8), b to (40.0 to 8)),
            workout("2026-11-09", "Push A", a to (62.5 to 8), b to (42.5 to 8)),
        )
        assertTrue(run(ws).kinds[ws[1].date]!![1].isNotEmpty())
        // The order is now b, a: both workouts deviate from it, so nothing carries over.
        val flipped = SlotTemplate("Push A", listOf(b, a, c))
        val r = run(ws, listOf(flipped, pull))
        assertTrue(r.kinds.isEmpty())
        // A new workout in the new order starts the slots: nothing to beat yet.
        val more = ws + workout("2026-11-16", "Push A", b to (50.0 to 8), a to (70.0 to 8))
        val r2 = run(more, listOf(flipped, pull))
        assertTrue(r2.kinds[more[2].date]!!.all { it.isEmpty() })
    }

    @Test fun theSwitchOffGivesNothing() {
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)), workout("2026-11-09", "Push A", a to (70.0 to 8)))
        val r = run(ws, on = false)
        assertTrue(r.kinds.isEmpty() && r.links.isEmpty() && r.bests.isEmpty())
    }

    @Test fun aSetBeingLoggedIsJudgedAgainstItsSlot() {
        val ws = listOf(workout("2026-11-02", "Push A", a to (60.0 to 8)))
        val r = run(ws)
        val set = PrSet(SetType.NORMAL, 70.0, 8, null)
        val kinds = liveProgramKinds(r, "Push A", 0, listOf(set), listOf(null), LoadType.NORMAL, null, rule)
        assertTrue(kinds.single().isNotEmpty())
        assertTrue(liveProgramKinds(r, "Push A", 1, listOf(set), listOf(null), LoadType.NORMAL, null, rule).single().isEmpty())
        // Nothing was committed by judging.
        assertEquals(kinds, liveProgramKinds(r, "Push A", 0, listOf(set), listOf(null), LoadType.NORMAL, null, rule))
    }
}
