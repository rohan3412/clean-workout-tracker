package clean.core

/** A built-in exercise: Clean's own definition of what it trains and how its weight is logged. */
class LibraryExercise(val name: String, val muscles: MuscleUse, val loadType: LoadType)

private val CODES = mapOf(
    "TP" to Muscle.TRAPS, "SH" to Muscle.SHOULDERS, "CH" to Muscle.CHEST, "LT" to Muscle.LATS, "UB" to Muscle.UPPER_BACK,
    "BI" to Muscle.BICEPS, "TR" to Muscle.TRICEPS, "FA" to Muscle.FOREARMS, "AB" to Muscle.ABS, "OB" to Muscle.OBLIQUES,
    "LB" to Muscle.LOWER_BACK, "GL" to Muscle.GLUTES, "QD" to Muscle.QUADS, "HM" to Muscle.HAMSTRINGS, "AD" to Muscle.ADDUCTORS,
    "CV" to Muscle.CALVES, "NK" to Muscle.NECK, "SE" to Muscle.SERRATUS, "HF" to Muscle.HIP_FLEXORS, "TI" to Muscle.TIBIALIS, "RC" to Muscle.ROTATOR_CUFF,
)

/** The codes of the heads column of the table, one per [Head]. */
internal val HEAD_CODES = mapOf(
    "FD" to Head.FRONT_DELT, "SD" to Head.SIDE_DELT, "RD" to Head.REAR_DELT,
    "UC" to Head.UPPER_CHEST, "LC" to Head.LOWER_CHEST, "MC" to Head.MID_CHEST,
    "BL" to Head.BICEPS_LONG, "BS" to Head.BICEPS_SHORT, "BR" to Head.BRACHIALIS,
    "TL" to Head.TRICEPS_LONG, "TA" to Head.TRICEPS_LATERAL, "TM" to Head.TRICEPS_MEDIAL,
    "FF" to Head.FOREARM_FLEXORS, "FE" to Head.FOREARM_EXTENSORS, "BO" to Head.BRACHIORADIALIS,
    "UT" to Head.UPPER_TRAPS, "MT" to Head.MIDDLE_TRAPS, "LW" to Head.LOWER_TRAPS,
    "RH" to Head.RHOMBOIDS, "TE" to Head.TERES_MAJOR,
    "UL" to Head.UPPER_LATS, "LL" to Head.LOWER_LATS,
    "UA" to Head.UPPER_ABS, "LA" to Head.LOWER_ABS,
    "RF" to Head.RECTUS_FEMORIS, "VL" to Head.VASTUS_LATERALIS, "VM" to Head.VASTUS_MEDIALIS,
    "BF" to Head.BICEPS_FEMORIS, "IH" to Head.INNER_HAMSTRINGS,
    "GM" to Head.GLUTEUS_MAXIMUS, "GE" to Head.GLUTEUS_MEDIUS,
    "AM" to Head.ADDUCTOR_MAGNUS, "SA" to Head.SHORT_ADDUCTORS,
    "GA" to Head.GASTROCNEMIUS, "SO" to Head.SOLEUS,
)

/*
 * One line per movement: `Name: variants | main muscles | helping muscles | flags | heads`.
 * The optional heads column names the parts the movement works (HEAD_CODES): no prefix is main (a whole set), `+` supporting
 * (half a set), `~` minor (a quarter). `GA ~SO; Seated: SO ~GA` gives every variant `GA ~SO` but the variant `Seated`, which
 * gets its own list. Only heads whose group is main or supporting for the line are kept. A line with no column names none,
 * and the name rules in Heads.kt apply to it.
 * Helping muscles are supporting (they move the load: half a set each) unless marked `~`, which is
 * minor (they grip, brace or steady: a quarter of a set).
 * Each variant becomes `Name (Variant)`; `-` is the movement with no suffix. Names follow the
 * `Name (Equipment)` convention of the user's existing data so the two line up.
 * Round 57 (the user's rule: every name is `Exercise (Equipment) (Variation)`): a line written `Movement - Kind: Equipment` makes
 * `Movement (Equipment) (Kind)`, and a variant written `Equipment - Attachment` makes `(Equipment) (Attachment)`, so
 * `Lat Pulldown - Wide Grip: Cable` is `Lat Pulldown (Cable) (Wide Grip)` and `Cable - Rope` is `(Cable) (Rope)`. The names they had
 * before (Strong's, `Lat Pulldown - Wide Grip (Cable)`, `Triceps Pushdown (Cable - Rope)`) are other names for them ([LEGACY_NAMES]).
 * Flag `bw`: the logged weight is added to bodyweight. A variant called `Assisted` is always an
 * assisted lift and one called `Bodyweight` always a bodyweight lift.
 * Flag `time`: logged as seconds (plus a weight where one is held). Flag `cardio`: logged as distance and time.
 * Names were checked against the exercise lists Strong and Hevy show (the user's screen recordings,
 * 2026-10-08). Where they name the same exercise differently Strong's spelling is the name here, so an
 * import from Strong lines up with the library, and the other spelling is an alias further down.
 */
