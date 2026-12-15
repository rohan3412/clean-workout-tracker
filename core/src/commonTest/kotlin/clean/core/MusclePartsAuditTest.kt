package clean.core

import clean.core.Head.*
import clean.core.Muscle.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The outside research audit of the muscle parts (2026-12-14, docs/muscle-parts-audit-answer.md), applied to the library. */
class MusclePartsAuditTest {
    private fun line(name: String) = libraryExercise(name) ?: error("no library exercise $name")
    private fun heads(name: String) = line(name).muscles.heads
    private fun groups(name: String) = line(name).muscles.copy(heads = emptyMap())

    @Test
    fun `a squat grows the quads - glutes and adductor magnus - and the hamstrings only a little`() {
        val squat = heads("Squat (Barbell)")
        assertEquals(setOf(VASTUS_LATERALIS, VASTUS_MEDIALIS, GLUTEUS_MAXIMUS), squat.filterValues { it == 1.0 }.keys)
        assertEquals(setOf(RECTUS_FEMORIS, ADDUCTOR_MAGNUS), squat.filterValues { it == SECONDARY_SHARE }.keys)
        assertEquals(mapOf(BICEPS_FEMORIS to MINOR_SHARE), squat.filterValues { it == MINOR_SHARE })
        assertTrue(ADDUCTORS in groups("Squat (Barbell)").secondary)
        // Front, hack and goblet squats: no medial-head lead, adductor magnus supporting.
        for (name in listOf("Front Squat (Barbell)", "Hack Squat (Barbell)", "Goblet Squat (Dumbbell)")) {
            val h = heads(name)
            assertEquals(1.0, h.getValue(VASTUS_LATERALIS), name)
            assertEquals(1.0, h.getValue(VASTUS_MEDIALIS), name)
            assertEquals(SECONDARY_SHARE, h.getValue(ADDUCTOR_MAGNUS), name)
        }
        // Wide and sumo stances keep it main.
        assertEquals(1.0, heads("Squat (Barbell) (Wide Stance)").getValue(ADDUCTOR_MAGNUS))
        assertEquals(1.0, heads("Sumo Squat (Barbell)").getValue(ADDUCTOR_MAGNUS))
    }

    @Test
    fun `a leg press is the same - and the single leg one adds the gluteus medius`() {
        val press = heads("Leg Press (Machine)")
        assertEquals(setOf(VASTUS_LATERALIS, VASTUS_MEDIALIS, GLUTEUS_MAXIMUS), press.filterValues { it == 1.0 }.keys)
        assertEquals(setOf(RECTUS_FEMORIS, ADDUCTOR_MAGNUS), press.filterValues { it == SECONDARY_SHARE }.keys)
        assertEquals(MINOR_SHARE, press.getValue(BICEPS_FEMORIS))
        assertEquals(SECONDARY_SHARE, heads("Leg Press (Single Leg)").getValue(GLUTEUS_MEDIUS))
        assertEquals(MINOR_SHARE, heads("Leg Press (Single Leg)").getValue(BICEPS_FEMORIS))
    }

    @Test
    fun `every overhead press is front delt first - with the side delt in support`() {
        for (name in listOf("Overhead Press (Barbell)", "Strict Military Press (Barbell)", "Seated Overhead Press (Dumbbell)", "Shoulder Press (Machine)", "Arnold Press (Dumbbell)", "Z Press (Barbell)", "Seated Shoulder Press (Dumbbell)", "Standing Military Press (Smith Machine)", "Half-Kneeling Overhead Press (Dumbbell)")) {
            val h = heads(name)
            assertEquals(1.0, h.getValue(FRONT_DELT), name)
            assertEquals(SECONDARY_SHARE, h.getValue(SIDE_DELT), name)
        }
        val ohp = heads("Overhead Press (Barbell)")
        assertEquals(setOf(TRICEPS_LATERAL, TRICEPS_MEDIAL, UPPER_TRAPS, LOWER_TRAPS), ohp.filterValues { it == SECONDARY_SHARE }.keys - SIDE_DELT)
        // A lateral raise is still the side delt.
        assertEquals(1.0, heads("Lateral Raise (Dumbbell)").getValue(SIDE_DELT))
    }

