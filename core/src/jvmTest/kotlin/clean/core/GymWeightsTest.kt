package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** B12 (MF-2, MF-5): the weights a gym has, and the editable warm-up ladder, on several uneven gyms. */
class GymWeightsTest {
    /** A home rack with gaps: 2.5 steps to 20, then 22.5, 25, 30, 35, 40 (no 27.5, no 32.5). */
    private val home = GymWeights(dumbbells = parseWeightList("2.5-20:2.5, 22.5, 25, 30, 35, 40"))
    /** A plate-loaded bar with 1.25 kg plates but only two of them, and 2.5, 5, 10, 20 as pairs. */
    private val plateKit = PlateKit(20.0, linkedMapOf(20.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 2))
    private val bar = GymWeights(kit = plateKit)
    /** A machine stack in 5 kg steps. */
    private val stack = GymWeights(stack = 5.0)

    @Test fun `nothing set changes no weight`() {
        for (g in Gear.entries) for (w in listOf(0.0, 1.1, 31.25, 77.3, 143.0)) assertEquals(w, GymWeights.NONE.round(w, g))
        assertTrue(GymWeights.NONE.isNone)
        assertNull(GymWeights.NONE.step(30.0, true, Gear.DUMBBELL))
    }

    @Test fun `a dumbbell weight that does not exist goes to the nearest one that does`() {
        assertEquals(30.0, home.round(31.25, Gear.DUMBBELL))
        assertEquals(30.0, home.round(27.5, Gear.DUMBBELL)) // 25 and 30 tie: halves go up
        assertEquals(25.0, home.round(26.0, Gear.DUMBBELL))
        assertEquals(40.0, home.round(60.0, Gear.DUMBBELL)) // heavier than the rack
        assertEquals(2.5, home.round(1.0, Gear.DUMBBELL))
        assertEquals(31.25, home.round(31.25, Gear.BARBELL)) // only dumbbells use the rack
    }

    @Test fun `steps over the gaps in a rack`() {
        assertEquals(30.0, home.step(25.0, true, Gear.DUMBBELL))
        assertEquals(25.0, home.step(30.0, false, Gear.DUMBBELL))
        assertEquals(25.0, home.step(26.0, false, Gear.DUMBBELL))
        assertEquals(40.0, home.step(40.0, true, Gear.DUMBBELL))
        assertEquals(0.0, home.step(2.5, false, Gear.DUMBBELL))
    }

    @Test fun `a machine stack goes in its own steps`() {
        assertEquals(55.0, stack.round(57.4, Gear.MACHINE))
        assertEquals(60.0, stack.round(57.5, Gear.MACHINE))
        assertEquals(5.0, stack.round(1.0, Gear.MACHINE))
        assertEquals(60.0, stack.step(55.0, true, Gear.MACHINE))
        assertEquals(50.0, stack.step(55.0, false, Gear.MACHINE))
        assertEquals(60.0, stack.step(57.0, true, Gear.MACHINE))
        assertEquals(55.0, stack.step(57.0, false, Gear.MACHINE))
        assertEquals(0.0, stack.step(2.0, false, Gear.MACHINE))
        val odd = GymWeights(stack = 7.0)
        assertEquals(63.0, odd.round(61.0, Gear.MACHINE))
    }

    @Test fun `a bar goes to what its plates can make`() {
        // 1.25 plates in a pair make 2.5 kg jumps.
        assertEquals(62.5, bar.round(62.0, Gear.BARBELL))
        assertEquals(60.0, bar.round(60.9, Gear.BARBELL))
        assertEquals(20.0, bar.round(12.0, Gear.BARBELL)) // under the bar
        // 20 pairs: the kit stops at 20 + 2 x (20+10+5+2.5+1.25) = 97.5
        assertEquals(97.5, bar.round(130.0, Gear.BARBELL))
        assertEquals(65.0, bar.step(62.5, true, Gear.BARBELL))
        assertEquals(60.0, bar.step(62.5, false, Gear.BARBELL))
        assertEquals(20.0, bar.step(20.0, false, Gear.BARBELL))
    }

    @Test fun `a bar with no 1_25 plates jumps by 5`() {
        val kit = GymWeights(kit = PlateKit(20.0, linkedMapOf(25.0 to null, 10.0 to null, 2.5 to null)))
        assertEquals(60.0, kit.round(61.0, Gear.BARBELL)) // pairs of 2.5 make 5 kg jumps from the 20 kg bar
        assertEquals(55.0, kit.round(56.0, Gear.BARBELL))
    }

    @Test fun `lists and ranges are read as typed`() {
        assertEquals(listOf(2.5, 5.0, 7.5, 10.0, 15.0), parseWeightList("2.5-7.5:2.5, 10 15 ; 15, x, 0, -3"))
        assertEquals(emptyList<Double>(), parseWeightList(null))
        assertEquals(emptyList<Double>(), parseWeightList("5-1:2, 1-10, 1-10:0"))
        assertEquals("2.5,5,7.5", encodeWeightList(listOf(7.5, 2.5, 5.0, 5.0)))
        assertNull(encodeWeightList(emptyList()))
        assertEquals(31.25, parseWeightList("31.25").single())
        assertTrue(parseWeightList("1-300:0.5").isEmpty(), "too many to expand")
    }