private const val TABLE = """
# Chest
Bench Press: Barbell, Dumbbell, Smith Machine, Cable, Band | CH | SH TR | | MC +UC +LC +FD +TL +TA +TM
Incline Bench Press: Barbell, Dumbbell, Smith Machine, Cable | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Decline Bench Press: Barbell, Dumbbell, Smith Machine | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Bench Press - Close Grip: Barbell, Dumbbell, Smith Machine | TR CH | SH |  | TA TL +TM MC +UC +LC +FD
Bench Press - Wide Grip: Barbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Bench Press - Reverse Grip: Barbell | CH TR | SH ~FA |  | UC +MC TA TL +TM +FD
Bench Press - Pause: Barbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Pause Bench Press: Barbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Floor Press: Barbell, Dumbbell | CH TR | SH |  | MC +UC +LC TA TL +TM +FD
Squeeze Press: Dumbbell | CH | TR |  | MC +TL +TA +TM
Chest Press: Machine, Cable, Band | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Incline Chest Press: Machine | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Decline Chest Press: Machine | CH | TR |  | LC +MC +TL +TA +TM
Iso-Lateral Chest Press: Machine | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Chest Fly: -, Dumbbell, Machine, Cable, Band, Suspension | CH | SH |  | MC +UC +FD
Incline Chest Fly: Dumbbell, Cable | CH | SH |  | UC +MC +FD
Decline Chest Fly: Dumbbell, Cable | CH | SH |  | LC +MC ~FD
Low To High Cable Fly: - | CH | SH |  | UC +MC +FD
High To Low Cable Fly: - | CH | SH |  | LC +MC +FD
Cable Crossover: - | CH | SH |  | MC +LC +FD
Pec Deck: Machine | CH | SH |  | MC +UC +FD
Push Up: -, Weighted, Knees, Band | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Incline Push Up: - | CH | SH TR ~AB | bw | LC +MC ~FD +TL +TA +TM
Decline Push Up: - | CH | SH TR ~AB | bw | UC +MC +FD +TL +TA +TM
Wide Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Diamond Push Up: - | TR CH | SH ~AB | bw | TA TL +TM MC +UC +LC +FD
Archer Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Chest Dip: -, Assisted, Weighted | CH TR | SH | bw | LC +MC TL TA +TM +FD
Pullover: Dumbbell, Barbell, Machine, Cable | LT CH | TR ~FA |  | LL +UL MC +LC +TL
Landmine Press: - | SH CH | TR ~AB |  | FD +SD UC +MC +TA +TM
# Shoulders
Overhead Press: Barbell, Dumbbell, Smith Machine, Cable, Kettlebell, Band | SH | TR TP ~AB |  | FD +SD +TA +TM +UT +LW
Strict Military Press: Barbell | SH | TR TP ~AB |  | FD +SD +TA +TM +UT +LW
Seated Overhead Press: Barbell, Dumbbell | SH | TR TP ~AB |  | FD +SD +TA +TM +UT +LW
Shoulder Press: Machine, Plate Loaded, Cable, Dumbbell | SH | TR |  | FD +SD +TA +TM
Arnold Press: Dumbbell | SH | TR |  | FD +SD +TA +TM
Push Press: -, Dumbbell | SH | TR QD ~AB |  | FD +SD +TA +TM +VL +VM
Behind The Neck Press: Barbell, Smith Machine | SH | TR TP |  | SD +FD +TL +TA +TM +UT +LW
Z Press: Barbell, Dumbbell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Pike Push Up: - | SH | TR ~AB | bw | FD +SD +TA +TM
Handstand Push Up: - | SH | TR TP ~AB | bw | FD +SD +TA +TM +UT +LW
Lateral Raise: Dumbbell, Cable, Machine, Band | SH | ~TP | | SD ~FD
Seated Lateral Raise: Dumbbell | SH | ~TP |  | SD ~FD
Lying Lateral Raise: Dumbbell | SH | ~TP |  | SD ~FD
Front Raise: Dumbbell, Cable, Barbell, Plate, Band, Suspension | SH | ~TP |  | FD ~SD
Y Raise: Dumbbell, Cable | SH TP | UB |  | SD +RD LW +MT +RH
Lu Raise: Dumbbell, Plate | SH | TP |  | SD +RD +LW
Reverse Fly: Dumbbell, Cable, Machine, Band | SH UB | TP ~FA |  | RD ~SD RH +MT
Rear Delt Row: Barbell, Dumbbell, Cable | SH UB | BI ~FA |  | RD ~SD RH +BR +BL
Face Pull: Cable, Band | SH UB | TP ~FA |  | RD ~SD RH +MT +LW
Upright Row: Barbell, Dumbbell, Cable, Kettlebell, EZ Bar | SH TP | BI |  | SD +FD UT +BR +BL
Shrug: Barbell, Dumbbell, Smith Machine, Machine, Cable, Trap Bar | TP | ~FA |  | UT
Shoulder External Rotation: Cable, Dumbbell, Band | RC | SH |  | +RD
Seated Shoulder External Rotation: Dumbbell | RC | SH |  | +RD
Shoulder Internal Rotation: Cable, Band | RC | SH |  | +FD
Cuban Press: Dumbbell | SH | TP |  | SD RD +UT +LW
Around the World: -, Kettlebell | CH SH |  |  | MC +UC +LC FD +SD
# Back
Pull Up: -, Assisted, Weighted, Band, Neutral Grip, Wide Grip, Close Grip | LT | BI UB ~FA | bw | UL LL +BR +BL +TE; Neutral Grip: LL +UL +BR +BL +TE; Wide Grip: UL +LL +BR +BL +TE; Close Grip: LL +UL +BR +BL +TE
Wide Pull Up: - | LT | BI UB ~FA | bw | UL +LL +BR +BL +TE
Kipping Pull Up: - | LT | BI SH ~FA | bw | UL +LL +BR +BL ~RD
Chin Up: -, Assisted, Weighted | LT BI | UB ~FA | bw | LL +UL BL BS +TE
Scapular Pull Up: - | TP LT | ~FA | bw | LW +MT LL
Muscle Up: - | LT CH | TR BI ~FA | bw | UL +LL LC +MC +TA +TM +BL +BS
Inverted Row: Bodyweight | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Inverted Row - Underhand: Bodyweight | LT UB BI | SH TP ~FA |  | LL +UL +TE RH +MT BL BS +RD
Lat Pulldown: Machine, Cable, Band, Single Arm | LT | BI UB ~FA |  | UL LL +BR +BL +TE
Lat Pulldown - Wide Grip: Cable | LT | BI UB ~FA |  | UL +LL +BR +BL +TE
Lat Pulldown - Close Grip: Cable | LT | BI UB ~FA |  | LL +UL +BR +BL +TE
Lat Pulldown - Neutral Grip: Cable | LT | BI UB ~FA |  | LL +UL +BR +BL +TE
Lat Pulldown - Underhand: Cable, Band | LT BI | UB ~FA |  | LL +UL BL BS +TE
Lat Pulldown - Behind The Neck: Cable | LT | BI UB ~FA |  | UL +LL +BR +BL +TE
Kneeling Pulldown: Band | LT | BI ~FA |  | UL LL +BR +BL
Straight Arm Lat Pulldown: Cable, Band | LT | TR ~FA |  | LL +UL +TL
Iso-Lateral High Row: Machine | LT UB | BI TP ~FA |  | UL +LL RH +TE +MT +BR +BL
Iso-Lateral Row: Machine | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Iso-Lateral Low Row: Machine | LT UB | BI TP ~FA |  | LL +UL +TE RH +MT +BR +BL
Seated Row: Cable, Machine, Band | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Seated Row - Neutral Grip: Cable | LT UB | BI SH TP ~FA |  | LL +UL +TE RH +MT +BR +BL +RD
Seated Row - Underhand: Cable | LT UB BI | SH TP ~FA |  | LL +UL +TE RH +MT BL BS +RD
Seated Wide-Grip Row: Cable | UB LT TP | BI SH ~FA |  | RH UL +LL MT +BR +BL +RD
Single Arm Row: Cable, Machine | LT UB | BI TP ~FA |  | LL +UL +TE RH +MT +BR +BL
Lat Row (Single Arm): Cable | LT | BI UB TP ~FA |  | LL +UL +BR +BL +TE +RH +MT
Bent Over Row: Barbell, Dumbbell, Smith Machine, Band | UB LT TP | BI ~LB ~FA ~AB |  | RH +TE LL +UL MT +BR +BL
Bent Over One Arm Row: Dumbbell | LT UB | BI TP ~FA |  | LL +UL +TE RH +MT +BR +BL
Bent Over Row - Underhand: Barbell | LT UB | BI TP ~LB ~FA ~AB |  | LL +UL +TE RH +MT +BL +BS
Incline Row: Dumbbell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Pendlay Row: Barbell | UB LT TP | BI ~LB ~FA |  | RH +TE LL +UL MT +BR +BL
T Bar Row: -, Machine | UB LT TP | BI ~LB ~FA |  | RH +TE LL +UL MT +BR +BL
Landmine Row: - | UB LT TP | BI ~LB ~FA ~AB |  | RH +TE LL +UL MT +BR +BL
Meadows Row: - | LT UB | BI TP ~FA |  | LL +UL RH +TE +MT +BR +BL
Chest Supported Row: Dumbbell, Barbell, Machine | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Seal Row: Barbell, Dumbbell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Renegade Row: Dumbbell | UB LT TP | BI ~AB ~FA |  | RH +TE LL +UL MT +BR +BL
Deadlift: Barbell, Dumbbell, Smith Machine, Kettlebell, Band | HM GL LB | TP QD ~FA ~AB |  | BF IH GM +UT +MT +VL +VM
Trap Bar Deadlift: - | HM GL LB | TP QD ~FA ~AB |  | BF IH GM +UT +MT +VL +VM
Straight Leg Deadlift: Band | HM GL | LB ~AB |  | BF IH GM
Deadlift High Pull: Barbell | TP SH | GL HM ~AB |  | UT SD +FD +GM +BF +IH
Sumo Deadlift High Pull: Barbell | TP SH | GL HM QD ~AB |  | UT SD +FD +GM +BF +VL +VM
Jump Shrug: Barbell | TP | GL QD ~CV |  | UT +GM +VL +VM
Sumo Deadlift: Barbell | GL HM AD | QD LB ~AB |  | GM BF IH AM +VL +VM
Deficit Deadlift: Barbell | HM GL LB | TP QD ~AB |  | BF IH GM +UT +MT +VL +VM
Romanian Deadlift: Barbell, Dumbbell, Smith Machine, Kettlebell, Cable | HM GL | LB ~AB |  | BF IH GM
Stiff Leg Deadlift: Barbell, Dumbbell | HM GL | LB ~AB |  | BF IH GM
Single Leg Romanian Deadlift: Dumbbell, Kettlebell, Barbell | HM GL | LB ~AB |  | BF IH GM +GE
Rack Pull: Barbell | LB TP | GL HM ~FA |  | UT MT +GM +BF +IH
Good Morning: Barbell, Smith Machine, Band | HM LB | GL ~AB |  | BF IH +GM
Back Extension: -, Weighted | LB | GL HM | bw | +GM +BF +IH
Back Extension: Machine | LB | GL HM |  | +GM +BF +IH
Back Extension - Glute Focus: -, Weighted | GL | HM LB | bw | GM +BF +IH
Reverse Hyperextension: - | GL LB | HM | bw | GM +BF +IH
Superman: - | LB | GL | bw | +GM
# Biceps and forearms
Bicep Curl: Barbell, Dumbbell, Cable, Machine, EZ Bar, Band, Kettlebell, Plate, Suspension | BI | ~FA |  | BL BS +BR
Bicep Curl - Wide Grip: Barbell | BI | ~FA |  | BL BS +BR
Bicep Curl - Close Grip: Barbell | BI | ~FA |  | BL BS +BR
Hammer Curl: Dumbbell, Cable, Machine, Band | BI FA |  |  | BR +BL BO
Cross Body Hammer Curl: Dumbbell | BI FA |  |  | BR +BL BO
Preacher Curl: Barbell, Dumbbell, Machine, EZ Bar, Cable | BI | ~FA |  | BL BS +BR
Incline Curl: Dumbbell | BI | ~FA | | BL +BS
Concentration Curl: Dumbbell, Cable | BI | ~FA |  | BL BS +BR
Spider Curl: Barbell, Dumbbell, EZ Bar | BI | ~FA |  | BL BS +BR
Drag Curl: Barbell, Dumbbell | BI | ~FA |  | BL +BS
Bayesian Curl: Cable | BI | ~FA |  | BL +BS
High Cable Curl: - | BI | ~FA |  | BS +BL
Waiter Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Zottman Curl: Dumbbell | BI FA |  |  | BL BS +BR BO +FE
Reverse Curl: Barbell, Dumbbell, EZ Bar, Cable, Band | FA BI |  |  | BO BR +FE +BL
Reverse Grip Concentration Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Seated Palms Up Wrist Curl: Dumbbell | FA |  |  | FF
Wrist Curl: Barbell, Dumbbell, Cable | FA |  |  | FF
Reverse Wrist Curl: Barbell, Dumbbell, Cable | FA |  |  | FE
Wrist Roller: - | FA |  |  | FF FE
# Triceps
Triceps Pushdown: Cable - Straight Bar, Cable - Rope, Cable - V Bar, Band | TR |  |  | TA +TM
Single Arm Triceps Pushdown: Cable | TR |  |  | TA +TM
Triceps Pushdown - Reverse Grip: Cable | TR | ~FA |  | TA TM +TL
Triceps Extension: -, Dumbbell, Cable, Barbell, Machine, EZ Bar, Band, Suspension | TR |  |  | TA TL +TM
Overhead Triceps Extension: Dumbbell, Cable, EZ Bar, Band | TR |  |  | TL +TM
Skullcrusher: Barbell, Dumbbell, EZ Bar | TR |  |  | TL +TA +TM
Triceps Kickback: Dumbbell, Band | TR |  |  | TL TA +TM
Cable Kickback: - | TR |  |  | TL TA +TM
Triceps Dip: -, Assisted, Weighted | TR CH | SH | bw | TL TA +TM LC +MC +FD
Bench Dip: - | TR | CH SH | bw | TL TA +TM +LC +FD
Seated Dip: Machine | TR | CH |  | TL TA +TM +LC
JM Press: Barbell, Smith Machine | TR | CH |  | TA +TL +TM +MC
Tate Press: Dumbbell | TR |  |  | TA +TM
# Legs
Squat: Barbell, Dumbbell, Smith Machine, Machine, Bodyweight, Band, Kettlebell, Suspension | QD GL | HM AD ~LB ~AB |  | VL VM +RF GM +AM ~BF
Squat - Wide Stance: Barbell | QD GL AD | HM ~LB ~AB |  | VL VM +RF GM AM +SA ~BF
Squat - Narrow Stance: Barbell | QD | GL HM AD ~LB ~AB |  | VL VM +RF +GM +AM ~BF
Squat - Pause: Barbell | QD GL | HM AD ~LB ~AB |  | VL VM +RF GM +AM ~BF
Front Squat: Barbell, Kettlebell, Smith Machine | QD GL | AD ~AB ~LB |  | VL VM +RF GM +AM
Goblet Squat: Dumbbell, Kettlebell | QD GL | AD ~AB |  | VL VM +RF GM +AM
Box Squat: Barbell | QD GL | HM AD ~LB ~AB |  | VL VM +RF GM +AM ~BF
Pause Squat: Barbell | QD GL | HM AD ~LB ~AB |  | VL VM +RF GM +AM ~BF
Zercher Squat: Barbell | QD GL | AD ~AB ~LB |  | VL VM +RF GM +AM
Overhead Squat: Barbell | QD GL | SH AD ~AB |  | VL VM +RF GM +FD +SD +AM
Hack Squat: -, Barbell | QD | GL AD ~AB |  | VL VM +RF +GM +AM
Pendulum Squat: Machine | QD | GL AD ~AB |  | VL VM +RF +GM +AM
Belt Squat: Machine | QD GL | AD ~AB |  | VL VM +RF GM +AM
V Squat: Machine | QD GL | AD ~AB |  | VL VM +RF GM +AM
Sissy Squat: -, Weighted | QD | ~AB | bw | RF VL VM
Pistol Squat: -, Assisted | QD GL | HM ~AB | bw | VL VM +RF GM +GE +BF
Jump Squat: - | QD GL | ~CV ~AB | bw | VL VM +RF GM
Box Jump: - | QD GL | ~CV | bw | VL VM +RF GM
Lateral Box Jump: - | QD GL | ~CV | bw | VL VM +RF GM
High Knee Skips: - | QD CV |  | bw | RF +VL GA +SO
Jumping Jack: - | CV SH |  | bw | GA +SO SD
Bulgarian Split Squat: -, Dumbbell, Barbell, Smith Machine | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Split Squat: Dumbbell, Barbell, Bodyweight | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Lunge: Barbell, Dumbbell, Bodyweight, Smith Machine, Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Reverse Lunge: Barbell, Dumbbell, Bodyweight, Smith Machine | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Walking Lunge: Barbell, Dumbbell, Bodyweight | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Side Lunge: Dumbbell, Bodyweight | QD GL AD | ~AB |  | VL VM +RF GM +GE AM +SA
Curtsy Lunge: Dumbbell, Bodyweight | GL QD | ~AB |  | GE GM VL VM +RF
Step-up: -, Dumbbell, Barbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Leg Press: -, Machine, Single Leg | QD GL | HM AD |  | VL VM +RF GM +AM ~BF; Single Leg: VL VM +RF GM +GE +AM ~BF
Leg Press - Feet High: Machine | GL HM | QD AD |  | GM BF IH +VL +VM +AM
Leg Press - Feet Low: Machine | QD | GL AD |  | VL VM +RF +GM +AM
Leg Press - Wide Stance: Machine | QD GL AD | HM |  | VL VM +RF GM AM +SA ~BF
Leg Press - Narrow Stance: Machine | QD | GL HM AD |  | VL VM +RF +GM +AM ~BF
Seated Leg Press: Machine | QD GL | HM AD |  | VL VM +RF GM +AM ~BF
Horizontal Leg Press: Machine | QD GL | HM AD |  | VL VM +RF GM +AM ~BF
Leg Extension: Machine, Single Leg | QD |  |  | RF VL VM
Lying Leg Curl: Machine | HM | ~CV |  | BF IH
Seated Leg Curl: Machine | HM | ~CV |  | BF IH
Standing Leg Curl: Machine, Cable | HM | ~CV |  | BF IH
Iso Standing Leg Curl: Plate Loaded | HM | ~CV |  | BF IH
Nordic Hamstring Curl: - | HM | GL | bw | BF IH +GM
Glute Ham Raise: - | HM GL | LB | bw | BF IH GM
Hip Thrust: Barbell, Dumbbell, Machine, Smith Machine, Bodyweight, Band | GL | HM |  | GM +BF
Single Leg Hip Thrust: Bodyweight, Dumbbell | GL | HM |  | GM +GE +BF
Glute Bridge: Barbell, Dumbbell, Bodyweight, Band | GL | HM |  | GM +BF
Single Leg Bridge: - | GL | HM | bw | GM +GE +BF
Glute Kickback: Cable, Machine, Band | GL | HM |  | GM +BF
Cable Pull Through: - | GL HM | LB |  | GM BF IH
Kettlebell Swing: - | GL HM | LB SH ~AB |  | GM BF IH +FD
Hip Abductor: Machine, Cable, Band | GL |  |  | GE +GM
Hip Adductor: Machine, Cable, Band | AD |  |  | SA AM
Donkey Kick: Bodyweight, Band | GL |  |  | GM
Fire Hydrant: Bodyweight, Band | GL |  |  | GE +GM
Clamshell: Band | GL |  |  | GE +GM
Clamshell: - | GL |  | bw | GE +GM
Frog Pump: - | GL |  | bw | GM
Frog Pump: Dumbbell | GL |  |  | GM
Standing Calf Raise: Machine, Smith Machine, Dumbbell, Barbell, Bodyweight | CV |  |  | GA +SO
Seated Calf Raise: Machine, Plate Loaded, Dumbbell, Barbell | CV | | | SO ~GA
Single Leg Standing Calf Raise: Bodyweight, Barbell, Dumbbell, Machine | CV |  |  | GA +SO
Donkey Calf Raise: Machine | CV |  |  | GA +SO
Calf Press on Leg Press: - | CV |  |  | GA +SO
Calf Press on Seated Leg Press: - | CV |  |  | GA +SO
Tibialis Raise: Machine, Band | TI |
# Core
Crunch: -, Weighted, Stability Ball | AB |  | bw | UA +LA
Cable Crunch: - | AB |  |  | UA +LA
Cross Body Crunch: - | OB AB |  | bw | UA +LA
Crunch: Machine | AB |  |  | UA +LA
Decline Crunch: -, Weighted | AB |  | bw | UA +LA
Reverse Crunch: - | AB |  | bw | LA +UA
Bicycle Crunch: - | AB OB |  | bw | UA LA
Oblique Crunch: Bodyweight, Machine | OB | AB |  | +UA
Oblique Crunch: - | OB | AB | bw | +UA
Sit Up: -, Weighted, Decline | AB |  | bw | UA +LA
Jackknife Sit Up: - | AB |  | bw | UA LA
V Up: - | AB |  | bw | UA LA
Hanging Knee Raise: - | AB | HF | bw | LA +UA
Hanging Leg Raise: - | AB | HF | bw | LA +UA
Knee Raise: Captain's Chair | AB | HF | bw | LA +UA
Leg Raise: Captain's Chair | AB | HF | bw | LA +UA
Flat Leg Raise: - | AB | HF | bw | LA +UA
Flat Knee Raise: - | AB | HF | bw | LA +UA
Knees to Elbows: - | AB | LT HF | bw | LA +UA +LL
Toes To Bar: - | AB | LT HF | bw | LA +UA +LL
Flutter Kick: - | AB |  | bw | LA +UA
Mountain Climber: - | AB | SH | bw | LA +UA +FD
Heel Touch: - | OB | AB | bw | +UA
Dead Bug: - | AB |  | bw | UA LA
Bird Dog: - | LB AB | GL | bw | UA +LA +GM
Dragon Flag: - | AB |  | bw | UA LA
Ab Wheel: - | AB | LT SH | bw | UA LA +LL +FD
Ab Coaster: Machine | AB |  |  | UA +LA
Russian Twist: -, Weighted | OB | AB | bw | +UA
Side Bend: Dumbbell, Cable, Band | OB |
Cable Twist: -, Down to up, Up to down | OB | AB |  | +UA
Wood Chop: Cable, Band, Dumbbell | OB | AB SH |  | +UA +FD
Pallof Press: -, Cable, Band | OB | AB |  | +UA
Torso Rotation: Machine | OB |
# Olympic and whole body
Clean: Barbell, Kettlebell | QD GL HM | TP SH LB ~AB |  | VL VM +RF GM BF IH +UT +FD
Power Clean: - | QD GL HM | TP SH LB ~AB |  | VL VM +RF GM BF IH +UT +FD
Hang Clean: Barbell | GL HM | TP SH QD ~AB |  | GM BF IH +UT +FD +VL +VM
Clean and Jerk: Barbell | QD GL SH | TP TR HM ~AB |  | VL VM +RF GM FD +SD +UT +LW +TA +TM +BF +IH
Press Under: Barbell | SH QD | TR |  | FD +SD VL VM +RF +TL +TA +TM
Clean Pull: Barbell | HM GL | TP LB ~AB |  | BF IH GM +UT
Snatch: Barbell, Dumbbell, Kettlebell | QD GL SH | TP HM ~LB ~AB |  | VL VM +RF GM FD +SD +UT +BF +IH
Power Snatch: Barbell | QD GL SH | TP ~LB ~AB |  | VL VM +RF GM FD +SD +UT
Hang Snatch: Barbell | GL HM SH | TP QD ~AB |  | GM BF IH FD +SD +UT +VL +VM
Snatch Pull: Barbell | HM GL | TP LB ~AB |  | BF IH GM +UT
Push Jerk: Barbell | SH QD | TR ~AB |  | FD +SD VL VM +RF +TA +TM
Split Jerk: Barbell | SH QD | TR GL ~AB |  | FD +SD VL VM +RF +TA +TM +GM
Thruster: Barbell, Dumbbell, Kettlebell | QD SH | GL TR ~AB |  | VL VM +RF FD +SD +GM +TA +TM
Wall Ball: - | QD SH | GL |  | VL VM +RF FD SD +GM
Devil Press: Dumbbell | SH QD CH | GL TR |  | FD +SD VL VM +RF MC +UC +LC +GM +TL +TA +TM
Man Maker: Dumbbell | SH CH QD | UB TR |  | FD +SD MC +UC +LC VL VM +RF +RH +TA +TM
Kettlebell Turkish Get Up: - | SH AB | GL QD |  | FD SD UA +LA +GM +VL +VM
Turkish Get Up: Dumbbell | SH AB | GL QD |  | FD SD UA +LA +GM +VL +VM
Squat Row: Band | QD UB | GL BI ~FA ~AB |  | VL VM +RF RH +TE +GM +BR +BL
Ball Slams: - | AB SH | LT |  | UA +LA FD SD +LL
Burpee: - | QD CH | SH ~AB | bw | VL VM +RF MC +FD
# More, found in other apps' lists
21s Bicep Curl: - | BI | ~FA |  | BL BS +BR
Ab Scissors: - | AB |  | bw | LA +UA
Band Pull Apart: - | SH UB | TP ~FA |  | RD ~SD RH +MT
Behind the Back Wrist Curl: Barbell | FA |  |  | FF
Bicycle Crunch Raised Legs: - | AB OB |  | bw | UA LA
Burpee Over the Bar: - | QD CH | SH ~AB | bw | VL VM +RF MC +FD
Calf Extension: Machine | CV |  |  | GA +SO
Calf Press: Machine | CV |  |  | GA +SO
Chest Supported Reverse Fly: Dumbbell | SH UB | TP ~FA |  | RD ~SD RH +MT
Chest Supported Y Raise: Dumbbell | SH TP | UB |  | SD +RD LW +MT +RH
Clap Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Clean and Press: Barbell, Dumbbell, Kettlebell | SH QD GL | TP TR HM ~AB |  | FD +SD VL VM +RF GM +UT +LW +TA +TM +BF +IH
Dragonfly: - | AB |  | bw | UA LA
Elbow to Knee: - | AB OB |  | bw | UA LA
Feet Up Bench Press: Barbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Floor Triceps Dip: - | TR | SH | bw | TL TA +TM +FD
Frog Jumps: - | QD GL | ~CV | bw | VL VM +RF GM
Front Lever Raise: - | LT AB | ~FA | bw | LL +UL UA LA
Gorilla Row: Kettlebell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Halo: Kettlebell | SH | ~AB |  | SD +FD
High Pull: Kettlebell | TP SH | GL HM |  | UT SD +FD +GM +BF +IH
Hollow Rock: - | AB |  | bw | UA LA
Jack Knife: Suspension | AB | SH |  | UA LA +FD
Jumping Lunge: - | QD GL | ~CV ~AB | bw | VL VM +RF GM +GE
Landmine 180: - | OB AB | SH |  | UA LA +FD
Landmine Squat and Press: - | QD SH | GL TR ~AB |  | VL VM +RF FD +SD +GM +TA +TM
Lateral Band Walks: - | GL |  |  | GE +GM
Lateral Leg Raises: - | GL |  | bw | GE +GM
Lateral Squat: - | QD AD | GL ~AB | bw | VL VM +RF AM +SA +GM +GE
Low Row: Suspension | UB LT TP | BI ~FA |  | +TE RH LL +UL MT +BR +BL
Lying Neck Curls: -, Weighted | NK |  | bw
Lying Neck Extension: -, Weighted | NK | TP | bw | +UT
Negative Pull Up: - | LT | BI UB ~FA | bw | UL LL +BR +BL +TE
One Arm Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Overhead Lunge: Dumbbell | QD GL | SH ~AB |  | VL VM +RF GM +GE +FD +SD
Overhead Plate Raise: - | SH | TP |  | FD ~SD +UT
Partial Glute Bridge: Barbell | GL | HM |  | GM +BF
Plank Push Up: - | CH AB | TR SH | bw | MC +UC +LC UA +LA +TL +TA +TM +FD
Plate Press: - | CH | SH TR |  | MC +FD +TL +TA +TM
Svend Press: - | CH | SH |  | MC +FD
Push Up - Close Grip: - | TR CH | SH ~AB | bw | TA TL +TM MC +UC +LC +FD
Push Up - Wide Grip: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Reverse Fly Single Arm: Cable | SH UB | ~FA |  | RD ~SD RH
Ring Dip: - | CH TR | SH | bw | LC +MC TL TA +TM +FD
Ring Pull Up: - | LT | BI UB ~FA | bw | UL LL +BR +BL +TE
Ring Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Seated Row - Bar Grip: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Seated Triceps Press: - | TR |  |  | TL +TM
Shoulder Taps: - | SH AB |  | bw | FD +SD UA +LA
Single Arm Cable Crossover: - | CH | SH |  | MC +LC +FD
Single Arm Curl: Cable | BI | ~FA |  | BL BS +BR
Single Arm Triceps Extension: Dumbbell | TR |  |  | TA TL +TM
Spiderman: - | AB OB |  | bw | UA LA
Sternum Pull Up: - | LT UB | BI ~FA | bw | LL +UL +TE RH +BR +BL
Sumo Squat: -, Barbell, Dumbbell, Kettlebell | QD GL AD | ~AB |  | VL VM +RF GM AM +SA
Toe Touch: - | AB |  | bw | UA +LA
# Timed: logged as seconds, with a weight where one is held
Plank: -, Weighted | AB | OB | time | UA LA
Side Plank: - | OB | AB | time | +UA
Reverse Plank: - | LB GL | ~AB | time | GM
Hollow Hold: - | AB |  | time | UA LA
L Sit: - | AB | TR | time | LA +UA +TA +TM
Wall Sit: - | QD | GL | time | VL VM +RF +GM
Dead Hang: - | FA | LT | time | FF +FE +LL
Farmer's Walk: - | FA TP | ~AB | time | FF +FE UT +MT
Front Lever Hold: - | LT AB | ~FA | time | LL +UL UA LA
Handstand Hold: - | SH | TR | time | FD +SD +TA +TM
Downward Dog: - |  |  | time
# Cardio: logged as distance and time
Running: -, Treadmill |  |  | cardio
Walking: -, Treadmill |  |  | cardio
Hiking: - |  |  | cardio
Cycling: -, Indoor |  |  | cardio
Elliptical Machine: - |  |  | cardio
Rowing: Machine |  |  | cardio
Stair Climber: - |  |  | cardio
Air Bike: - |  |  | cardio
Boxing: - |  |  | cardio
HIIT: - |  |  | cardio
Pilates: - |  |  | cardio
Sprints: - |  |  | cardio
Warm Up: - |  |  | cardio
Sled Push: - |  |  | cardio
Jump Rope: - |  |  | cardio
Battle Ropes: - |  |  | cardio
Swimming: - |  |  | cardio
Aerobics: - |  |  | cardio
Climbing: - |  |  | cardio
Skating: - |  |  | cardio
Skiing: - |  |  | cardio
Snowboarding: - |  |  | cardio
Stretching: - |  |  | cardio
Yoga: - |  |  | cardio
"""