    @Test
    fun `rows load the middle traps - as main on a horizontal row and in support on a lat-biased one`() {
        for (name in listOf("Seated Row (Cable)", "Bent Over Row (Barbell)", "Pendlay Row (Barbell)", "T Bar Row", "Chest Supported Row (Dumbbell)", "Seal Row (Barbell)", "Inverted Row (Bodyweight)", "Gorilla Row (Kettlebell)")) {
            assertEquals(1.0, heads(name).getValue(MIDDLE_TRAPS), name)
            assertEquals(1.0, heads(name).getValue(RHOMBOIDS), name)
            assertTrue(TRAPS in groups(name).primary, name)
        }
        for (name in listOf("Single Arm Row (Cable)", "Bent Over Row (Barbell) (Underhand)", "Meadows Row")) {
            assertEquals(SECONDARY_SHARE, heads(name).getValue(MIDDLE_TRAPS), name)
            assertTrue(TRAPS in groups(name).secondary, name)
        }
        // The teres major supports every pull and row; it is never main.
        assertTrue(LIBRARY.none { it.muscles.heads[TERES_MAJOR] == 1.0 }, LIBRARY.filter { it.muscles.heads[TERES_MAJOR] == 1.0 }.joinToString { it.name })
        assertEquals(SECONDARY_SHARE, heads("Seated Row (Cable) (Underhand)").getValue(TERES_MAJOR))
        assertEquals(SECONDARY_SHARE, heads("Pull Up (Wide Grip)").getValue(TERES_MAJOR))
    }

    @Test
    fun `openGym rows - squats and presses that missed the lats or demoted the quads`() {
        // A row with the upper back alone now has the lats, and the middle traps.
        val row = line("Low Seated Row (Cable)").muscles
        assertEquals(setOf(UPPER_BACK, LATS, TRAPS), row.primary)
        assertEquals(1.0, row.heads.getValue(LOWER_LATS))
        assertEquals(SECONDARY_SHARE, row.heads.getValue(UPPER_LATS))
        assertEquals(1.0, row.heads.getValue(MIDDLE_TRAPS))
        // A high or wide row leads with the upper lats.
        assertEquals(1.0, heads("High Row (Machine)").getValue(UPPER_LATS))
        assertEquals(SECONDARY_SHARE, heads("High Row (Machine)").getValue(LOWER_LATS))
        // A lat-biased row keeps the middle traps in support.
        assertEquals(SECONDARY_SHARE, heads("One Arm Row (Kettlebell)").getValue(MIDDLE_TRAPS))
        for (name in listOf("Full Squat (Barbell)", "High Bar Squat (Barbell)", "Low Bar Squat (Barbell)", "Hack Squat (Smith Machine)", "Leg Press (Smith Machine)", "Pistol Squat (Kettlebell)", "Sumo Squat (Smith Machine)")) {
            val use = line(name).muscles
            assertTrue(QUADS in use.primary, name)
            assertEquals(1.0, use.heads.getValue(VASTUS_LATERALIS), name)
            assertEquals(1.0, use.heads.getValue(VASTUS_MEDIALIS), name)
            assertEquals(SECONDARY_SHARE, use.heads.getValue(RECTUS_FEMORIS), name)
        }
        assertEquals(1.0, heads("Sumo Squat (Smith Machine)").getValue(ADDUCTOR_MAGNUS))
        // The openGym Farmers Walk was a quad exercise.
        val walk = line("Farmers Walk (Dumbbell)").muscles
        assertEquals(setOf(FOREARMS, TRAPS), walk.primary)
        assertEquals(setOf(FOREARM_FLEXORS, UPPER_TRAPS), walk.heads.filterValues { it == 1.0 }.keys)
        assertEquals(setOf(FOREARM_EXTENSORS, MIDDLE_TRAPS), walk.heads.filterValues { it == SECONDARY_SHARE }.keys)
    }

