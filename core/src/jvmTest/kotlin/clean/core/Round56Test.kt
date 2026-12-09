package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Round 56: the finish summary's "First times" names each exercise whose first session's PRs went grey, once, in workout order. */
class Round56Test {
    private fun date(offset: Int): String =
        if (offset < 31) "2025-01-%02d 10:00:00".format(offset + 1) else "2025-02-%02d 10:00:00".format(offset - 30)

    private fun workout(n: Int, offset: Int, vararg blocks: NewBlock) = buildWorkouts(rowsFor(n, date(offset), "w", 3600, blocks.toList()))[0]

    private fun lift(w: Double, r: Int) = NewSet(SetType.NORMAL, w, r)

    @Test
    fun `first times are the new exercises of a seasoned lifter, each once`() {
        val history = List(12) { i -> workout(i + 1, i * 3, NewBlock("a", listOf(lift(40.0 + i, 5)))) }
        val last = workout(13, 36, NewBlock("b", listOf(lift(20.0, 10), lift(22.5, 10))), NewBlock("a", listOf(lift(60.0, 5))), NewBlock("c (Cable)", listOf(lift(10.0, 12))))
        val log = history + last
        val prs = prsOf(log, EPLEY_RULE)
        assertEquals(listOf("b", "c (Cable)"), firstTimes(last, prs[last.date]!!))
    }

    @Test
    fun `a beginner has no first times, their first PRs being gold`() {
        val log = listOf(workout(1, 0, NewBlock("a", listOf(lift(40.0, 5)))), workout(2, 3, NewBlock("b", listOf(lift(20.0, 10)))))
        val prs = prsOf(log, EPLEY_RULE)
        assertEquals(emptyList(), firstTimes(log[1], prs[log[1].date]!!))
    }

    @Test
    fun `dumbbells, kettlebells, bands and body weight are the same at any gym, machines and barbells are not`() {
        for (n in listOf("Bicep Curl (Dumbbell)", "Swing (Kettlebell)", "Front Raise (Plate)", "Pull Apart (Band)", "Dumbbell Fly"))
            assertTrue(gymFree(n, LoadType.NORMAL), n)
        for (n in listOf("Squat (Barbell)", "Curl (EZ Bar)", "Deadlift (Trap Bar)", "Leg Press (Plate Loaded)", "Bench Press (Smith Machine)", "Lat Pulldown (Cable)", "Chest Press (Machine)", "Pull Up (Assisted)", "Leg Press", "Tricep Pushdown (Rope)"))
            assertFalse(gymFree(n, LoadType.NORMAL), n)
        assertTrue(gymFree("Pull Up", LoadType.BODYWEIGHT))
        assertTrue(gymFree("Plank", LoadType.TIMED))
        assertTrue(gymFree("Pull Up (Weighted)", LoadType.NORMAL))
        assertFalse(gymFree("Pull Up (Assisted)", LoadType.ASSISTED))
    }

    @Test
    fun `a left-out gym keeps only its free weights, and a workout with none drops out`() {
        val a = workout(1, 0, NewBlock("Chest Press (Machine)", listOf(lift(50.0, 8))), NewBlock("Bicep Curl (Dumbbell)", listOf(lift(12.0, 10))))
        val b = workout(2, 3, NewBlock("Chest Press (Machine)", listOf(lift(55.0, 8))))
        val c = workout(3, 6, NewBlock("Chest Press (Machine)", listOf(lift(60.0, 8))))
        val all = listOf(a, b, c)
        val free = { n: String -> gymFree(n, LoadType.NORMAL) }
        val gyms = mapOf(a.date to "Hotel", b.date to "Hotel")
        assertSame(all, statWorkoutsByGym(all, gyms, "Home", emptySet(), free))
        val kept = statWorkoutsByGym(all, gyms, "Home", setOf("Hotel"), free)
        assertEquals(listOf(a.date, c.date), kept.map { it.date })
        assertEquals(listOf("Bicep Curl (Dumbbell)"), kept[0].blocks.map { it.exercise })
        // No gym of its own: at the main one.
        assertEquals(listOf(a.date, b.date), statWorkoutsByGym(all, gyms, "Home", setOf("Home"), free).map { it.date })
    }
}