private fun muscles(codes: String): Set<Muscle> = codes.split(' ').filter { it.isNotEmpty() }.mapTo(LinkedHashSet()) { CODES.getValue(it) }

/** A table line's exercises, each with the movement its line is about (the part of the line's name before any ` - `) and the name it had before Round 57. */
private class Parsed(val exercise: LibraryExercise, val movement: String, val oldName: String)

private fun parse(table: String): List<Pair<LibraryExercise, String>> = parseNamed(table).map { it.exercise to it.movement }

internal fun parseLibraryTable(table: String): List<LibraryExercise> = parseNamed(table).map { it.exercise }

private fun headCodes(codes: String): Map<Head, Double> = codes.split(' ').filter { it.isNotEmpty() }.associate {
    HEAD_CODES.getValue(it.trimStart('~', '+')) to when (it[0]) { '~' -> MINOR_SHARE; '+' -> SECONDARY_SHARE; else -> 1.0 }
}

/** The heads column: the line's own list, then the variants that have another (`; Variant: codes`). */
private fun headColumn(column: String): Pair<String, Map<String, String>> {
    val cells = column.split(';').map { it.trim() }
    val own = cells.firstOrNull { ':' !in it } ?: ""
    return own to cells.filter { ':' in it }.associate { it.substringBefore(':').trim() to it.substringAfter(':').trim() }
}

