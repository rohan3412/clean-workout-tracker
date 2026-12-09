package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Round 55 (the user's rules): drop sets count toward every PR, warm-ups toward none; and once the lifter is seasoned (12 workouts
 * before, over at least 28 days), the PRs of an exercise's or a variation's first session are grey ("first time"), like a matched best,
 * so gold is kept for beating a best that already existed.
 */
class Round55PrTest {
    private fun date(offset: Int): String =
        if (offset < 31) "2025-01-%02d 10:00:00".format(offset + 1) else "2025-02-%02d 10:00:00".format(offset - 30)

    private fun lift(w: Double, r: Int, type: SetType = SetType.NORMAL) = NewSet(type, w, r)

    private fun workout(n: Int, offset: Int, vararg blocks: NewBlock) =
        buildWorkouts(rowsFor(n, date(offset), "w", 3600, blocks.toList()))[0]

    /** [count] workouts of "a", [gap] days apart, each a little heavier than the one before. */
    private fun history(count: Int, gap: Int) = List(count) { i -> workout(i + 1, i * gap, NewBlock("a", listOf(lift(40.0 + i, 5)))) }

    private fun prs(log: List<Workout>) = prsOf(log, EPLEY_RULE).toSortedMap().values.toList()

    @Test
    fun `a new exercise's first PRs are gold for a beginner`() {
        val log = history(3, 3) + workout(4, 9, NewBlock("b", listOf(lift(20.0, 10))))
        assertEquals(setOf(PrKind.ONE_RM, PrKind.VOLUME, PrKind.REPS), prs(log).last()[0])
    }

    @Test
    fun `after 12 workouts over 28 days a new exercise's first PRs are grey, while beating a best stays gold`() {
        // Twelve workouts three days apart: the thirteenth is on day 36.
        val log = history(12, 3) + workout(13, 36, NewBlock("a", listOf(lift(60.0, 5))), NewBlock("b", listOf(lift(20.0, 10))))
        val last = prs(log).last()
        assertTrue(PrKind.ONE_RM in last[0], "a's new best is gold: ${last[0]}")
        assertEquals(setOf(PrKind.ONE_RM_FIRST, PrKind.VOLUME_FIRST, PrKind.REPS_FIRST), last[1])
        assertTrue(last[1].all { it.matched && it.first })
    }

    @Test
    fun `a variation is an exercise, so its first session is grey too`() {
        val log = history(12, 3) + workout(13, 36, NewBlock("a (Cable)", listOf(lift(15.0, 12))))
        assertTrue(prs(log).last()[0].isNotEmpty())
        assertTrue(prs(log).last()[0].all { it.first })
    }

    @Test
    fun `both conditions are needed`() {
        // Twelve workouts, but all in twelve days.
        val quick = history(12, 1) + workout(13, 12, NewBlock("b", listOf(lift(20.0, 10))))
        assertTrue(prs(quick).last()[0].none { it.first })
        // Forty days, but six workouts.
        val slow = history(6, 8) + workout(7, 48, NewBlock("b", listOf(lift(20.0, 10))))
        assertTrue(prs(slow).last()[0].none { it.first })
    }

    @Test
    fun `seasoned is at least 12 workouts before and at least 28 days since the first`() {
        val first = "2025-01-01 10:00:00"
        assertTrue(isSeasoned(12, first, "2025-01-29 10:00:00"))
        assertFalse(isSeasoned(12, first, "2025-01-28 10:00:00"))
        assertFalse(isSeasoned(11, first, "2025-03-01 10:00:00"))
        assertFalse(isSeasoned(40, null, "2025-03-01 10:00:00"))
        assertEquals(null, seasonedFrom(history(12, 3)))
        assertEquals(date(36), seasonedFrom(history(14, 3)))
    }

    @Test
    fun `a matched best stays as it is on a first session`() {
        assertEquals(setOf(PrKind.WEIGHT_MATCHED), setOf(PrKind.WEIGHT_MATCHED).asFirstSession())
        assertEquals(emptySet(), emptySet<PrKind>().asFirstSession())
        assertEquals(setOf(PrKind.DURATION_FIRST), setOf(PrKind.DURATION).asFirstSession())
    }

    @Test
    fun `the quick recount after a change equals the full one, also when the seasoned point moves`() {
        val log = history(12, 3) + workout(13, 36, NewBlock("b", listOf(lift(20.0, 10))))
        val before = prsOf(log, EPLEY_RULE)
        // Taking out an early workout moves the seasoned point: b's PRs turn gold.
        val fewer = log.drop(1)
        assertEquals(prsOf(fewer, EPLEY_RULE), prsAfterChange(before, log, fewer, EPLEY_RULE))
        assertTrue(prsAfterChange(before, log, fewer, EPLEY_RULE)[date(36)]!![0].none { it.first })
        assertTrue(before[date(36)]!![0].all { it.first })
        // Editing the last workout leaves the point where it was.
        val edited = log.dropLast(1) + workout(13, 36, NewBlock("b", listOf(lift(25.0, 10))))
        assertEquals(prsOf(edited, EPLEY_RULE), prsAfterChange(before, log, edited, EPLEY_RULE))
    }

    @Test
    fun `a drop set earns PRs and a warm-up never does`() {
        val log = listOf(
            workout(1, 0, NewBlock("a", listOf(lift(50.0, 5)))),
            workout(2, 1, NewBlock("a", listOf(lift(100.0, 20, SetType.WARMUP), lift(45.0, 5), lift(30.0, 20, SetType.DROP)))),
        )
        val day = prs(log).last()
        assertEquals(emptySet(), day[0])
        assertEquals(setOf(PrKind.VOLUME, PrKind.REPS), day[2])
    }
}
