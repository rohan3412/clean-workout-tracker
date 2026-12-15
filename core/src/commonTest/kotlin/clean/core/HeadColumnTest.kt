package clean.core

import clean.core.Head.*
import clean.core.Muscle.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The heads column of the library table, and which heads an exercise gets (`headsOf`). */
class HeadColumnTest {
    private fun table(vararg lines: String) = parseLibraryTable(lines.joinToString("\n")).associateBy { it.name }

    @Test
    fun `every code names a distinct head and every head has a code`() {
        assertEquals(HEAD_CODES.size, HEAD_CODES.values.toSet().size)
        assertEquals(Head.entries.toSet(), HEAD_CODES.values.toSet())
        assertTrue(HEAD_CODES.keys.all { it.length == 2 && it == it.uppercase() })
    }

    @Test
    fun `codes carry their level and a variant can have its own list`() {
        val made = table("Calf Raise: Machine, Seated, Bodyweight | CV | | | GA ~SO; Seated: SO ~GA; Bodyweight: GA")
        assertEquals(mapOf(GASTROCNEMIUS to 1.0, SOLEUS to MINOR_SHARE), made.getValue("Calf Raise (Machine)").muscles.heads)
        assertEquals(mapOf(SOLEUS to 1.0, GASTROCNEMIUS to MINOR_SHARE), made.getValue("Calf Raise (Seated)").muscles.heads)
        assertEquals(mapOf(GASTROCNEMIUS to 1.0), made.getValue("Calf Raise (Bodyweight)").muscles.heads)
        val levels = table("Press: - | CH | SH | | MC +UC ~LC").getValue("Press").muscles.heads
        assertEquals(mapOf(MID_CHEST to 1.0, UPPER_CHEST to SECONDARY_SHARE, LOWER_CHEST to MINOR_SHARE), levels)
        // The groups themselves are as without the column.
        assertEquals(MuscleUse(setOf(CHEST), setOf(SHOULDERS)), table("Press: - | CH | SH").getValue("Press").muscles)
        assertEquals(MuscleUse(setOf(CHEST), setOf(SHOULDERS)), table("Press: - | CH | SH | | MC").getValue("Press").muscles.copy(heads = emptyMap()))
    }

    @Test
    fun `a head whose group is not main or supporting is dropped`() {
        // Shoulders only minor and triceps not at all: only the chest head stays.
        val made = table("Press: - | CH | ~SH | | MC FD TL ~UT").getValue("Press").muscles
        assertEquals(mapOf(MID_CHEST to 1.0), made.heads)
        val supporting = table("Press: - | CH | SH | | MC FD TL").getValue("Press").muscles
        assertEquals(mapOf(MID_CHEST to 1.0, FRONT_DELT to 1.0), supporting.heads)
    }

    @Test
    fun `the worked examples in the library`() {
        fun heads(name: String) = (libraryExercise(name) ?: error(name)).muscles.heads
        assertEquals(mapOf(GASTROCNEMIUS to 1.0, SOLEUS to SECONDARY_SHARE), heads("Standing Calf Raise (Machine)"))
        assertEquals(mapOf(SOLEUS to 1.0, GASTROCNEMIUS to MINOR_SHARE), heads("Seated Calf Raise (Machine)"))
        assertEquals(mapOf(SIDE_DELT to 1.0, FRONT_DELT to MINOR_SHARE), heads("Lateral Raise (Dumbbell)"))
    }