private fun parseNamed(table: String): List<Parsed> =
    table.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.flatMap { line ->
        val parts = line.split('|').map { it.trim() }
        val base = parts[0].substringBeforeLast(':').trim()
        val helpers = parts.getOrElse(2) { "" }.split(' ').filter { it.isNotEmpty() }
        val use = MuscleUse(
            muscles(parts[1]),
            helpers.filter { !it.startsWith("~") }.mapTo(LinkedHashSet()) { CODES.getValue(it) },
            helpers.filter { it.startsWith("~") }.mapTo(LinkedHashSet()) { CODES.getValue(it.drop(1)) },
        )
        val flag = parts.getOrElse(3) { "" }
        val (ownHeads, variantHeads) = headColumn(parts.getOrElse(4) { "" })
        parts[0].substringAfterLast(':').split(',').map { it.trim() }.map { variant ->
            val type = when {
                variant == "Assisted" -> LoadType.ASSISTED
                flag == "time" -> LoadType.TIMED
                flag == "cardio" -> LoadType.CARDIO
                flag == "bw" || variant == "Bodyweight" -> LoadType.BODYWEIGHT
                else -> LoadType.NORMAL
            }
            val movement = base.substringBefore(" - ").trim()
            val kind = base.substringAfter(" - ", "").trim()
            val equipment = if (variant == "-") emptyList() else variant.split(" - ").map { it.trim() }
            val name = movement + equipment.joinToString("") { " ($it)" } + (if (kind.isEmpty()) "" else " ($kind)")
            val named = headCodes(variantHeads[variant] ?: ownHeads).filterKeys { it.group in use.primary || it.group in use.secondary }
            Parsed(LibraryExercise(name, if (named.isEmpty()) use else use.copy(heads = named), type), movement, if (variant == "-") base else "$base ($variant)")
        }
    }.toList()

