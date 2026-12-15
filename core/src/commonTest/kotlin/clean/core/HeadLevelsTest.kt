package clean.core

import clean.core.Head.*
import clean.core.Muscle.*
import clean.core.time.*
import kotlin.math.exp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime

/** Fatigue and retained strength per head (the Detailed Body page): the group figures with a head standing where a group stood. */
class HeadLevelsTest {
    private val now = LocalDateTime.parse("2025-06-10T12:00:00")
    private var number = 0
    private fun logged(at: LocalDateTime, block: NewBlock) = buildWorkouts(rowsFor(++number, STRONG_DATE_FORMAT.format(at), "w", 3600, listOf(block)))[0]
    private fun sets(count: Int) = List(count) { NewSet(SetType.NORMAL, 20.0, 10) }

    private val calves = mapOf("Raise" to MuscleUse(setOf(CALVES), heads = mapOf(SOLEUS to 1.0, GASTROCNEMIUS to MINOR_SHARE)), "Mystery" to MuscleUse(setOf(CALVES)))

    @Test
    fun `a head with the whole share is as tired as its group and a minor one less`() {
        val log = listOf(logged(now.minusHours(5), NewBlock("Raise", sets(4))))
        val musclesOf = { name: String -> calves.getValue(name) }
        val group = fatigue(log, now, musclesOf).getValue(CALVES)
        val heads = headFatigue(log, now, musclesOf)
        assertEquals(group, heads.getValue(SOLEUS), 1e-12)
        // Before the squash the figure is linear in the share: 1 - e^(-s) for the group, 1 - e^(-s / 4) for a head at a quarter.
        val s = -kotlin.math.ln(1 - group)
        assertEquals(1 - exp(-s * MINOR_SHARE), heads.getValue(GASTROCNEMIUS), 1e-12)
        assertTrue(heads.getValue(GASTROCNEMIUS) < heads.getValue(SOLEUS))
        // Every head is there; the ones the work never named are ready.
        assertEquals(Head.entries.toSet(), heads.keys)
        assertEquals(0.0, heads.getValue(UPPER_CHEST), 0.0)
        assertEquals("ready", fatigueWord(heads.getValue(UPPER_CHEST)))
    }

    @Test
    fun `an exercise that names no head tires none`() {
        val log = listOf(logged(now.minusHours(2), NewBlock("Mystery", sets(6))))
        val musclesOf = { name: String -> calves.getValue(name) }
        assertTrue(fatigue(log, now, musclesOf).getValue(CALVES) > FATIGUE_RECOVERING)
        assertTrue(headFatigue(log, now, musclesOf).values.all { it == 0.0 })
        assertTrue(headLastTrained(log, musclesOf).isEmpty())
        assertTrue(headRetainedStrength(log, now, musclesOf).values.all { it == STRENGTH_FLOOR })
    }

    @Test
    fun `heads by side follow the sides' own work`() {
        val order = List(4) { Side.LEFT }
        val log = listOf(logged(now.minusHours(3), NewBlock("Raise", sets(4), paired = true, shapes = shapesOf(order))))
        val musclesOf = { name: String -> calves.getValue(name) }
        val sided = headFatigueBySide(log, now, musclesOf).getValue(SOLEUS)
        assertEquals(fatigueBySide(log, now, musclesOf).getValue(CALVES).left, sided.left, 1e-12)
        assertEquals(0.0, sided.right, 0.0)
        val strength = headRetainedStrengthBySide(log, now, musclesOf).getValue(SOLEUS)
        assertEquals(1.0, strength.left, 0.0)
        assertEquals(STRENGTH_FLOOR, strength.right, 0.0)
    }

    @Test
    fun `retained strength and last trained per head`() {
        val then = now.minusDays(28)
        val log = listOf(logged(then, NewBlock("Raise", sets(3))), logged(now.minusDays(2), NewBlock("Mystery", sets(3))))
        val musclesOf = { name: String -> calves.getValue(name) }
        assertEquals(then, headLastTrained(log, musclesOf)[SOLEUS])
        assertNull(headLastTrained(log, musclesOf)[UPPER_CHEST])
        // Full for fourteen days, then fading with a 28-day half-life: 28 days is 14 days past the full time.
        assertEquals(kotlin.math.sqrt(0.5), headRetainedStrength(log, now, musclesOf).getValue(SOLEUS), 1e-9)
        // The group was trained two days ago by the other exercise; the head was not.
        assertEquals(1.0, retainedStrength(log, now, musclesOf).getValue(CALVES), 0.0)
        assertTrue(headRetainedStrength(log, now, musclesOf).getValue(SOLEUS) < 1.0)
        assertEquals(STRENGTH_FLOOR, headRetainedStrength(log, now, musclesOf).getValue(RHOMBOIDS), 0.0)
    }
}