    @Test
    fun `squat bench and curl lines name their heads - and a line without the column names none`() {
        val squat = libraryExercise("Squat (Barbell)")!!.muscles.heads
        assertEquals(1.0, squat.getValue(VASTUS_LATERALIS))
        // Audit 2026-12-14: the hamstrings do little in a squat (minor), the adductor magnus more (supporting).
        assertEquals(MINOR_SHARE, squat.getValue(BICEPS_FEMORIS))
        assertEquals(SECONDARY_SHARE, squat.getValue(ADDUCTOR_MAGNUS))
        assertTrue(squat.keys.all { it.group in setOf(QUADS, GLUTES, HAMSTRINGS, ADDUCTORS) })
        val bench = libraryExercise("Bench Press (Barbell)")!!.muscles.heads
        assertEquals(1.0, bench.getValue(MID_CHEST))
        assertEquals(SECONDARY_SHARE, bench.getValue(UPPER_CHEST))
        assertEquals(mapOf(BICEPS_LONG to 1.0, BICEPS_SHORT to SECONDARY_SHARE), libraryExercise("Incline Curl (Dumbbell)")!!.muscles.heads)
        assertTrue(libraryExercise("Tibialis Raise (Machine)")!!.muscles.heads.isEmpty())
    }

    @Test
    fun `detailed parts list a group's heads and none for one-part groups`() {
        assertEquals(listOf(UPPER_CHEST, LOWER_CHEST, MID_CHEST), detailedParts(CHEST))
        assertEquals(listOf(UPPER_LATS, LOWER_LATS), detailedParts(LATS))
        assertEquals(listOf(RHOMBOIDS, TERES_MAJOR), detailedParts(UPPER_BACK))
        assertEquals(listOf(ADDUCTOR_MAGNUS, SHORT_ADDUCTORS), detailedParts(ADDUCTORS))
        for (m in listOf(NECK, ROTATOR_CUFF, SERRATUS, OBLIQUES, LOWER_BACK, HIP_FLEXORS, TIBIALIS)) assertTrue(detailedParts(m).isEmpty(), m.name)
        for (m in Muscle.entries) assertTrue(detailedParts(m).let { it.isEmpty() || it.size > 1 }, m.name)
    }

    @Test
    fun `precedence is stored heads - then the library line - then the name rules`() {
        val library = libraryExercise("Incline Curl (Dumbbell)")!!.muscles
        val groups = library.copy(heads = emptyMap())
        // The suggestion carries groups only, so it is never mistaken for stored heads.
        assertTrue(suggest("Incline Curl (Dumbbell)")!!.muscles.heads.isEmpty())
        // Library line beats the rules: the rules say BICEPS_LONG alone.
        assertEquals(mapOf(BICEPS_LONG to 1.0), headsFor("Incline Curl (Dumbbell)", groups))
        assertEquals(library.heads, headsOf("Incline Curl (Dumbbell)", groups))
        // Stored heads beat both.
        val own = groups.copy(heads = mapOf(BRACHIALIS to 1.0))
        assertEquals(own.heads, headsOf("Incline Curl (Dumbbell)", own))
        // Groups the user changed: the library's heads no longer apply; the rules do (and are filtered to the groups).
        val changed = MuscleUse(setOf(BICEPS), setOf(FOREARMS))
        assertEquals(headsFor("Incline Curl (Dumbbell)", changed), headsOf("Incline Curl (Dumbbell)", changed))
        assertEquals(mapOf(BICEPS_LONG to 1.0), headsOf("Incline Curl (Dumbbell)", changed))
        // Not in the library: the rules.
        val calf = MuscleUse(setOf(CALVES))
        assertEquals(mapOf(SOLEUS to 1.0, GASTROCNEMIUS to MINOR_SHARE), headsOf("My Seated Calf Raise", calf))
        val lat = libraryExercise("Lateral Raise (Cable)")!!.muscles
        assertEquals(lat.heads, headsOf("Lateral Raise (Cable)", lat.copy(heads = emptyMap())))
        val hammer = libraryExercise("Hammer Curl (Dumbbell)")!!.muscles
        assertEquals(mapOf(BRACHIALIS to 1.0), headsFor("Hammer Curl (Dumbbell)", hammer))
        assertEquals(hammer.heads, headsOf("Hammer Curl (Dumbbell)", hammer.copy(heads = emptyMap())))
        assertTrue(hammer.heads.size > 1)
        // A rule-made variation of a library exercise keeps the rules (seated calf raise is soleus work).
        val standing = libraryExercise("Standing Calf Raise (Machine)")!!.muscles.copy(heads = emptyMap())
        assertEquals(mapOf(SOLEUS to 1.0, GASTROCNEMIUS to MINOR_SHARE), headsOf("Standing Calf Raise (Machine) (Seated)", standing))
    }

