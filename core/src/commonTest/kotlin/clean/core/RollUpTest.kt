package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** B9 (UX-5): the Overall page's best-1RM line follows one variation; a cable number never dominates a dumbbell line. */
class RollUpTest {
    private fun d(n: Int) = "2026-${(1 + n / 28).toString().padStart(2, '0')}-${(1 + n % 28).toString().padStart(2, '0')} 10:00:00"

    /** A comeback year, a dumbbell and a cable variation on alternating days: the cable stack reads about six times the dumbbell. */
    private val mixed: Map<String, List<Pair<String, Double?>>> = (0 until 24).associate { i ->
        d(i * 3) to if (i % 2 == 0) listOf("Row (Dumbbell)" to 20.0 + i, "Row (Cable)" to 120.0 + i) else listOf("Row (Dumbbell)" to 21.0 + i)
    }

    @Test fun aVariationsLineIsItsOwnNumbersNeverTheHighestOfSeveral() {
        val dumbbell = variationOneRmPoints(mixed, "Row (Dumbbell)")
        assertEquals(24, dumbbell.size)
        assertTrue(dumbbell.all { it.second < 60.0 }, "a cable number leaked into the dumbbell line: $dumbbell")
        val cable = variationOneRmPoints(mixed, "Row (Cable)")
        assertEquals(12, cable.size)
        assertTrue(cable.all { it.second > 100.0 })
        assertEquals(dumbbell.map { it.first }, dumbbell.map { it.first }.sorted())
    }

    @Test fun twoSessionsOfOneVariationInADayGiveItsHigherEstimate() {
        val day = mapOf(d(0) to listOf("A" to 50.0, "A" to 55.0, "B" to 90.0))
        assertEquals(listOf(d(0) to 55.0), variationOneRmPoints(day, "A"))
        assertEquals(emptyList(), variationOneRmPoints(day, "C"))
        assertEquals(emptyList(), variationOneRmPoints(mapOf(d(0) to listOf("A" to null)), "A"))
    }

    @Test fun theLineOpensOnTheVariationDoneMostRecently() {
        assertEquals("B", mostRecentVariation(mapOf("A" to d(5), "B" to d(9), "C" to d(2))))
        assertEquals("A", mostRecentVariation(mapOf("B" to d(5), "A" to d(5))))
        assertNull(mostRecentVariation(emptyMap()))
    }
}
