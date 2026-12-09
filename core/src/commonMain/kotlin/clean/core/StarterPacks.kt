package clean.core

/*
 * Starter templates (the user's pick, 2026-11-30): three packs a new user can start from, offered in the intro and on the empty Templates
 * sheet. A pack makes ordinary templates, which can be renamed, changed or deleted. Every exercise is one the library already has.
 */

/** One workout of a pack: its name and its exercises, each as three working sets. */
data class StarterWorkout(val name: String, val exercises: List<String>)

/** A split to start from. [folder] is the folder its templates go in, empty for a pack of one workout. */
data class StarterPack(val key: String, val name: String, val blurb: String, val folder: String, val workouts: List<StarterWorkout>)

/** How many working sets each exercise of a pack starts with. */
const val STARTER_SETS = 3

val STARTER_PACKS: List<StarterPack> = listOf(
    StarterPack(
        "full-body", "Full body", "3 days a week · one workout, repeated", "",
        listOf(StarterWorkout("Full body", listOf("Squat (Barbell)", "Bench Press (Barbell)", "Bent Over Row (Barbell)", "Overhead Press (Barbell)", "Romanian Deadlift (Barbell)", "Plank"))),
    ),
    StarterPack(
        "upper-lower", "Upper / Lower", "4 days a week · two workouts, twice", "Upper / Lower",
        listOf(
            StarterWorkout("Upper", listOf("Bench Press (Barbell)", "Bent Over Row (Barbell)", "Overhead Press (Barbell)", "Pull Up", "Bicep Curl (Dumbbell)", "Triceps Pushdown (Cable) (Rope)")),
            StarterWorkout("Lower", LOWER),
        ),
    ),
    StarterPack(
        "ppl", "Push / Pull / Legs", "3 or 6 days a week · three workouts", "Push / Pull / Legs",
        listOf(
            StarterWorkout("Push", listOf("Bench Press (Barbell)", "Overhead Press (Barbell)", "Incline Bench Press (Dumbbell)", "Lateral Raise (Dumbbell)", "Triceps Pushdown (Cable) (Rope)")),
            StarterWorkout("Pull", listOf("Pull Up", "Seated Row (Cable)", "Lat Pulldown (Cable)", "Face Pull (Cable)", "Bicep Curl (Dumbbell)")),
            StarterWorkout("Legs", LOWER),
        ),
    ),
)

private val LOWER get() = listOf("Squat (Barbell)", "Romanian Deadlift (Barbell)", "Leg Press (Machine)", "Lying Leg Curl (Machine)", "Standing Calf Raise (Machine)")

/** The blocks of one workout of a pack: its exercises, [STARTER_SETS] normal sets each and no values to aim for. */
fun StarterWorkout.starterBlocks(): List<TemplateBlock> = exercises.map { TemplateBlock(it, List(STARTER_SETS) { SetType.NORMAL }) }
