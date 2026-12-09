package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TourTest {
    @Test fun theTourIsSixStepsWithEachTitleOnce() {
        assertEquals(6, TOUR_STEPS.size)
        assertEquals(TOUR_STEPS.size, TOUR_STEPS.map { it.title }.distinct().size)
        assertTrue(TOUR_STEPS.all { it.title.isNotBlank() && it.text.isNotBlank() })
    }

    @Test fun twoStepsOnHomeThenFourOnThePracticeWorkoutEachLightingItsOwnPart() {
        assertEquals(listOf(TourTarget.TABS, TourTarget.PLUS), TOUR_STEPS.take(2).map { it.target })
        assertTrue(TOUR_STEPS.take(2).none { it.onWorkout })
        assertEquals(listOf(TourTarget.SET_FIELDS, TourTarget.SET_TICK, TourTarget.REST, TourTarget.FINISH), TOUR_STEPS.drop(2).map { it.target })
        assertTrue(TOUR_STEPS.drop(2).all { it.onWorkout })
        assertEquals(TourTarget.REST, TOUR_STEPS[TOUR_REST_STEP].target)
        // The practice workout says so on its first step.
        assertTrue("nothing here is saved" in TOUR_STEPS[2].text)
    }

    @Test fun theCardGoesWhereThereIsRoomAndNeverOverTheLitPart() {
        val h = 800f; val card = 260f; val top = 24f; val bottom = 48f; val m = 16f
        // Lit low (the dock): the card goes to the top, and ends above the lit part.
        val low = tourCardPlace(h, card, 700f, 760f, top, bottom, m)
        assertEquals(TourCardPlace.TOP, low)
        assertTrue(tourCardTop(low, h, card, top, bottom, m) + card <= 700f)
        // Lit high (the Finish button): the card goes to the bottom, below it.
        val high = tourCardPlace(h, card, 40f, 88f, top, bottom, m)
        assertEquals(TourCardPlace.BOTTOM, high)
        assertTrue(tourCardTop(high, h, card, top, bottom, m) >= 88f)
        // Nothing lit: the middle.
        assertEquals(TourCardPlace.MIDDLE, tourCardPlace(h, card, null, null, top, bottom, m))
        // A set row a third of the way down a small screen: only the room below fits, so it goes there.
        val small = tourCardPlace(560f, card, 180f, 230f, top, bottom, m)
        assertEquals(TourCardPlace.BOTTOM, small)
        assertTrue(tourCardTop(small, 560f, card, top, bottom, m) >= 230f)
    }

    @Test fun theLitWindowStaysOnTheScreen() {
        // The dock touching the bottom edge, padded past it: the window is pulled back inside.
        val (l, t, r, b) = tourSpot(10f, 740f, 350f, 800f, 6f, 360f, 800f, 2f).toList()
        assertTrue(l >= 2f && t >= 2f && r <= 358f && b <= 798f)
        assertTrue(r > l && b > t)
        // A part well inside the screen is only padded.
        assertEquals(listOf(94f, 94f, 206f, 156f), tourSpot(100f, 100f, 200f, 150f, 6f, 360f, 800f, 2f).toList())
    }
}
