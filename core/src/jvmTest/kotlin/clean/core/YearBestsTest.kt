package clean.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** B12 (MF-6): the best of one calendar year, per record kind, from the same rows; the all-time records and the PR rule are untouched. */
class YearBestsTest {
    private val rule = EPLEY_RULE

    private fun session(day: String, vararg sets: Pair<Double, Int>, time: String = "10:00:00"): Session {
        val w = buildWorkouts(rowsFor(1, "$day $time", "w", 60, listOf(NewBlock("x", sets.map { NewSet(SetType.NORMAL, it.first, it.second) }))))[0]
        return sessionsOf(listOf(w), "x").single()
    }

    /** Weekly sessions from [from] for [weeks] weeks, a top set that creeps up with noise (seeded, so every run is the same). */
    private fun weekly(from: java.time.LocalDate, weeks: Int, start: Double, seed: Int, skip: Double = 0.0): List<Session> {
        val r = Random(seed)
        var kg = start
        return (0 until weeks).filter { r.nextDouble() >= skip }.map { i ->
            kg += r.nextDouble(-1.0, 2.0)
            val top = Math.round(kg / 2.5) * 2.5
            session(from.plusWeeks(i.toLong()).toString(), top to r.nextInt(3, 9), (top - 10) to r.nextInt(8, 13))
        }
    }

    private fun assertYearsAddUp(sessions: List<Session>) {
        val all = recordsOf(sessions, rule)
        val perYear = yearsWithSessions(sessions).map { recordsInYear(sessions, it, rule) }
        assertEquals(all.weight?.value, perYear.mapNotNull { it.weight?.value }.maxOrNull())
        assertEquals(all.reps?.value, perYear.mapNotNull { it.reps?.value }.maxOrNull())
        assertEquals(all.estimated1Rm?.value, perYear.mapNotNull { it.estimated1Rm?.value }.maxOrNull())
        assertEquals(all.setVolume?.value, perYear.mapNotNull { it.setVolume?.value }.maxOrNull())
        assertEquals(all.sessionVolume?.value, perYear.mapNotNull { it.sessionVolume?.value }.maxOrNull())
    }

    @Test
    fun `a steady year in two years, each year's best is from its own sessions and the best of the years is the all-time best`() {
        val s = weekly(java.time.LocalDate.of(2025, 1, 6), 52, 60.0, 1) + weekly(java.time.LocalDate.of(2026, 1, 5), 50, 80.0, 2)
        val y26 = recordsInYear(s, 2026, rule)
        assertEquals(recordsOf(s.filter { it.date.startsWith("2026") }, rule), y26)
        assertTrue(y26.weight!!.date.startsWith("2026"))
        assertTrue(recordsInYear(s, 2025, rule).weight!!.date.startsWith("2025"))
        assertYearsAddUp(s)
        assertEquals(listOf(2026, 2025), yearsWithSessions(s))
    }

    @Test
    fun `a comeback, this year is below the old best, which stays the all-time record`() {
        val s = listOf(session("2025-03-01", 100.0 to 5), session("2025-04-01", 102.5 to 3)) +
            weekly(java.time.LocalDate.of(2026, 9, 7), 12, 60.0, 3)
        val all = recordsOf(s, rule)
        val y = recordsInYear(s, 2026, rule)
        assertEquals(102.5, all.weight!!.value)
        assertTrue(y.weight!!.value < 100.0, "this year's best weight is its own: ${y.weight}")
        assertTrue(y.estimated1Rm!!.value < all.estimated1Rm!!.value)
        assertYearsAddUp(s)
    }

    @Test
    fun `irregular years with a gap list only the years with sets, newest first, and add up to the all-time bests`() {
        val s = weekly(java.time.LocalDate.of(2023, 2, 6), 20, 50.0, 4, skip = 0.4) + weekly(java.time.LocalDate.of(2025, 6, 2), 15, 65.0, 5, skip = 0.5)
        assertEquals(listOf(2025, 2023), yearsWithSessions(s))
        assertNull(recordsInYear(s, 2024, rule).weight)
        assertYearsAddUp(s)
    }

    @Test
    fun `a lift not done this year has no records for it but keeps its earlier years`() {
        val s = weekly(java.time.LocalDate.of(2025, 1, 6), 30, 70.0, 6)
        val now = recordsInYear(s, 2026, rule)
        assertNull(now.weight); assertNull(now.reps); assertNull(now.estimated1Rm); assertNull(now.setVolume); assertNull(now.sessionVolume)
        assertTrue(now.repsAtWeight.isEmpty())
        assertEquals(listOf(2025), yearsWithSessions(s))
        assertEquals(emptyList(), yearsWithSessions(emptyList()))
    }

    @Test
    fun `the year boundary, 31 December late and 1 January early belong to different years`() {
        val s = listOf(session("2025-12-31", 120.0 to 3, time = "23:59:59"), session("2026-01-01", 90.0 to 5, time = "00:00:00"))
        assertEquals(120.0, recordsInYear(s, 2025, rule).weight!!.value)
        assertEquals(90.0, recordsInYear(s, 2026, rule).weight!!.value)
        assertEquals(listOf(2026, 2025), yearsWithSessions(s))
        assertEquals(2025, yearOfDate("2025-12-31 23:59:59"))
        assertEquals(2026, yearOfDate("2026-01-01"))
        assertNull(yearOfDate("26-01-01"))
        assertNull(yearOfDate(""))
    }

    @Test
    fun `reps at each weight are the year's own, and the new Weight PR rule is as it was`() {
        val s = listOf(session("2025-05-01", 30.0 to 25), session("2026-02-01", 25.0 to 16))
        assertEquals(listOf(25.0), recordsInYear(s, 2026, rule).repsAtWeight.map { it.weight })
        // All time, 25 kg x 16 sits under 30 kg x 25 (dimmed bars, no Weight PR); the year view does not change that.
        assertEquals(setOf(25.0), dominatedWeights(recordsOf(s, rule).repsAtWeight))
        assertEquals(true, repsBeatenByBetterWeight(25.0, 16, false, mapOf(30.0 to 25, 25.0 to 16)))
    }
}
