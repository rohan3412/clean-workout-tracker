package clean.core

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Program stats (2026-12-15, stage 4): the two scores with their reasons, the figures, the check-in and whose workout is whose. Hand-made workouts. */
class ProgramScoresTest {
    private val today = "2026-12-15"
    private fun ago(days: Int) = LocalDate.parse(today).minus(DatePeriod(days = days)).toString()
    private fun workout(daysAgo: Int, name: String, seconds: Long = 3600, vararg sets: Triple<String, Double, Int>): Workout {
        val date = "${ago(daysAgo)} 10:00:00"
        val blocks = sets.map { (e, kg, reps) -> Block(e, listOf(SetItem(WorkoutRow("1", date, name, "60", e, "1", kg.toString(), reps.toString(), "", "0.0", "0.0", "", ""), SetType.NORMAL))) }
        return Workout("1", date, name, seconds, blocks)
    }
    private val order = listOf("Push A", "Pull A", "Legs A")
    private val rotation = listOf(1, 3, 5, 8, 10, 12, 15, 17, 19, 22, 24, 26).reversed()
    private fun full(skip: Set<Int> = emptySet()) = rotation.withIndex().filter { it.value !in skip }.map { (i, d) -> workout(d, order[i % 3]) }

    // --- consistency ---

    @Test fun threeASweekInOrderIsFullMarks() {
        val s = consistencyScore(order, full(), ago(26), today)
        assertEquals(100, s.score)
        assertEquals(listOf("Did all of the last 12 planned sessions", "No long breaks", "Followed the order 11 of 11 times"), s.reasons)
    }

    @Test fun missedSessionsAreCountedAndCostPoints() {
        val s = consistencyScore(order, full(setOf(5, 12, 19)), ago(26), today)
        assertTrue(s.score!! in 50..95, "score ${s.score}")
        assertEquals("Missed 3 of the last 12 sessions", s.reasons[0])
    }

    @Test fun aLongBreakIsNamed() {
        val s = consistencyScore(order, full().filter { it.day <= ago(14) }, ago(26), today)
        assertTrue(s.reasons[1].startsWith("The longest break was 1"), s.reasons[1])
        assertTrue(s.score!! < 60)
    }

    @Test fun anOrderBrokenIsReported() {
        val ws = rotation.mapIndexed { i, d -> workout(d, order[if (i % 4 == 3) (i + 1) % 3 else i % 3]) }
        val s = consistencyScore(order, ws, ago(26), today)
        assertTrue(s.reasons.last().startsWith("Followed the order") && !s.reasons.last().contains("11 of 11"), s.reasons.last())
    }

    @Test fun nothingDoneHasNoScore() {
        val s = consistencyScore(order, emptyList(), null, today)
        assertNull(s.score)
        assertEquals(listOf("Not trained yet"), s.reasons)
    }

    @Test fun aOneTemplateProgramLeavesTheOrderOut() {
        val ws = listOf(26, 24, 22, 20, 18, 16, 14, 12, 10, 8, 6, 4, 2, 1).map { workout(it, "Full") }
        val s = consistencyScore(listOf("Full"), ws, ago(26), today)
        assertTrue(s.reasons.none { it.startsWith("Followed") })
        assertNotNull(s.score)
    }

    // --- balance ---

    private val even = mapOf(
        Muscle.CHEST to 10.0, Muscle.SHOULDERS to 10.0, Muscle.TRICEPS to 10.0, Muscle.LATS to 10.0, Muscle.UPPER_BACK to 10.0, Muscle.BICEPS to 10.0,
        Muscle.QUADS to 10.0, Muscle.HAMSTRINGS to 10.0, Muscle.GLUTES to 10.0, Muscle.CALVES to 10.0, Muscle.ABS to 10.0,
    )

    @Test fun anEvenWeekScoresFull() {
        val s = balanceScore(even)
        assertEquals(100, s.score)
        assertEquals("Push and pull are about even", s.reasons[0])
        assertEquals("No muscle is far behind the rest", s.reasons.last())
    }

    @Test fun pullBelowPushIsSaidInPercent() {
        val s = balanceScore(even + mapOf(Muscle.LATS to 6.0, Muscle.UPPER_BACK to 6.0, Muscle.BICEPS to 6.0))
        assertEquals("Pull is 40% below push", s.reasons[0])
        assertTrue(s.score!! < 100)
    }

    @Test fun aMuscleFarBehindIsNamed() {
        val s = balanceScore(even - Muscle.CALVES - Muscle.ABS)
        assertEquals("Calves and abs: far fewer sets than the rest", s.reasons.last())
        assertTrue(s.score!! < 95)
    }

    @Test fun noSetsHasNoScore() = assertNull(balanceScore(emptyMap()).score)