    @Test
    fun `curls name both biceps heads whatever the grip or the bench - and a reverse curl is the brachioradialis`() {
        val both = mapOf(BICEPS_LONG to 1.0, BICEPS_SHORT to 1.0, BRACHIALIS to SECONDARY_SHARE)
        for (name in listOf("Preacher Curl (EZ Bar)", "Spider Curl (Dumbbell)", "Concentration Curl (Dumbbell)", "Bicep Curl (Machine)", "Bicep Curl (Barbell) (Wide Grip)", "Bicep Curl (Barbell) (Close Grip)", "Alternate Preacher Curl (Dumbbell)")) {
            assertEquals(both, heads(name), name)
        }
        // The rule that gave a preacher curl the short head is gone, so a user's own name gets none from it.
        assertTrue(headsFor("Cable Preacher Curl", MuscleUse(setOf(BICEPS))).isEmpty())
        // The shoulder behind the body is still the long head.
        assertEquals(1.0, heads("Incline Curl (Dumbbell)").getValue(BICEPS_LONG))
        // Reverse curls: brachioradialis and brachialis main, forearm extensors and long head in support.
        for (name in listOf("Reverse Curl (Barbell)", "Reverse Preacher Curl (Barbell)", "Standing Reverse Curl (Dumbbell)")) {
            val h = heads(name)
            assertEquals(setOf(BRACHIORADIALIS, BRACHIALIS), h.filterValues { it == 1.0 }.keys, name)
            assertEquals(setOf(FOREARM_EXTENSORS, BICEPS_LONG), h.filterValues { it == SECONDARY_SHARE }.keys, name)
        }
        assertEquals(setOf(BRACHIORADIALIS, BRACHIALIS), headsFor("Reverse Curl (Barbell)", MuscleUse(setOf(FOREARMS, BICEPS))).filterValues { it == 1.0 }.keys)
        // A neutral wrist curl is the forearm, not the biceps.
        val neutral = line("Seated Neutral Wrist Curl (Dumbbell)").muscles
        assertEquals(setOf(FOREARMS), neutral.primary)
        assertTrue(neutral.secondary.isEmpty() && BICEPS !in neutral.minor)
        assertEquals(setOf(FOREARM_FLEXORS, FOREARM_EXTENSORS, BRACHIORADIALIS), neutral.heads.keys)
    }

    @Test
    fun `triceps heads follow the audit`() {
        val reverse = heads("Triceps Pushdown (Cable) (Reverse Grip)")
        assertEquals(setOf(TRICEPS_LATERAL, TRICEPS_MEDIAL), reverse.filterValues { it == 1.0 }.keys)
        assertEquals(SECONDARY_SHARE, reverse.getValue(TRICEPS_LONG))
        assertEquals(mapOf(TRICEPS_LONG to 1.0, TRICEPS_LATERAL to SECONDARY_SHARE, TRICEPS_MEDIAL to SECONDARY_SHARE), heads("Skullcrusher (Barbell)"))
        assertEquals(mapOf(TRICEPS_LONG to 1.0, TRICEPS_LATERAL to 1.0, TRICEPS_MEDIAL to SECONDARY_SHARE), heads("Triceps Kickback (Dumbbell)"))
        // The name rules say the same for a user's own exercise.
        val triceps = MuscleUse(setOf(TRICEPS))
        assertEquals(heads("Skullcrusher (Barbell)"), headsFor("My Skullcrusher", triceps))
        assertEquals(heads("Triceps Kickback (Dumbbell)"), headsFor("My Triceps Kickback", triceps))
    }