    @Test fun `the gear comes from the flag, then the name`() {
        assertEquals(Gear.BARBELL, gearOf("Bench Press (Barbell)"))
        assertEquals(Gear.DUMBBELL, gearOf("Curl (Dumbbell)"))
        assertEquals(Gear.MACHINE, gearOf("Lat Pulldown (Cable)"))
        assertEquals(Gear.BARBELL, gearOf("Hip Thrust", 1))
        assertEquals(Gear.DUMBBELL, gearOf("Row (Dumbbell)", 0))
        assertNull(gearOf("Push Up (Bodyweight)"))
        assertNull(gearOf("Bench Press (Barbell)", 0))
    }

    @Test fun `stored gym text is read, and bad values count as not set`() {
        val g = parseGymWeights("5-15:5", "abc", true, plateKit)
        assertEquals(listOf(5.0, 10.0, 15.0), g.dumbbells)
        assertNull(g.stack)
        assertEquals(plateKit, g.kit)
        assertTrue(parseGymWeights(null, null, false, plateKit).isNone)
    }

    @Test fun `warm-ups round to what the gym has`() {
        // Old code rounded to the exercise step (2.5) alone, so any weight on that grid was suggested whether or not a dumbbell exists.
        val old = warmupSets(30.0, 2.5, WARMUP_SCHEMES.getValue("3 sets"))
        assertEquals(listOf(12.5, 17.5, 25.0), old.map { it.weight })
        val rack = warmupSets(30.0, 2.5, WARMUP_SCHEMES.getValue("3 sets")) { home.round(it, Gear.DUMBBELL) }
        assertEquals(listOf(12.5, 17.5, 25.0), rack.map { it.weight }) // all exist in this rack
        val sparse = GymWeights(dumbbells = listOf(10.0, 20.0, 30.0))
        val w = warmupSets(30.0, 2.5, WARMUP_SCHEMES.getValue("3 sets")) { sparse.round(it, Gear.DUMBBELL) }
        assertEquals(listOf(10.0, 20.0), w.map { it.weight }, "17.5/25 collapse onto the same dumbbells and 30 is the working weight")
        val machine = warmupSets(100.0, 2.5, WARMUP_SCHEMES.getValue("4 sets")) { stack.round(it, Gear.MACHINE) }
        assertEquals(listOf(40.0, 55.0, 70.0, 85.0), machine.map { it.weight })
        assertEquals(listOf(40.0, 60.0, 80.0), warmupSets(100.0, 2.5, WARMUP_SCHEMES.getValue("3 sets")).map { it.weight }) // unchanged without snap
    }

    @Test fun `the ladder is read from its stored text`() {
        assertNull(parseLadder(null))
        assertNull(parseLadder("junk,0x5,100x3,50x0"))
        assertEquals(listOf(0.4 to 8, 0.6 to 5, 0.75 to 3, 0.9 to 1), parseLadder("90x1,40x8,60x5,75x3,60x9"))
        assertEquals(LADDER_MAX_STEPS, parseLadder((1..20).joinToString(",") { "${it * 4}x5" })!!.size)
    }

    @Test fun `the default ladder stores nothing and reset puts it back`() {
        assertNull(encodeLadder(listOf(40 to 8, 60 to 5, 80 to 2)))
        assertNull(encodeLadder(emptyList()))
        assertEquals("40x8,60x5,75x3,90x1", encodeLadder(listOf(90 to 1, 40 to 8, 60 to 5, 75 to 3)))
        assertEquals(listOf(40 to 8, 60 to 5, 80 to 2), ladderSteps(null))
        assertEquals(listOf(40 to 8, 60 to 5, 75 to 3, 90 to 1), ladderSteps("40x8,60x5,75x3,90x1"))
        assertEquals(WARMUP_SCHEMES.keys.toList(), warmupChoices(null).keys.toList())
        assertEquals(WARMUP_SCHEMES.keys.toList() + CUSTOM_LADDER, warmupChoices("40x8,90x1").keys.toList())
    }

    @Test fun `a custom ladder gives the warm-ups the lifter chose, on weights that do not divide evenly`() {
        val mine = warmupChoices("40x8,60x5,75x3,90x1").getValue(CUSTOM_LADDER)
        assertEquals(listOf(40.0 to 8, 60.0 to 5, 75.0 to 3, 90.0 to 1), warmupSets(100.0, 2.5, mine).map { it.weight to it.reps })
        // 77.5 x 0.75 = 58.125 -> 57.5 at a 2.5 step; 77.5 x 0.9 = 69.75 -> 70
        assertEquals(listOf(30.0, 47.5, 57.5, 70.0), warmupSets(77.5, 2.5, mine).map { it.weight })
        // 100 lb at a 5 step
        assertEquals(listOf(40.0, 60.0, 75.0, 90.0), warmupSets(100.0, 5.0, mine).map { it.weight })
    }
}