/** Round 57: each library name as written before the `Exercise (Equipment) (Variation)` rule, to the name now, for the ones that changed. */
internal val LEGACY_NAMES: Map<String, String> by lazy {
    (parseNamed(TABLE) + parseNamed(MORE_TABLE) + parseNamed(GOOGLE_TABLE)).filter { it.oldName != it.exercise.name }.associate { it.oldName to it.exercise.name }
}
private val LEGACY_BY_NORM: Map<String, String> by lazy { LEGACY_NAMES.entries.associate { norm(it.key) to it.value } }

private val HAND_WRITTEN: List<Pair<LibraryExercise, String>> by lazy { parse(TABLE) }

/** The exercises added from Google Health's list (LibraryGoogleHealth.kt), in the same format. */
private val GOOGLE_HEALTH: List<Pair<LibraryExercise, String>> by lazy { parse(GOOGLE_TABLE) }

/** Every built-in exercise: the hand-written table first, then the generated one (LibraryMore.kt), then Google Health's (LibraryGoogleHealth.kt). */
val LIBRARY: List<LibraryExercise> by lazy {
    HAND_WRITTEN.map { it.first } + parse(MORE_TABLE).map { it.first } + GOOGLE_HEALTH.map { it.first }
}

/*
 * Built-in variations. In the hand-written table a movement's lines (`Lat Pulldown: ...`,
 * `Lat Pulldown - Wide Grip: ...`) and the equipment on each line are that movement's variations:
 * the table says so by how it is written, nothing is read out of a name the user typed. A few
 * movements with a name of their own count as a variation of another and are listed here. This is
 * only the default; the user's own grouping, stored with the exercise, wins.
 */