    @Test
    fun `a calf raise on a seated leg press is straight-legged - and a calf raise strips hip and knee muscles`() {
        assertEquals(mapOf(GASTROCNEMIUS to 1.0, SOLEUS to SECONDARY_SHARE), heads("Calf Press on Seated Leg Press"))
        assertEquals(mapOf(GASTROCNEMIUS to 1.0, SOLEUS to SECONDARY_SHARE), heads("Standing Calf Raise (Machine)"))
        assertEquals(mapOf(GASTROCNEMIUS to 1.0, SOLEUS to SECONDARY_SHARE), headsFor("My Calf Raise", MuscleUse(setOf(CALVES))))
        // Seated (bent-knee) raises stay soleus work.
        assertEquals(1.0, heads("Seated Calf Raise (Machine)").getValue(SOLEUS))
        // The openGym calf raises that listed hamstrings, glutes or quads credit the calves alone.
        for (e in LIBRARY.filter { "Calf" in it.name && "Stretch" !in it.name && "Roll" !in it.name && it.muscles.primary == setOf(CALVES) }) {
            assertTrue(e.muscles.secondary.none { it in setOf(HAMSTRINGS, GLUTES, QUADS) }, e.name)
            assertTrue(e.muscles.heads.keys.all { it.group == CALVES }, e.name)
        }
        assertEquals(setOf(CALVES), line("Hack Calf Raise (Machine)").muscles.let { it.primary + it.secondary })
    }

    @Test
    fun `plank - dead bug - ab wheel and dragon flag load both parts of the abs equally`() {
        for (name in listOf("Plank", "Dead Bug", "Ab Wheel", "Dragon Flag", "Front Plank (Weighted)", "Dead Bug (Stability Ball)")) {
            assertEquals(1.0, heads(name).getValue(UPPER_ABS), name)
            assertEquals(1.0, heads(name).getValue(LOWER_ABS), name)
        }
        // A sumo deadlift: adductor magnus as a hip extensor, the inner hamstrings not downgraded.
        val sumo = heads("Sumo Deadlift (Barbell)")
        assertEquals(setOf(GLUTEUS_MAXIMUS, BICEPS_FEMORIS, INNER_HAMSTRINGS, ADDUCTOR_MAGNUS), sumo.filterValues { it == 1.0 }.keys)
        assertEquals(setOf(VASTUS_LATERALIS, VASTUS_MEDIALIS), sumo.filterValues { it == SECONDARY_SHARE }.keys)
    }

    @Test
    fun `stretches - mobility holds and foam rolling log but credit no muscles - like cardio`() {
        val none = listOf("Standing Hamstring Stretch", "Calf Stretch", "Child's Pose", "Pigeon Pose", "Pigeon Pose (GHD)", "Glutes (Foam Roller)", "IT Band (Foam Roller)", "Quad Roll", "Neck Side Stretch", "Cat and Cow", "Butterfly Yoga Pose", "Upward Facing Dog")
        for (name in none) {
            val e = line(name)
            assertTrue(e.muscles.isEmpty && e.muscles.heads.isEmpty(), name)
            assertTrue(e.loadType != LoadType.CARDIO || name == "Stretching", name)
            assertTrue(creditsNoMuscles(name), name)
            assertTrue(headsOf(name, e.muscles).isEmpty(), name)
            assertEquals(MuscleUse(), suggest(name)?.muscles, name)
        }
        assertEquals(LoadType.TIMED, line("Standing Hamstring Stretch").loadType)
        assertEquals(LoadType.TIMED, line("Glutes (Foam Roller)").loadType)
        assertTrue(creditsNoMuscles("Running"))
        // Another name for one, and a thing that does train muscles.
        assertTrue(creditsNoMuscles("Shoulder stretch (right)"))
        assertTrue(!creditsNoMuscles("Squat (Barbell)"))
        assertTrue(!creditsNoMuscles("A Made Up Exercise"))
        // Sets of one add nothing to any muscle or head.
        val log = listOf(buildWorkouts(rowsFor(1, "2025-03-01 10:00:00", "w", 60, listOf(NewBlock("Standing Hamstring Stretch", listOf(NewSet(SetType.NORMAL, 0.0, null, seconds = 60.0))))))[0])
        val use = { name: String -> line(name).muscles }
        assertTrue(muscleSets(log, null, use).isEmpty())
        assertTrue(headSets(log, null, use).isEmpty())
        // The stretch lines that stayed (a hold that trains) still do.
        assertNull(line("Plank").muscles.takeIf { it.isEmpty })
        assertTrue(!line("Deep Squat Hold").muscles.isEmpty)
    }
}