    @Test
    fun `every group with parts that a library exercise trains has a head - and a main group has a main or supporting one`() {
        var lines = 0
        for (e in LIBRARY) {
            val use = e.muscles
            val parted = (use.primary + use.secondary).filter { detailedParts(it).isNotEmpty() }
            if (parted.isEmpty()) { assertTrue(use.heads.isEmpty(), "${e.name} names heads of a group it has no parts of"); continue }
            lines++
            for (head in use.heads.keys) assertTrue(head.group in use.primary || head.group in use.secondary, "${e.name}: $head")
            for (group in parted) {
                val named = use.heads.filterKeys { it.group == group }
                assertTrue(named.isNotEmpty(), "${e.name}: no head of $group")
                if (group in use.primary) assertTrue(named.values.any { it >= SECONDARY_SHARE }, "${e.name}: $group has no main or supporting head")
                if (group in use.primary) assertTrue(named.values.any { it == 1.0 }, "${e.name}: $group has no main head")
            }
        }
        println("$lines library exercises train a group with parts")
        assertTrue(lines > 1500)
    }

    @Test
    fun `variants of a line carry their own heads`() {
        fun heads(name: String) = (libraryExercise(name) ?: error(name)).muscles.heads
        // Chest: the angle of the bench.
        assertEquals(1.0, heads("Incline Bench Press (Barbell)").getValue(UPPER_CHEST))
        assertTrue(MID_CHEST !in heads("Incline Bench Press (Barbell)") || heads("Incline Bench Press (Barbell)").getValue(MID_CHEST) < 1.0)
        assertEquals(1.0, heads("Decline Bench Press (Barbell)").getValue(LOWER_CHEST))
        assertEquals(1.0, heads("Bench Press (Barbell)").getValue(MID_CHEST))
        // Lats: grip width and direction on a pull up and a pulldown.
        assertEquals(1.0, heads("Pull Up (Wide Grip)").getValue(UPPER_LATS))
        assertTrue(heads("Pull Up (Wide Grip)").getValue(LOWER_LATS) < 1.0)
        assertEquals(1.0, heads("Pull Up (Neutral Grip)").getValue(LOWER_LATS))
        assertEquals(1.0, heads("Pull Up").getValue(UPPER_LATS))
        assertEquals(1.0, heads("Lat Pulldown (Cable) (Wide Grip)").getValue(UPPER_LATS))
        assertEquals(1.0, heads("Lat Pulldown (Cable) (Close Grip)").getValue(LOWER_LATS))
        // Triceps: the arm overhead is the long head; a pushdown is the lateral head.
        assertEquals(1.0, heads("Overhead Triceps Extension (Cable)").getValue(TRICEPS_LONG))
        assertEquals(1.0, heads("Triceps Pushdown (Cable) (Rope)").getValue(TRICEPS_LATERAL))
        // Biceps: the shoulder behind the body is the long head; hammer and reverse grips are the brachialis; a machine or preacher curl is no different (audit 2026-12-14).
        assertEquals(1.0, heads("Incline Curl (Dumbbell)").getValue(BICEPS_LONG))
        assertEquals(1.0, heads("Hammer Curl (Dumbbell)").getValue(BRACHIALIS))
        assertEquals(1.0, heads("Bicep Curl (Machine)").getValue(BICEPS_SHORT))
        assertEquals(1.0, heads("Bicep Curl (Dumbbell)").getValue(BICEPS_LONG))
        // Hips and legs: hinge versus knee-dominant, sumo versus conventional.
        assertEquals(setOf(BICEPS_FEMORIS, INNER_HAMSTRINGS), heads("Romanian Deadlift (Barbell)").filterValues { it == 1.0 }.keys.filter { it.group == HAMSTRINGS }.toSet())
        assertEquals(1.0, heads("Sumo Deadlift (Barbell)").getValue(INNER_HAMSTRINGS))
        assertEquals(1.0, heads("Sumo Deadlift (Barbell)").getValue(ADDUCTOR_MAGNUS))
        assertEquals(1.0, heads("Deadlift (Barbell)").getValue(INNER_HAMSTRINGS))
        assertEquals(1.0, heads("Leg Extension (Machine)").getValue(RECTUS_FEMORIS))
        assertEquals(1.0, heads("Squat (Barbell) (Wide Stance)").getValue(ADDUCTOR_MAGNUS))
        assertEquals(1.0, heads("Hip Thrust (Barbell)").getValue(GLUTEUS_MAXIMUS))
        assertEquals(1.0, heads("Hip Abductor (Machine)").getValue(GLUTEUS_MEDIUS))
        // Calves: seated is the soleus, standing the gastrocnemius.
        assertEquals(1.0, heads("Seated Calf Raise (Machine)").getValue(SOLEUS))
        assertEquals(1.0, heads("Donkey Calf Raise (Machine)").getValue(GASTROCNEMIUS))
        // A push up is the other way round to a press: hands raised loads the lower chest, feet raised the upper.
        assertEquals(1.0, heads("Incline Push Up").getValue(LOWER_CHEST))
        assertEquals(1.0, heads("Decline Push Up").getValue(UPPER_CHEST))
    }