private val SAME_MOVEMENT = mapOf(
    "Chin Up" to "Pull Up",
    "Diamond Push Up" to "Push Up",
    "Sumo Deadlift" to "Deadlift",
    "Sumo Squat" to "Squat",
    "Feet Up Bench Press" to "Bench Press",
    "Chest Dip" to "Dip",
    "Triceps Dip" to "Dip",
    "Hammer Curl" to "Bicep Curl",
    "Reverse Curl" to "Bicep Curl",
    "Lying Leg Curl" to "Leg Curl",
    "Seated Leg Curl" to "Leg Curl",
    "Seated Wide-Grip Row" to "Seated Row",
)

internal val OVERALL: Map<String, String> by lazy {
    val of = (HAND_WRITTEN + GOOGLE_HEALTH).associate { (exercise, movement) -> exercise.name to (SAME_MOVEMENT[movement] ?: movement) }
    val sizes = of.values.groupingBy { it }.eachCount()
    of.filterValues { sizes.getValue(it) > 1 }
}

internal val VARIATIONS: Map<String, List<String>> by lazy { OVERALL.entries.groupBy({ it.value }, { it.key }) }

/**
 * The overall exercise a built-in exercise (by its name or another name for it) is a variation of,
 * when it has siblings. A rule-made variation (Variations.kt) belongs with the exercise it was made
 * from: to that exercise's group, or to the exercise itself when it has none.
 */
fun libraryOverall(name: String): String? =
    OVERALL[name] ?: canonicalName(name)?.let { OVERALL[it] } ?: variationBase(name)?.let { libraryOverall(it) ?: it }

/**
 * The built-in variations of an overall exercise: the hand-written ones first, then the rule-made
 * ones of each. An exercise that is in no group has only its own rule-made variations. Asking with
 * a variation's name gives its whole group.
 */
fun libraryVariations(overall: String): List<String> {
    val base = variationBase(overall) ?: overall
    val group = VARIATIONS[base] ?: libraryOverall(base)?.let { VARIATIONS[it] } ?: return generatedVariations(base)
    return (group + group.flatMap(::generatedVariations)).distinct()
}

private val BY_NAME: Map<String, LibraryExercise> by lazy { LIBRARY.associateBy { it.name } }

/** The built-in exercise with exactly this name, if there is one. */
fun libraryExercise(name: String): LibraryExercise? = BY_NAME[name]

/**
 * True for a built-in exercise that credits no muscle on purpose: a stretch, a mobility hold or foam rolling, like cardio (2026-12-14).
 * Such an exercise logs as usual, but is not a gap to fill: the Body page does not count it as missing its muscles.
 */
fun creditsNoMuscles(name: String): Boolean = (libraryExercise(name) ?: canonicalName(name)?.let(::libraryExercise))?.muscles?.isEmpty == true

/*
 * Other names for library exercises: `other name = library name`, the other name being what another
 * app or common gym talk calls it. A line starting with `*` renames the movement itself and so covers
 * every equipment variant: `* Skull Crusher = Skullcrusher` makes `Skull Crusher (Barbell)` an alias
 * of `Skullcrusher (Barbell)`. Letter case and hyphens never matter.
 */
