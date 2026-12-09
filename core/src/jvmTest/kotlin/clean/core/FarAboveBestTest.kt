package clean.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FarAboveBestTest {
    private fun sessionsOf(vararg sets: NewSet): List<Session> =
        sessionsByExercise(buildWorkouts(rowsFor(1, "2025-01-01 10:00:00", "w", 3600, listOf(NewBlock("x", sets.toList())))))["x"].orEmpty()

    @Test
    fun `fifty percent more than the heaviest working set is the line`() {
        val sessions = sessionsOf(NewSet(SetType.NORMAL, 80.0, 5), NewSet(SetType.NORMAL, 100.0, 5))
        assertFalse(farAboveBest(100.0, sessions))
        assertFalse(farAboveBest(150.0, sessions))
        assertTrue(farAboveBest(150.5, sessions))
        assertTrue(farAboveBest(1000.0, sessions))
    }

    @Test
    fun `a heavier warm-up does not move the line and no history never questions a weight`() {
        val sessions = sessionsOf(NewSet(SetType.WARMUP, 300.0, 1), NewSet(SetType.NORMAL, 100.0, 5))
        assertTrue(farAboveBest(200.0, sessions))
        assertFalse(farAboveBest(1000.0, emptyList()))
        assertFalse(farAboveBest(1000.0, sessionsOf(NewSet(SetType.NORMAL, 0.0, 10))))
    }
}
