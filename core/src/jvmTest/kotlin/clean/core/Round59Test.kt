package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** Round 59: templates are proposed from the history, newest name first, with the latest workout's exercise order. */
class Round59Test {
    private fun workout(n: Int, name: String, vararg exercises: String) =
        buildWorkouts(rowsFor(n, "2025-01-%02d 10:00:00".format(n), name, 3600, exercises.map { NewBlock(it, listOf(NewSet(SetType.NORMAL, 40.0, 5))) }))[0]

    @Test
    fun `newest name first, the latest workout's order, names with a template left out`() {
        val log = listOf(
            workout(1, "Push", "a", "b"), workout(2, "Pull", "c"), workout(3, "Legs", "d"),
            workout(4, "Push", "b", "a"), workout(5, "Core", "e"),
        )
        val proposals = templateProposals(log, setOf("Core"))
        assertEquals(listOf("Push", "Legs", "Pull"), proposals.map { it.latest.name })
        assertEquals(listOf("b", "a"), proposals[0].latest.blocks.map { it.exercise })
        assertEquals(2, proposals[0].times)
    }

    @Test
    fun `filters by day, gym and exercise`() {
        val log = listOf(workout(1, "A", "a", "b"), workout(2, "B", "b"), workout(3, "C", "a"))
        assertEquals(3, filteredStats(log).sets - 1)
        assertEquals(listOf("B", "C"), filteredStats(log, from = "2025-01-02").workouts.map { it.name })
        assertEquals(listOf("A"), filteredStats(log, to = "2025-01-01").workouts.map { it.name })
        assertEquals(listOf("B"), filteredStats(log, at = { it.name == "B" }).workouts.map { it.name })
        val a = filteredStats(log, exercise = { it == "a" })
        assertEquals(listOf("A", "C"), a.workouts.map { it.name })
        assertEquals(2, a.sets)
        assertEquals(400.0, a.volume)
    }
}