private const val ALIASES = """
* Skull Crusher = Skullcrusher
* Lying Triceps Extension = Skullcrusher
* Biceps Curl = Bicep Curl
* Tricep Pushdown = Triceps Pushdown
* Tricep Extension = Triceps Extension
* Tricep Kickback = Triceps Kickback
* Tricep Dip = Triceps Dip
* Overhead Tricep Extension = Overhead Triceps Extension
* French Press = Overhead Triceps Extension
* Military Press = Overhead Press
* OHP = Overhead Press
* RDL = Romanian Deadlift
* Stiff Legged Deadlift = Stiff Leg Deadlift
* Hyperextension = Back Extension
* Pulldown = Lat Pulldown
* Lat Pull Down = Lat Pulldown
* Pullup = Pull Up
* Chinup = Chin Up
* Pushup = Push Up
* Press Up = Push Up
* Situp = Sit Up
* Step Up = Step-up
* Rear Delt Reverse Fly = Reverse Fly
* Rear Delt Fly = Reverse Fly
* Reverse Pec Deck = Reverse Fly
* Pec Fly = Chest Fly
* Fly = Chest Fly
* Calf Raise = Standing Calf Raise
* Leg Curl = Lying Leg Curl
* Hamstring Curl = Lying Leg Curl
* Hip Abduction = Hip Abductor
* Hip Adduction = Hip Adductor
* Side Raise = Lateral Raise
* Lateral Raises = Lateral Raise
* Shrugs = Shrug
* Lunges = Lunge
* Squats = Squat
* Deadlifts = Deadlift
* Wrist Extension = Reverse Wrist Curl
* Good Mornings = Good Morning
* Face Pulls = Face Pull
* Hip Thrusts = Hip Thrust
* Single Leg Calf Raise = Single Leg Standing Calf Raise
* Rear Delt Reverse Fly Single Arm = Reverse Fly Single Arm
Back Squat = Squat (Barbell)
Full Squat = Squat (Barbell)
Barbell Row = Bent Over Row (Barbell)
Dumbbell Row = Bent Over One Arm Row (Dumbbell)
Flat Bench Press = Bench Press (Barbell)
Close Grip Bench Press = Bench Press - Close Grip (Barbell)
Close Grip Bench Press (Barbell) = Bench Press - Close Grip (Barbell)
Wide Grip Bench Press (Barbell) = Bench Press - Wide Grip (Barbell)
Assault Bike = Air Bike
Around The World (Dumbbell) = Around the World
Kettlebell Around the World = Around the World (Kettlebell)
Assisted Pistol Squats = Pistol Squat (Assisted)
Back Extension (Hyperextension) = Back Extension
Back Extension (Weighted Hyperextension) = Back Extension (Weighted)
Band Pullaparts = Band Pull Apart
Behind the Back Bicep Wrist Curl (Barbell) = Behind the Back Wrist Curl (Barbell)
Behind the Back Curl (Cable) = Bayesian Curl (Cable)
Butterfly (Pec Deck) = Pec Deck (Machine)
Cable Core Palloff Press = Pallof Press (Cable)
Cable Fly Crossovers = Cable Crossover
Low Cable Fly Crossovers = Low To High Cable Fly
Chest Supported Incline Row (Dumbbell) = Incline Row (Dumbbell)
Clap Push Ups = Clap Push Up
Clean = Clean (Barbell)
Clean and Jerk = Clean and Jerk (Barbell)
Clean and Press = Clean and Press (Barbell)
Clean Pull = Clean Pull (Barbell)
Kettlebell Clean = Clean (Kettlebell)
Concentration Curl = Concentration Curl (Dumbbell)
Cross Body Hammer Curl = Cross Body Hammer Curl (Dumbbell)
Pinwheel Curl (Dumbbell) = Cross Body Hammer Curl (Dumbbell)
Deadlift (Trap bar) = Trap Bar Deadlift
Hex Bar Deadlift = Trap Bar Deadlift
Deadlift High Pull = Deadlift High Pull (Barbell)
Decline Bench Press (Machine) = Decline Chest Press (Machine)
Drag Curl = Drag Curl (Barbell)
Dumbbell Snatch = Snatch (Dumbbell)
Kettlebell Snatch = Snatch (Kettlebell)
Dumbbell Squeeze Press = Squeeze Press (Dumbbell)
Hex Press (Dumbbell) = Squeeze Press (Dumbbell)
Dumbbell Step Up = Step-up (Dumbbell)
Elliptical Trainer = Elliptical Machine
EZ Bar Biceps Curl = Bicep Curl (EZ Bar)
Kettlebell Curl = Bicep Curl (Kettlebell)
Plate Curl = Bicep Curl (Plate)
Rope Cable Curl = Hammer Curl (Cable)
Face Pull = Face Pull (Cable)
Farmers Walk = Farmer's Walk
Farmers Carry = Farmer's Walk
Fire Hydrants = Fire Hydrant (Bodyweight)
Flutter Kicks = Flutter Kick
Frog Pumps (Dumbbell) = Frog Pump (Dumbbell)
Front Squat = Front Squat (Barbell)
Glute Bridge = Glute Bridge (Bodyweight)
Single Leg Glute Bridge = Single Leg Bridge
Glute Kickback on Floor = Donkey Kick (Bodyweight)
Standing Cable Glute Kickbacks = Glute Kickback (Cable)
Rear Kick (Machine) = Glute Kickback (Machine)
Goblet Squat = Goblet Squat (Dumbbell)
Kettlebell Goblet Squat = Goblet Squat (Kettlebell)
Kettlebell Halo = Halo (Kettlebell)
Kettlebell High Pull = High Pull (Kettlebell)
Kettlebell Shoulder Press = Overhead Press (Kettlebell)
Hack Squat (Machine) = Hack Squat
Hang Clean = Hang Clean (Barbell)
Hang Snatch = Hang Snatch (Barbell)
Heel Taps = Heel Touch
High Knees = High Knee Skips
Hip Thrust = Hip Thrust (Bodyweight)
Single Leg Hip Thrust = Single Leg Hip Thrust (Bodyweight)
Incline Push Ups = Incline Push Up
Inverted Row = Inverted Row (Bodyweight)
Iso-Lateral Low Row = Iso-Lateral Low Row (Machine)
Jump Shrug = Jump Shrug (Barbell)
Knee Raise Parallel Bars = Knee Raise (Captain's Chair)
Leg Raise Parallel Bars = Leg Raise (Captain's Chair)
Kneeling Push Up = Push Up (Knees)
L-Sit Hold = L Sit
Lateral Lunge = Side Lunge (Bodyweight)
Leg Press Horizontal (Machine) = Horizontal Leg Press (Machine)
Single Leg Press (Machine) = Leg Press (Single Leg)
Single Leg Extensions = Leg Extension (Single Leg)
Lunge = Lunge (Bodyweight)
Reverse Lunge = Reverse Lunge (Bodyweight)
Walking Lunge = Walking Lunge (Bodyweight)
Overhead Dumbbell Lunge = Overhead Lunge (Dumbbell)
Lying Knee Raise = Flat Knee Raise
Lying Leg Raise = Flat Leg Raise
Meadows Rows (Barbell) = Meadows Row
Nordic Hamstrings Curls = Nordic Hamstring Curl
Nordic Curl = Nordic Hamstring Curl
Overhead Curl (Cable) = High Cable Curl
Overhead Squat = Overhead Squat (Barbell)
Pike Pushup = Pike Push Up
Plank Pushup = Plank Push Up
Plate Front Raise = Front Raise (Plate)
Plate Squeeze (Svend Press) = Svend Press
Power Snatch = Power Snatch (Barbell)
Power Clean (Barbell) = Power Clean
Press Under = Press Under (Barbell)
Push Press (Barbell) = Push Press
Rack Pull = Rack Pull (Barbell)
Reverse Grip Concentration Curl = Reverse Grip Concentration Curl (Dumbbell)
Reverse Grip Lat Pulldown (Cable) = Lat Pulldown - Underhand (Cable)
Wide Grip Lat Pulldown (Cable) = Lat Pulldown - Wide Grip (Cable)
Single Arm Lat Pulldown = Lat Pulldown (Single Arm)
Vertical Traction (Machine) = Lat Pulldown (Machine)
Rope Straight Arm Pulldown = Straight Arm Lat Pulldown (Cable)
Rowing Machine = Rowing (Machine)
Russian Twist (Bodyweight) = Russian Twist
Scapular Pull Ups = Scapular Pull Up
Seated Cable Row - Bar Grip = Seated Row - Bar Grip (Cable)
Seated Cable Row - Bar Wide Grip = Seated Wide-Grip Row (Cable)
Seated Cable Row - V Grip (Cable) = Seated Row (Cable)
Seated Cable Row = Seated Row (Cable)
Single Arm Cable Row = Single Arm Row (Cable)
Seated Calf Raise = Seated Calf Raise (Machine)
Standing Calf Raise = Standing Calf Raise (Bodyweight)
Standing Calf Raise (Smith) = Standing Calf Raise (Smith Machine)
Seated Chest Flys (Cable) = Chest Fly (Cable)
Seated Dip Machine = Seated Dip (Machine)
Seated Incline Curl (Dumbbell) = Incline Curl (Dumbbell)
Seated Palms Up Wrist Curl = Seated Palms Up Wrist Curl (Dumbbell)
Seated Shoulder Press (Machine) = Shoulder Press (Machine)
Shoulder Press (Machine Plates) = Shoulder Press (Plate Loaded)
Seated Wrist Extension (Barbell) = Reverse Wrist Curl (Barbell)
Side Bend = Side Bend (Dumbbell)
Single Arm Landmine Press (Barbell) = Landmine Press
Single Arm Lateral Raise (Cable) = Lateral Raise (Cable)
Single Arm Tricep Extension (Dumbbell) = Single Arm Triceps Extension (Dumbbell)
Snatch = Snatch (Barbell)
Spinning = Cycling (Indoor)
Split Jerk = Split Jerk (Barbell)
Squat Row = Squat Row (Band)
Stair Machine (Floors) = Stair Climber
Stair Machine (Steps) = Stair Climber
Stair Machine = Stair Climber
Standing Leg Curls = Standing Leg Curl (Machine)
Standing Military Press (Barbell) = Strict Military Press (Barbell)
Sternum Pull up (Gironda) = Sternum Pull Up
Straight Leg Deadlift = Stiff Leg Deadlift (Barbell)
Sumo Deadlift = Sumo Deadlift (Barbell)
Torso Rotation = Torso Rotation (Machine)
Treadmill = Running (Treadmill)
Triceps Kickback (Cable) = Cable Kickback
Triceps Pressdown = Triceps Pushdown (Cable - Straight Bar)
Triceps Pushdown = Triceps Pushdown (Cable - Straight Bar)
Triceps Rope Pushdown = Triceps Pushdown (Cable - Rope)
Wide-Elbow Triceps Press (Dumbbell) = Tate Press (Dumbbell)
Zercher Squat = Zercher Squat (Barbell)
Pause Squat = Pause Squat (Barbell)
Pendlay Row = Pendlay Row (Barbell)
Good Morning = Good Morning (Barbell)
Arnold Press = Arnold Press (Dumbbell)
Cable Crunch (Kneeling) = Cable Crunch
Calf Press (Leg Press) = Calf Press on Leg Press
Ab Wheel Rollout = Ab Wheel
Ab Rollout = Ab Wheel
Jumping Jacks = Jumping Jack
Mountain Climbers = Mountain Climber
Burpees = Burpee
Box Jumps = Box Jump
Toes to Bar = Toes To Bar
T-Bar Row = T Bar Row
"""