    @Test
    fun `a variation of a library exercise inherits its line - unless a name rule fits`() {
        fun library(name: String) = (libraryExercise(name) ?: error(name)).muscles
        // The user's own variations of a line: the line's heads, with the right variant's list.
        for (name in listOf("Squat (Barbell)", "Pull Up (Wide Grip)", "Seated Calf Raise (Machine)", "Bench Press (Barbell)", "Romanian Deadlift (Barbell)")) {
            val own = library(name)
            val groups = own.copy(heads = emptyMap())
            assertTrue(own.heads.isNotEmpty(), name)
            assertEquals(own.heads, headsOf("$name (Tempo)", groups), name)
            assertEquals(own.heads, headsOf("$name (Tempo) (Slow)", groups), name)
        }
        // The rule-made label of the library (`Squat (Barbell) (Pause)` is on its own line; `Heels Elevated` is made by rule).
        val squat = library("Squat (Barbell)").copy(heads = emptyMap())
        assertEquals(library("Squat (Barbell)").heads, headsOf("Squat (Barbell) (Heels Elevated)", squat))
        // Another name for a library exercise: its line too.
        val rdl = library("Romanian Deadlift (Barbell)")
        assertEquals(rdl.heads, headsOf("RDL (Barbell) (Tempo)", rdl.copy(heads = emptyMap())))
        // A name rule that fits the variation wins over the line: "(Seated)" on a standing calf raise is soleus work.
        val standing = library("Standing Calf Raise (Machine)")
        assertEquals(mapOf(GASTROCNEMIUS to 1.0, SOLEUS to SECONDARY_SHARE), standing.heads)
        assertEquals(mapOf(SOLEUS to 1.0, GASTROCNEMIUS to MINOR_SHARE), headsOf("Standing Calf Raise (Machine) (Seated)", standing.copy(heads = emptyMap())))
        val hammer = library("Hammer Curl (Dumbbell)").copy(heads = emptyMap())
        assertEquals(headsFor("Hammer Curl (Dumbbell) (Seated)", hammer), headsOf("Hammer Curl (Dumbbell) (Seated)", hammer))
        // Groups the user changed, a name that is not a variation of anything, and stored heads: none of them take the line.
        val changed = MuscleUse(setOf(QUADS), setOf(HAMSTRINGS))
        assertTrue(headsOf("Squat (Barbell) (Tempo)", changed).isEmpty())
        assertTrue(headsOf("Cable Thing (Tempo)", library("Squat (Barbell)").copy(heads = emptyMap())).isEmpty())
        val stored = library("Squat (Barbell)").copy(heads = mapOf(RECTUS_FEMORIS to 1.0))
        assertEquals(stored.heads, headsOf("Squat (Barbell) (Tempo)", stored))
    }
}
