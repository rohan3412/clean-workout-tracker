package clean.app

import org.junit.experimental.categories.Category
import clean.core.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The figure's outlines know which limb they are: a muscle or head drawn on one side has the same number on the other. */
@Category(Regression::class)
class BodyPathsTest {
    @Test
    fun `each muscle and head has as many outlines on the left as on the right`() {
        for ((name, view) in listOf("front" to BODY_FRONT, "back" to BODY_BACK)) {
            val counts = view.filter { it.side != null }.groupingBy { Triple(it.muscle, it.head, it.side) }.eachCount()
            assertTrue("$name view has sided outlines", counts.isNotEmpty())
            for ((key, n) in counts) {
                val other = if (key.third == Side.LEFT) Side.RIGHT else Side.LEFT
                assertEquals("$name ${key.first} ${key.second}", n, counts[Triple(key.first, key.second, other)])
            }
        }
    }

    @Test
    fun `the female figure has the same limbs twinned and shades every muscle and head the male one does`() {
        for ((name, view) in listOf("front" to BODY_FRONT_FEMALE, "back" to BODY_BACK_FEMALE)) {
            val counts = view.filter { it.side != null }.groupingBy { Triple(it.muscle, it.head, it.side) }.eachCount()
            for ((key, n) in counts) {
                val other = if (key.third == Side.LEFT) Side.RIGHT else Side.LEFT
                assertEquals("female $name ${key.first} ${key.second}", n, counts[Triple(key.first, key.second, other)])
            }
        }
        val male = (BODY_FRONT + BODY_BACK)
        val female = (BODY_FRONT_FEMALE + BODY_BACK_FEMALE)
        assertEquals(male.mapNotNull { it.muscle }.toSet(), female.mapNotNull { it.muscle }.toSet())
        assertEquals(male.mapNotNull { it.head }.toSet(), female.mapNotNull { it.head }.toSet())
        // The upper back is shaded on the female back by the rhomboids' own outlines, and the lats by the two big ones.
        assertTrue(BODY_BACK_FEMALE.any { it.muscle == clean.core.Muscle.UPPER_BACK && it.head == null })
        assertEquals(2, BODY_BACK_FEMALE.count { it.muscle == clean.core.Muscle.LATS })
    }

    @Test
    fun `only the neck's centre, the head and the hair lie across the midline`() {
        val across = (BODY_FRONT + BODY_BACK).filter { it.side == null }
        assertTrue(across.all { it.muscle == null || it.muscle == clean.core.Muscle.NECK })
        assertNotNull(BODY_FRONT.firstOrNull { it.side == Side.RIGHT })
    }
}
