package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNull

/** Round 47 (2026-12-04): spoken set names, short PR words, the small line's smallest span, the rest warning and time left. All data invented. */
class Round47Test {
    @Test fun aSetIsSpokenAsTheScreenShowsIt() {
        // Two warm-ups, three working sets, a drop set: W W 1 2 3 D on the screen.
        val types = listOf(SetType.WARMUP, SetType.WARMUP, SetType.NORMAL, SetType.NORMAL, SetType.FAILURE, SetType.DROP)
        var number = 0
        val ofKind = HashMap<SetType, Int>()
        val spoken = types.map { t ->
            if (t.numbered) number++
            ofKind[t] = (ofKind[t] ?: 0) + 1
            spokenSetName(t, number, ofKind.getValue(t))
        }
        assertEquals(listOf("Warm-up 1", "Warm-up 2", "Set 1", "Set 2", "Set 3", "Drop set 1"), spoken)
    }

    @Test fun everyPrKindHasAShortWordNoLongerThanItsLabel() {
        for (k in PrKind.entries) assertTrue(k.short.length <= k.label.length, k.name)
        assertEquals("Wt", PrKind.WEIGHT.short)
        assertEquals("Vol", PrKind.VOLUME_MATCHED.short)
        assertEquals("1RM", PrKind.ONE_RM.short)
    }

    @Test fun aSmallLineIsAtLeastItsSmallestSpanTallAndCentred() {
        // 100 to 101 kg with a 5 kg floor: drawn from 98 to 103.
        assertEquals(98.0 to 5.0, sparkRange(listOf(100.0, 101.0, 100.5), minSpan = 5.0))
        // Wider than the floor: as it is.
        assertEquals(80.0 to 20.0, sparkRange(listOf(80.0, 100.0), minSpan = 5.0))
        // Level with no floor: no span (the middle line).
        assertEquals(50.0 to null, sparkRange(listOf(50.0, 50.0)))
        // A goal is kept in view.
        assertEquals(70.0 to 30.0, sparkRange(listOf(90.0, 100.0), goal = 70.0, minSpan = 5.0))
        assertEquals(5.0, liftSparkSpan(listOf(60.0, 100.0)))
    }

    @Test fun theRestWarningComesTenSecondsBeforeTheEndOfALongEnoughRest() {
        val end = 1_000_000L
        assertEquals(end - 10_000, restWarnAt(end, 90, end - 90_000))
        // A rest under 20 s has none.
        assertNull(restWarnAt(end, 15, end - 15_000))
        // Its moment has passed.
        assertNull(restWarnAt(end, 90, end - 5_000))
    }

    private fun row(day: String, name: String, seconds: Int, exercise: String, order: String) =
        WorkoutRow("1", "$day 10:00:00", name, seconds.toString(), exercise, order, "50", "5", "", "", "", "", "")

    /** A workout called [name] on [day] that took [seconds] for [sets] sets. */
    private fun w(day: String, name: String, seconds: Int, sets: Int): Workout =
        buildWorkouts((1..sets).map { row(day, name, seconds, "Squat", it.toString()) }).single()

    @Test fun theTimeLeftComesFromTheSameWorkoutsPace() {
        val history = listOf(
            w("2026-11-01", "Upper", 3600, 20), // 180 s a set
            w("2026-11-03", "Lower", 3000, 30), // 100 s a set
            w("2026-11-05", "Upper", 4000, 20), // 200 s a set
            w("2026-11-07", "Upper", 3000, 20), // 150 s a set
        )
        // Upper's middle pace is 180 s; Lower's own is 100 s.
        assertEquals(180.0, secondsPerSet(history, "Upper"))
        assertEquals(100.0, secondsPerSet(history, "Lower"))
        // A name never done: the middle of the last five of any (100, 150, 180, 200).
        assertEquals(165.0, secondsPerSet(history, "Push"))
        // A workout left open (2 h for 2 sets) and one under a minute are left out.
        assertNull(secondsPerSet(listOf(w("2026-11-09", "Open", 7200, 2), w("2026-11-10", "Short", 30, 3)), "Open"))
        assertEquals("about 25 min left", timeLeftWords(8, 180.0))
        assertEquals("about 7 min left", timeLeftWords(4, 100.0))
        assertEquals("under 5 min left", timeLeftWords(1, 180.0))
        assertEquals("about 1 h 10 min left", timeLeftWords(23, 180.0))
        assertEquals("about 1 h left", timeLeftWords(20, 180.0))
        assertNull(timeLeftWords(0, 180.0))
        assertNull(timeLeftWords(5, null))
    }
}
