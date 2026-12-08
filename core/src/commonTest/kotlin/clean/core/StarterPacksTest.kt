package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StarterPacksTest {
    @Test fun everyExerciseOfEveryPackIsInTheLibrary() {
        for (pack in STARTER_PACKS) for (w in pack.workouts) for (e in w.exercises) assertNotNull(libraryExercise(e), "$e (${pack.name}) is not in the library")
    }

    @Test fun packsHaveTheWorkoutsTheyPromise() {
        assertEquals(listOf("Full body", "Upper / Lower", "Push / Pull / Legs"), STARTER_PACKS.map { it.name })
        assertEquals(listOf(1, 2, 3), STARTER_PACKS.map { it.workouts.size })
        for (pack in STARTER_PACKS) assertEquals(pack.workouts.map { it.name }.distinct().size, pack.workouts.size, "a workout name repeats in ${pack.name}")
    }

    @Test fun aWorkoutBecomesThreeNormalSetsPerExercise() {
        val blocks = STARTER_PACKS[0].workouts[0].starterBlocks()
        assertTrue(blocks.all { it.sets == List(STARTER_SETS) { SetType.NORMAL } && it.targets.isEmpty() })
        assertEquals(STARTER_PACKS[0].workouts[0].exercises, blocks.map { it.exercise })
    }
}