    @Test fun templatesGiveASetsPerWeekBeforeAnyTraining() {
        val shares = { e: String -> if (e == "Bench") mapOf(Muscle.CHEST to 1.0, Muscle.TRICEPS to 0.5) else mapOf(Muscle.LATS to 1.0) }
        val weekly = weeklyFromTemplates(listOf(listOf("Bench" to 3.0), listOf("Row" to 3.0)), shares)
        assertEquals(3.0, weekly[Muscle.CHEST]); assertEquals(1.5, weekly[Muscle.TRICEPS]); assertEquals(3.0, weekly[Muscle.LATS])
        assertNotNull(balanceScore(weekly).score)
        // Three templates run at the pace of 3 a week: a rotation is a week.
        assertEquals(3.0, weeklyFromTemplates(listOf(listOf("Bench" to 3.0), listOf("Row" to 3.0), listOf("Row" to 0.0)), shares)[Muscle.CHEST])
    }

    @Test fun workoutsGiveSetsPerWeekOverTheEra() {
        val ws = listOf(workout(13, "Push A", 3600, Triple("Bench", 60.0, 5)), workout(6, "Push A", 3600, Triple("Bench", 60.0, 5)))
        val weekly = weeklyFromWorkouts(ws, ago(13), today) { mapOf(Muscle.CHEST to 1.0) }
        assertEquals(1.0, weekly[Muscle.CHEST]!!, 0.01)  // 2 sets over 2 weeks
        assertTrue(!enoughForBalance(2, 3) && enoughForBalance(3, 3) && enoughForBalance(3, 6))
    }

    // --- figures ---

    @Test fun figuresCountWorkoutsAndTime() {
        val f = programFigures(full(), ago(26), today)
        assertEquals(12, f.workouts); assertEquals(27, f.days)
        assertEquals(3.1, f.perWeek, 0.05)
        assertEquals(3600, f.averageSeconds)
        assertEquals(0, f.durationTrend)
        assertEquals(listOf("Legs A", "Pull A", "Push A"), f.perTemplate.map { it.template }.sorted())
    }

    @Test fun aSlowingProgramTrendsUpInTime() {
        val ws = (0 until 6).map { workout(26 - it * 4, "Push A", 3000L + it * 600) }
        assertEquals(1, programFigures(ws, ago(26), today).durationTrend)
        assertNull(programFigures(ws.take(3), ago(26), today).durationTrend)
    }

    @Test fun liftProgressGivesBestAndGain() {
        val ws = listOf(workout(20, "Push A", 3600, Triple("Bench", 50.0, 5)), workout(10, "Push A", 3600, Triple("Bench", 60.0, 5)), workout(5, "Push A", 3600, Triple("Row", 40.0, 8)))
        val lifts = liftProgress(ws, EPLEY_RULE)
        val bench = lifts.first { it.exercise == "Bench" }
        assertEquals(2, bench.sessions); assertEquals(60.0, bench.bestWeight); assertEquals(1, bench.trend)
        assertEquals(20.0, bench.gainPercent!!, 0.5)
        assertNull(lifts.first { it.exercise == "Row" }.gainPercent)
        assertEquals("Bench", bestLiftOf(lifts)?.exercise)
        val check = checkInOf(1, lifts, ProgramScore(80, emptyList()), ProgramScore(70, emptyList()))
        assertEquals(20.0, check.strengthGain!!, 0.5)
    }

    // --- check-in ---

    @Test fun aCheckInIsDueOnceEveryFourWeeks() {
        assertEquals(0, checkInNumber(ago(27), today)); assertEquals(1, checkInNumber(ago(28), today)); assertEquals(2, checkInNumber(ago(60), today))
        assertEquals(0, checkInNumber(null, today))
        assertTrue(checkInDue(1, 0)); assertTrue(!checkInDue(1, 1)); assertTrue(checkInDue(2, 1)); assertTrue(!checkInDue(0, 0))
    }

    // --- whose workout ---

    @Test fun workoutsBelongToTheEraTheyWereDoneIn() {
        val programs = listOf(TrainingProgram(1, "PPL"), TrainingProgram(2, "Upper"))
        val eras = listOf(
            ProgramEra(ago(30), ago(10), "PPL", setOf("Push A"), false, 1),
            ProgramEra(ago(10), null, "Upper", setOf("Push A", "Upper 1"), true, 2),
        )
        val ws = listOf(workout(20, "Push A"), workout(12, "Other"), workout(5, "Push A"), workout(3, "Upper 1"))
        val map = programOfWorkouts(eras, programs, ws)
        assertEquals(mapOf(ws[0].date to 1L, ws[2].date to 2L, ws[3].date to 2L), map)
        assertEquals(listOf(ws[0]), workoutsOfEras(erasOfProgram(eras, 1, programs), ws))
        // An era written before programs had ids is found by its label.
        assertEquals(1, erasOfProgram(listOf(ProgramEra(ago(30), null, "PPL", setOf("Push A"), true)), 1, programs).size)
    }
}