// Shorthand inside the brackets.
private val EQUIPMENT_ALIASES = mapOf(
    "db" to "dumbbell", "bb" to "barbell", "kb" to "kettlebell", "smith" to "smith machine", "ez" to "ez bar",
    "ez-bar" to "ez bar", "trap bar" to "trap bar", "machine plates" to "plate loaded", "plate-loaded" to "plate loaded",
    "resistance band" to "band", "bands" to "band", "cables" to "cable", "dumbbells" to "dumbbell", "bw" to "bodyweight",
)

// Equipment written in front of the movement, longest first so "smith machine" wins over "smith".
private val LEADING_EQUIPMENT = listOf(
    "smith machine" to "smith machine", "ez bar" to "ez bar", "trap bar" to "trap bar", "barbell" to "barbell", "dumbbell" to "dumbbell",
    "cable" to "cable", "machine" to "machine", "kettlebell" to "kettlebell", "band" to "band", "smith" to "smith machine",
    "db" to "dumbbell", "bb" to "barbell", "kb" to "kettlebell",
)

private val SPACES = Regex("\\s+")

private fun norm(name: String): String = name.lowercase().replace('-', ' ').replace(SPACES, " ").trim()

/** Answers already worked out, by the name asked; an empty text stands for "none". The same few hundred names are asked for constantly. */
private val CANONICAL = ConcurrentCache<String, String>()

private val BY_NORM: Map<String, LibraryExercise> by lazy { LIBRARY.associateBy { norm(it.name) } }

private val ALIAS_LINES: List<Pair<String, String>> by lazy {
    // A target still written the old way (Strong's `Lat Pulldown - Wide Grip (Cable)`) is the library name it became (Round 57).
    (ALIASES + GOOGLE_ALIASES).lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
        .map { it.substringBefore(" = ") to it.substringAfter(" = ").let { target -> LEGACY_NAMES[target] ?: target } }.toList()
}
private val EXACT_ALIASES: Map<String, String> by lazy { ALIAS_LINES.filter { !it.first.startsWith("*") }.associate { norm(it.first) to it.second } }
private val MOVEMENT_ALIASES: Map<String, String> by lazy {
    ALIAS_LINES.filter { it.first.startsWith("*") }.associate { norm(it.first.removePrefix("*")) to it.second }
}

/**
 * The library exercise that [name] is another name for, or null when [name] is itself a library
 * name or is not recognised. Used to find exercises in search and to offer a match when
 * something is imported; the user's own stored names are never rewritten by it.
 */
fun canonicalName(name: String): String? = CANONICAL.getOrPut(name) { findCanonical(name) ?: "" }.ifEmpty { null }

private fun findCanonical(name: String): String? {
    if (BY_NAME.containsKey(name)) return null
    LEGACY_NAMES[name]?.let { return it }
    val n = norm(name)
    BY_NORM[n]?.let { return it.name }
    LEGACY_BY_NORM[n]?.let { return it }
    EXACT_ALIASES[n]?.let { if (BY_NAME.containsKey(it)) return it }
    // "Movement (Equipment)": try the movement's other name and the equipment's shorthand.
    val open = name.indexOf('(')
    val movement = norm(if (open < 0) name else name.take(open))
    val tail = if (open < 0) "" else name.drop(open).trim()
    val base = MOVEMENT_ALIASES[movement] ?: movement
    val bracket = if (tail.startsWith("(") && tail.endsWith(")") && tail.count { it == '(' } == 1) {
        val inner = norm(tail.substring(1, tail.length - 1))
        " (" + (EQUIPMENT_ALIASES[inner] ?: inner) + ")"
    } else if (tail.isEmpty()) "" else " " + norm(tail)
    BY_NORM[norm(base + bracket)]?.let { return it.name }
    LEGACY_BY_NORM[norm(base + bracket)]?.let { return it }
    // "Barbell Bench Press" is another way of writing "Bench Press (Barbell)".
    if (open < 0) {
        for ((prefix, equipment) in LEADING_EQUIPMENT) {
            if (!n.startsWith("$prefix ")) continue
            val rest = n.removePrefix("$prefix ")
            BY_NORM[norm((MOVEMENT_ALIASES[rest] ?: rest) + " ($equipment)")]?.let { return it.name }
        }
    }
    return null
}

/** Every other name each library exercise is known by, for search. */
private val OTHER_NAMES: Map<String, List<String>> by lazy {
    val names = HashMap<String, MutableList<String>>()
    // The name each had before Round 57 is found by search too.
    for ((old, now) in LEGACY_NAMES) names.getOrPut(now) { mutableListOf() } += old
    for ((alias, canonical) in ALIAS_LINES) {
        if (!alias.startsWith("*")) {
            if (BY_NAME.containsKey(canonical) && norm(alias) != norm(canonical)) names.getOrPut(canonical) { mutableListOf() } += alias
            continue
        }
        // A movement's other name applies to the bare movement and to each of its equipment variants.
        val other = alias.removePrefix("*").trim()
        for (exercise in LIBRARY) {
            if (exercise.name == canonical) names.getOrPut(exercise.name) { mutableListOf() } += other
            else if (exercise.name.startsWith("$canonical (")) names.getOrPut(exercise.name) { mutableListOf() } += other + exercise.name.removePrefix(canonical)
        }
    }
    names
}

fun otherNames(name: String): List<String> = OTHER_NAMES[name].orEmpty()
