package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Round 57: names are `Exercise (Equipment) (Variation)`, labels stack, and each variation's page is its parent's. */
class Round57VariationsTest {
    @Test fun theParentIsTheExerciseWithItsEquipment() {
        assertEquals("Lat Pulldown (Cable)", variationParent("Lat Pulldown (Cable) (Wide Grip)"))
        assertEquals("Lat Pulldown (Cable)", variationParent("Lat Pulldown (Cable) (Neutral Grip) (Shoulder Width)"))
        assertEquals("Triceps Pushdown (Cable)", variationParent("Triceps Pushdown (Cable) (Rope)"))
        assertEquals("Face Pull (Cable)", variationParent("Face Pull (Cable) (Seated)"))
        assertEquals("Lat Row (Cable)", variationParent("Lat Row (Cable) (Single Arm) (Kneeling)"))
    }

    @Test fun aNameWithOnlyItsEquipmentOrNoneIsItsOwnParent() {
        for (name in listOf("Lat Pulldown (Cable)", "Pull Up (Assisted)", "Pull Up (Weighted)", "Walking (Treadmill)", "Pull Up", "Bench Press (Barbell)"))
            assertEquals(name, variationParent(name))
    }

    @Test fun aFirstBracketThatIsNoEquipmentMakesAVariationOfTheBareExercise() {
        assertEquals("Pull Up", variationParent("Pull Up (Neutral Grip)"))
        assertEquals("Hanging Leg Raise", variationParent("Hanging Leg Raise (Weird Bracket)"))
    }

    @Test fun majorEquipmentChangesStayApart() {
        assertTrue(variationParent("Bench Press (Barbell)") != variationParent("Bench Press (Dumbbell)"))
        assertTrue(variationParent("Front Raise (Dumbbell) (Supinated)") != variationParent("Front Raise (Cable)"))
    }

    @Test fun labelsStackOnAVariationTheParentAlreadyGets() {
        assertEquals("Lat Pulldown (Cable) (Neutral Grip)", variationBase("Lat Pulldown (Cable) (Neutral Grip) (Shoulder Width)"))
        assertEquals("Lat Pulldown (Cable)", variationBase("Lat Pulldown (Cable) (Shoulder Width)"))
        assertNull(variationBase("Lat Pulldown (Cable) (Wide Grip) (Wide Grip)"))
        assertNull(variationBase("Lat Pulldown (Cable) (Neutral Grip) (Kneeling)"))
        assertNull(variationBase("Lat Pulldown (Cable) (Wide Grip) (Close Grip)"))
    }

    @Test fun facePullsGetSeated() {
        assertEquals("Face Pull (Cable)", variationBase("Face Pull (Cable) (Seated)"))
    }

    @Test fun stackedAndTypedVariationsTrainWhatTheirParentTrains() {
        val parent = assertNotNull(suggest("Lat Pulldown (Cable)"))
        val stacked = assertNotNull(suggest("Lat Pulldown (Cable) (Neutral Grip) (Shoulder Width)"))
        assertEquals(parent.muscles, stacked.muscles)
        val typed = assertNotNull(suggest("Lat Pulldown (Cable) (Someone's Own Grip)"))
        assertEquals(parent.muscles, typed.muscles)
    }
}
