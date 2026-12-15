# Muscle parts (heads) of the library exercises

An outside research audit (2026-12-14) was applied to this list: row, press, curl, squat and core corrections, and Rohan's decision that stretches and foam rolling credit no muscles. The answer is in `docs/muscle-parts-audit-answer.md` (private, not in the public repository).

Each library movement that trains a muscle group with parts (shoulders, chest, biceps, triceps, forearms, traps, upper back,
lats, abs, quads, hamstrings, glutes, adductors, calves) names the parts it loads, in the heads column of its table line
(`Library.kt`, `LibraryMore.kt`, `LibraryGoogleHealth.kt`). The facts come from mainstream resistance-training research (EMG and
muscle-length studies, textbook functional anatomy), not from any app's text or artwork. Principles: every main group gets at least one main
part (a whole set) and often a supporting one (half a set); a supporting group gets supporting or minor parts only, and only for the parts the
movement really loads, not the whole group by reflex. Position and angle are the point of Detailed, so they are encoded as emphasis only where
the research backs it: incline, flat and decline press the upper, mid and lower chest; a wide or pronated pull is the upper lats, a close, neutral
or underhand one the lower lats (and the biceps heads, brachialis for neutral and hammer grips), and the teres major supports every pull and row;
a horizontal row is the rhomboids and middle traps with the lats (the middle traps drop to supporting on a lat-biased row); a straight-leg calf
raise is the gastrocnemius with the soleus supporting, a seated or bent-knee one the soleus; an overhead press is the front delt with the side
delt supporting; the arm overhead is the triceps long head, a pushdown the lateral head with the medial supporting (a reverse-grip pushdown
the lateral and medial heads), a kickback the long and lateral heads, a skullcrusher the long head with the lateral and medial supporting; the
shoulder behind the body (incline, drag, Bayesian curls) is the biceps long head, and every other curl (preacher, spider, concentration,
machine, wide or close grip) names both biceps heads with the brachialis, since grip and elbow position give no reliable head selectivity;
hip-dominant lifts (deadlifts, RDLs, good mornings, swings) load the biceps femoris and inner hamstrings and the gluteus maximus, and a sumo
deadlift adds adductor magnus as a hip extensor; knee-dominant ones (squats and leg presses) the vastus lateralis and medialis and the gluteus
maximus, with the rectus femoris and adductor magnus (a deep squat grows it) in support and the biceps femoris only minor, since the hamstrings
do almost nothing in a squat (lunges and split squats keep it supporting); wide and sumo stances and lateral lunges make adductor magnus main;
a plank, dead bug, ab wheel or dragon flag loads the upper and lower abs equally; hip thrusts and bridges are gluteus maximus, abduction,
clamshells and band walks gluteus medius; a push up is the other way round to a press (hands raised loads the lower chest, feet raised the
upper). Static stretches, mobility holds and foam rolling still log, but credit no muscles at all, like cardio (they are listed at the end).
A variant that changes this has its own list after the line's (shown in brackets below). A variation the user makes of a library exercise
(a name the library does not list) takes its parent's heads, with the right variant's list, unless a name rule in `Heads.kt` fits it
(then the rule wins, so "(Seated)" on a standing calf raise is soleus). The levels are main (a whole set), supporting (half) and minor (a quarter).

Most lines of the More and Google Health tables were filled by the same rules from the words in their names, since their muscle
lists come from outside sources; review those more lightly than the hand-written table.

### Chest

| Movement | Heads |
|---|---|
| Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Bench Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Decline Bench Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Bench Press - Close Grip | triceps lateral head, triceps long head, mid chest main; triceps medial head, upper chest, lower chest, front delt supporting |
| Bench Press - Wide Grip | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Bench Press - Reverse Grip | upper chest, triceps lateral head, triceps long head main; mid chest, triceps medial head, front delt supporting |
| Bench Press - Pause | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Pause Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Floor Press | mid chest, triceps lateral head, triceps long head main; upper chest, lower chest, triceps medial head, front delt supporting |
| Squeeze Press | mid chest main; triceps long head, triceps lateral head, triceps medial head supporting |
| Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Chest Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Decline Chest Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting |
| Iso-Lateral Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Chest Fly | mid chest main; upper chest, front delt supporting |
| Incline Chest Fly | upper chest main; mid chest, front delt supporting |
| Decline Chest Fly | lower chest main; mid chest supporting; front delt minor |
| Low To High Cable Fly | upper chest main; mid chest, front delt supporting |
| High To Low Cable Fly | lower chest main; mid chest, front delt supporting |
| Cable Crossover | mid chest main; lower chest, front delt supporting |
| Pec Deck | mid chest main; upper chest, front delt supporting |
| Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Push Up | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Decline Push Up | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Wide Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Diamond Push Up | triceps lateral head, triceps long head, mid chest main; triceps medial head, upper chest, lower chest, front delt supporting |
| Archer Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Chest Dip | lower chest, triceps long head, triceps lateral head main; mid chest, triceps medial head, front delt supporting |
| Pullover | lower lats, mid chest main; upper lats, lower chest, triceps long head supporting |
| Landmine Press | front delt, upper chest main; side delt, mid chest, triceps lateral head, triceps medial head supporting |

### Shoulders

| Movement | Heads |
|---|---|
| Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head, upper traps, lower traps supporting |
| Strict Military Press | front delt main; side delt, triceps lateral head, triceps medial head, upper traps, lower traps supporting |
| Seated Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head, upper traps, lower traps supporting |
| Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Arnold Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Push Press | front delt main; side delt, triceps lateral head, triceps medial head, vastus lateralis, vastus medialis supporting |
| Behind The Neck Press | side delt main; front delt, triceps long head, triceps lateral head, triceps medial head, upper traps, lower traps supporting |
| Z Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Pike Push Up | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Handstand Push Up | front delt main; side delt, triceps lateral head, triceps medial head, upper traps, lower traps supporting |
| Lateral Raise | side delt main; front delt minor |
| Seated Lateral Raise | side delt main; front delt minor |
| Lying Lateral Raise | side delt main; front delt minor |
| Front Raise | front delt main; side delt minor |
| Y Raise | side delt, lower traps main; rear delt, middle traps, rhomboids supporting |
| Lu Raise | side delt main; rear delt, lower traps supporting |
| Reverse Fly | rear delt, rhomboids main; middle traps supporting; side delt minor |
| Rear Delt Row | rear delt, rhomboids main; brachialis, biceps long head supporting; side delt minor |
| Face Pull | rear delt, rhomboids main; middle traps, lower traps supporting; side delt minor |
| Upright Row | side delt, upper traps main; front delt, brachialis, biceps long head supporting |
| Shrug | upper traps main |
| Shoulder External Rotation | rear delt supporting |
| Seated Shoulder External Rotation | rear delt supporting |
| Shoulder Internal Rotation | front delt supporting |
| Cuban Press | side delt, rear delt main; upper traps, lower traps supporting |
| Around the World | mid chest, front delt main; upper chest, lower chest, side delt supporting |

### Back

| Movement | Heads |
|---|---|
| Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting (Neutral Grip: lower lats main; upper lats, brachialis, biceps long head, teres major supporting; Wide Grip: upper lats main; lower lats, brachialis, biceps long head, teres major supporting; Close Grip: lower lats main; upper lats, brachialis, biceps long head, teres major supporting) |
| Wide Pull Up | upper lats main; lower lats, brachialis, biceps long head, teres major supporting |
| Kipping Pull Up | upper lats main; lower lats, brachialis, biceps long head supporting; rear delt minor |
| Chin Up | lower lats, biceps long head, biceps short head main; upper lats, teres major supporting |
| Scapular Pull Up | lower traps, lower lats main; middle traps supporting |
| Muscle Up | upper lats, lower chest main; lower lats, mid chest, triceps lateral head, triceps medial head, biceps long head, biceps short head supporting |
| Inverted Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Inverted Row - Underhand | lower lats, rhomboids, biceps long head, biceps short head main; upper lats, teres major, middle traps, rear delt supporting |
| Lat Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Lat Pulldown - Wide Grip | upper lats main; lower lats, brachialis, biceps long head, teres major supporting |
| Lat Pulldown - Close Grip | lower lats main; upper lats, brachialis, biceps long head, teres major supporting |
| Lat Pulldown - Neutral Grip | lower lats main; upper lats, brachialis, biceps long head, teres major supporting |
| Lat Pulldown - Underhand | lower lats, biceps long head, biceps short head main; upper lats, teres major supporting |
| Lat Pulldown - Behind The Neck | upper lats main; lower lats, brachialis, biceps long head, teres major supporting |
| Kneeling Pulldown | upper lats, lower lats main; brachialis, biceps long head supporting |
| Straight Arm Lat Pulldown | lower lats main; upper lats, triceps long head supporting |
| Iso-Lateral High Row | upper lats, rhomboids main; lower lats, teres major, middle traps, brachialis, biceps long head supporting |
| Iso-Lateral Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Iso-Lateral Low Row | lower lats, rhomboids main; upper lats, teres major, middle traps, brachialis, biceps long head supporting |
| Seated Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Seated Row - Neutral Grip | lower lats, rhomboids main; upper lats, teres major, middle traps, brachialis, biceps long head, rear delt supporting |
| Seated Row - Underhand | lower lats, rhomboids, biceps long head, biceps short head main; upper lats, teres major, middle traps, rear delt supporting |
| Seated Wide-Grip Row | rhomboids, upper lats, middle traps main; lower lats, brachialis, biceps long head, rear delt supporting |
| Single Arm Row | lower lats, rhomboids main; upper lats, teres major, middle traps, brachialis, biceps long head supporting |
| Lat Row (Single Arm) | lower lats main; upper lats, brachialis, biceps long head, teres major, rhomboids, middle traps supporting |
| Bent Over Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Bent Over One Arm Row | lower lats, rhomboids main; upper lats, teres major, middle traps, brachialis, biceps long head supporting |
| Bent Over Row - Underhand | lower lats, rhomboids main; upper lats, teres major, middle traps, biceps long head, biceps short head supporting |
| Incline Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Pendlay Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| T Bar Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Landmine Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Meadows Row | lower lats, rhomboids main; upper lats, teres major, middle traps, brachialis, biceps long head supporting |
| Chest Supported Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Seal Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Renegade Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; upper traps, middle traps, vastus lateralis, vastus medialis supporting |
| Trap Bar Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; upper traps, middle traps, vastus lateralis, vastus medialis supporting |
| Straight Leg Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Deadlift High Pull | upper traps, side delt main; front delt, gluteus maximus, biceps femoris, inner hamstrings supporting |
| Sumo Deadlift High Pull | upper traps, side delt main; front delt, gluteus maximus, biceps femoris, vastus lateralis, vastus medialis supporting |
| Jump Shrug | upper traps main; gluteus maximus, vastus lateralis, vastus medialis supporting |
| Sumo Deadlift | gluteus maximus, biceps femoris, inner hamstrings, adductor magnus main; vastus lateralis, vastus medialis supporting |
| Deficit Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; upper traps, middle traps, vastus lateralis, vastus medialis supporting |
| Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Stiff Leg Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Single Leg Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; gluteus medius supporting |
| Rack Pull | upper traps, middle traps main; gluteus maximus, biceps femoris, inner hamstrings supporting |
| Good Morning | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Back Extension | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Extension | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Extension - Glute Focus | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Reverse Hyperextension | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Superman | gluteus maximus supporting |

### Biceps and forearms

| Movement | Heads |
|---|---|
| Bicep Curl | biceps long head, biceps short head main; brachialis supporting |
| Bicep Curl - Wide Grip | biceps long head, biceps short head main; brachialis supporting |
| Bicep Curl - Close Grip | biceps long head, biceps short head main; brachialis supporting |
| Hammer Curl | brachialis, brachioradialis main; biceps long head supporting |
| Cross Body Hammer Curl | brachialis, brachioradialis main; biceps long head supporting |
| Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Incline Curl | biceps long head main; biceps short head supporting |
| Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Spider Curl | biceps long head, biceps short head main; brachialis supporting |
| Drag Curl | biceps long head main; biceps short head supporting |
| Bayesian Curl | biceps long head main; biceps short head supporting |
| High Cable Curl | biceps short head main; biceps long head supporting |
| Waiter Curl | biceps long head, biceps short head main; brachialis supporting |
| Zottman Curl | biceps long head, biceps short head, brachioradialis main; brachialis, forearm extensors supporting |
| Reverse Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Grip Concentration Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Seated Palms Up Wrist Curl | forearm flexors main |
| Wrist Curl | forearm flexors main |
| Reverse Wrist Curl | forearm extensors main |
| Wrist Roller | forearm flexors, forearm extensors main |

### Triceps

| Movement | Heads |
|---|---|
| Triceps Pushdown | triceps lateral head main; triceps medial head supporting |
| Single Arm Triceps Pushdown | triceps lateral head main; triceps medial head supporting |
| Triceps Pushdown - Reverse Grip | triceps lateral head, triceps medial head main; triceps long head supporting |
| Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting |
| Overhead Triceps Extension | triceps long head main; triceps medial head supporting |
| Skullcrusher | triceps long head main; triceps lateral head, triceps medial head supporting |
| Triceps Kickback | triceps long head, triceps lateral head main; triceps medial head supporting |
| Cable Kickback | triceps long head, triceps lateral head main; triceps medial head supporting |
| Triceps Dip | triceps long head, triceps lateral head, lower chest main; triceps medial head, mid chest, front delt supporting |
| Bench Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Seated Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest supporting |
| JM Press | triceps lateral head main; triceps long head, triceps medial head, mid chest supporting |
| Tate Press | triceps lateral head main; triceps medial head supporting |

### Legs

| Movement | Heads |
|---|---|
| Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Squat - Wide Stance | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, short adductors supporting; biceps femoris minor |
| Squat - Narrow Stance | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting; biceps femoris minor |
| Squat - Pause | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Front Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Goblet Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Box Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Pause Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Zercher Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Overhead Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, front delt, side delt, adductor magnus supporting |
| Hack Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting |
| Pendulum Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting |
| Belt Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| V Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Sissy Squat | rectus femoris, vastus lateralis, vastus medialis main |
| Pistol Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Jump Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Box Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Lateral Box Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| High Knee Skips | rectus femoris, gastrocnemius main; vastus lateralis, soleus supporting |
| Jumping Jack | gastrocnemius, side delt main; soleus supporting |
| Bulgarian Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Reverse Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Walking Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Side Lunge | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, gluteus medius, short adductors supporting |
| Curtsy Lunge | gluteus medius, gluteus maximus, vastus lateralis, vastus medialis main; rectus femoris supporting |
| Step-up | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor (Single Leg: vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, adductor magnus supporting; biceps femoris minor) |
| Leg Press - Feet High | gluteus maximus, biceps femoris, inner hamstrings main; vastus lateralis, vastus medialis, adductor magnus supporting |
| Leg Press - Feet Low | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting |
| Leg Press - Wide Stance | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, short adductors supporting; biceps femoris minor |
| Leg Press - Narrow Stance | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting; biceps femoris minor |
| Seated Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Horizontal Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Leg Extension | rectus femoris, vastus lateralis, vastus medialis main |
| Lying Leg Curl | biceps femoris, inner hamstrings main |
| Seated Leg Curl | biceps femoris, inner hamstrings main |
| Standing Leg Curl | biceps femoris, inner hamstrings main |
| Iso Standing Leg Curl | biceps femoris, inner hamstrings main |
| Nordic Hamstring Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Glute Ham Raise | biceps femoris, inner hamstrings, gluteus maximus main |
| Hip Thrust | gluteus maximus main; biceps femoris supporting |
| Single Leg Hip Thrust | gluteus maximus main; gluteus medius, biceps femoris supporting |
| Glute Bridge | gluteus maximus main; biceps femoris supporting |
| Single Leg Bridge | gluteus maximus main; gluteus medius, biceps femoris supporting |
| Glute Kickback | gluteus maximus main; biceps femoris supporting |
| Cable Pull Through | gluteus maximus, biceps femoris, inner hamstrings main |
| Kettlebell Swing | gluteus maximus, biceps femoris, inner hamstrings main; front delt supporting |
| Hip Abductor | gluteus medius main; gluteus maximus supporting |
| Hip Adductor | short adductors, adductor magnus main |
| Donkey Kick | gluteus maximus main |
| Fire Hydrant | gluteus medius main; gluteus maximus supporting |
| Clamshell | gluteus medius main; gluteus maximus supporting |
| Clamshell | gluteus medius main; gluteus maximus supporting |
| Frog Pump | gluteus maximus main |
| Frog Pump | gluteus maximus main |
| Standing Calf Raise | gastrocnemius main; soleus supporting |
| Seated Calf Raise | soleus main; gastrocnemius minor |
| Single Leg Standing Calf Raise | gastrocnemius main; soleus supporting |
| Donkey Calf Raise | gastrocnemius main; soleus supporting |
| Calf Press on Leg Press | gastrocnemius main; soleus supporting |
| Calf Press on Seated Leg Press | gastrocnemius main; soleus supporting |

### Core

| Movement | Heads |
|---|---|
| Crunch | upper abs main; lower abs supporting |
| Cable Crunch | upper abs main; lower abs supporting |
| Cross Body Crunch | upper abs main; lower abs supporting |
| Crunch | upper abs main; lower abs supporting |
| Decline Crunch | upper abs main; lower abs supporting |
| Reverse Crunch | lower abs main; upper abs supporting |
| Bicycle Crunch | upper abs, lower abs main |
| Oblique Crunch | upper abs supporting |
| Oblique Crunch | upper abs supporting |
| Sit Up | upper abs main; lower abs supporting |
| Jackknife Sit Up | upper abs, lower abs main |
| V Up | upper abs, lower abs main |
| Hanging Knee Raise | lower abs main; upper abs supporting |
| Hanging Leg Raise | lower abs main; upper abs supporting |
| Knee Raise | lower abs main; upper abs supporting |
| Leg Raise | lower abs main; upper abs supporting |
| Flat Leg Raise | lower abs main; upper abs supporting |
| Flat Knee Raise | lower abs main; upper abs supporting |
| Knees to Elbows | lower abs main; upper abs, lower lats supporting |
| Toes To Bar | lower abs main; upper abs, lower lats supporting |
| Flutter Kick | lower abs main; upper abs supporting |
| Mountain Climber | lower abs main; upper abs, front delt supporting |
| Heel Touch | upper abs supporting |
| Dead Bug | upper abs, lower abs main |
| Bird Dog | upper abs main; lower abs, gluteus maximus supporting |
| Dragon Flag | upper abs, lower abs main |
| Ab Wheel | upper abs, lower abs main; lower lats, front delt supporting |
| Ab Coaster | upper abs main; lower abs supporting |
| Russian Twist | upper abs supporting |
| Cable Twist | upper abs supporting |
| Wood Chop | upper abs, front delt supporting |
| Pallof Press | upper abs supporting |

### Olympic and whole body

| Movement | Heads |
|---|---|
| Clean | vastus lateralis, vastus medialis, gluteus maximus, biceps femoris, inner hamstrings main; rectus femoris, upper traps, front delt supporting |
| Power Clean | vastus lateralis, vastus medialis, gluteus maximus, biceps femoris, inner hamstrings main; rectus femoris, upper traps, front delt supporting |
| Hang Clean | gluteus maximus, biceps femoris, inner hamstrings main; upper traps, front delt, vastus lateralis, vastus medialis supporting |
| Clean and Jerk | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps, lower traps, triceps lateral head, triceps medial head, biceps femoris, inner hamstrings supporting |
| Press Under | front delt, vastus lateralis, vastus medialis main; side delt, rectus femoris, triceps long head, triceps lateral head, triceps medial head supporting |
| Clean Pull | biceps femoris, inner hamstrings, gluteus maximus main; upper traps supporting |
| Snatch | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps, biceps femoris, inner hamstrings supporting |
| Power Snatch | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps supporting |
| Hang Snatch | gluteus maximus, biceps femoris, inner hamstrings, front delt main; side delt, upper traps, vastus lateralis, vastus medialis supporting |
| Snatch Pull | biceps femoris, inner hamstrings, gluteus maximus main; upper traps supporting |
| Push Jerk | front delt, vastus lateralis, vastus medialis main; side delt, rectus femoris, triceps lateral head, triceps medial head supporting |
| Split Jerk | front delt, vastus lateralis, vastus medialis main; side delt, rectus femoris, triceps lateral head, triceps medial head, gluteus maximus supporting |
| Thruster | vastus lateralis, vastus medialis, front delt main; rectus femoris, side delt, gluteus maximus, triceps lateral head, triceps medial head supporting |
| Wall Ball | vastus lateralis, vastus medialis, front delt, side delt main; rectus femoris, gluteus maximus supporting |
| Devil Press | front delt, vastus lateralis, vastus medialis, mid chest main; side delt, rectus femoris, upper chest, lower chest, gluteus maximus, triceps long head, triceps lateral head, triceps medial head supporting |
| Man Maker | front delt, mid chest, vastus lateralis, vastus medialis main; side delt, upper chest, lower chest, rectus femoris, rhomboids, triceps lateral head, triceps medial head supporting |
| Kettlebell Turkish Get Up | front delt, side delt, upper abs main; lower abs, gluteus maximus, vastus lateralis, vastus medialis supporting |
| Turkish Get Up | front delt, side delt, upper abs main; lower abs, gluteus maximus, vastus lateralis, vastus medialis supporting |
| Squat Row | vastus lateralis, vastus medialis, rhomboids main; rectus femoris, teres major, gluteus maximus, brachialis, biceps long head supporting |
| Ball Slams | upper abs, front delt, side delt main; lower abs, lower lats supporting |
| Burpee | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt supporting |

### More, found in other apps' lists

| Movement | Heads |
|---|---|
| 21s Bicep Curl | biceps long head, biceps short head main; brachialis supporting |
| Ab Scissors | lower abs main; upper abs supporting |
| Band Pull Apart | rear delt, rhomboids main; middle traps supporting; side delt minor |
| Behind the Back Wrist Curl | forearm flexors main |
| Bicycle Crunch Raised Legs | upper abs, lower abs main |
| Burpee Over the Bar | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt supporting |
| Calf Extension | gastrocnemius main; soleus supporting |
| Calf Press | gastrocnemius main; soleus supporting |
| Chest Supported Reverse Fly | rear delt, rhomboids main; middle traps supporting; side delt minor |
| Chest Supported Y Raise | side delt, lower traps main; rear delt, middle traps, rhomboids supporting |
| Clap Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Clean and Press | front delt, vastus lateralis, vastus medialis, gluteus maximus main; side delt, rectus femoris, upper traps, lower traps, triceps lateral head, triceps medial head, biceps femoris, inner hamstrings supporting |
| Dragonfly | upper abs, lower abs main |
| Elbow to Knee | upper abs, lower abs main |
| Feet Up Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Floor Triceps Dip | triceps long head, triceps lateral head main; triceps medial head, front delt supporting |
| Frog Jumps | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Front Lever Raise | lower lats, upper abs, lower abs main; upper lats supporting |
| Gorilla Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Halo | side delt main; front delt supporting |
| High Pull | upper traps, side delt main; front delt, gluteus maximus, biceps femoris, inner hamstrings supporting |
| Hollow Rock | upper abs, lower abs main |
| Jack Knife | upper abs, lower abs main; front delt supporting |
| Jumping Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius supporting |
| Landmine 180 | upper abs, lower abs main; front delt supporting |
| Landmine Squat and Press | vastus lateralis, vastus medialis, front delt main; rectus femoris, side delt, gluteus maximus, triceps lateral head, triceps medial head supporting |
| Lateral Band Walks | gluteus medius main; gluteus maximus supporting |
| Lateral Leg Raises | gluteus medius main; gluteus maximus supporting |
| Lateral Squat | vastus lateralis, vastus medialis, adductor magnus main; rectus femoris, short adductors, gluteus maximus, gluteus medius supporting |
| Low Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Lying Neck Extension | upper traps supporting |
| Negative Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| One Arm Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Overhead Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, front delt, side delt supporting |
| Overhead Plate Raise | front delt main; upper traps supporting; side delt minor |
| Partial Glute Bridge | gluteus maximus main; biceps femoris supporting |
| Plank Push Up | mid chest, upper abs main; upper chest, lower chest, lower abs, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Plate Press | mid chest main; front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Svend Press | mid chest main; front delt supporting |
| Push Up - Close Grip | triceps lateral head, triceps long head, mid chest main; triceps medial head, upper chest, lower chest, front delt supporting |
| Push Up - Wide Grip | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Reverse Fly Single Arm | rear delt, rhomboids main; side delt minor |
| Ring Dip | lower chest, triceps long head, triceps lateral head main; mid chest, triceps medial head, front delt supporting |
| Ring Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Ring Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Seated Row - Bar Grip | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Seated Triceps Press | triceps long head main; triceps medial head supporting |
| Shoulder Taps | front delt, upper abs main; side delt, lower abs supporting |
| Single Arm Cable Crossover | mid chest main; lower chest, front delt supporting |
| Single Arm Curl | biceps long head, biceps short head main; brachialis supporting |
| Single Arm Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting |
| Spiderman | upper abs, lower abs main |
| Sternum Pull Up | lower lats, rhomboids main; upper lats, teres major, brachialis, biceps long head supporting |
| Sumo Squat | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, short adductors supporting |
| Toe Touch | upper abs main; lower abs supporting |

### Timed: logged as seconds, with a weight where one is held

| Movement | Heads |
|---|---|
| Plank | upper abs, lower abs main |
| Side Plank | upper abs supporting |
| Reverse Plank | gluteus maximus main |
| Hollow Hold | upper abs, lower abs main |
| L Sit | lower abs main; upper abs, triceps lateral head, triceps medial head supporting |
| Wall Sit | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus supporting |
| Dead Hang | forearm flexors main; forearm extensors, lower lats supporting |
| Farmer's Walk | forearm flexors, upper traps main; forearm extensors, middle traps supporting |
| Front Lever Hold | lower lats, upper abs, lower abs main; upper lats supporting |
| Handstand Hold | front delt main; side delt, triceps lateral head, triceps medial head supporting |

### Cardio: logged as distance and time

| Movement | Heads |
|---|---|

### More (from the openGym dataset)

| Movement | Heads |
|---|---|
| 3/4 Sit Up | upper abs main; lower abs supporting |
| 45 Degrees One Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| 45° Leg Press (side Pov) | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| 45° Side Bend | upper abs main; lower abs supporting |
| 45в° Calf Press | gastrocnemius main; soleus supporting |
| 45в° Leg Press (back Pov) | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| 45в° Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| 45в° Leg Wide Press | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, short adductors supporting; biceps femoris minor |
| Abdominal Fallout | upper abs, lower abs main |
| Advanced Windmill | upper abs, lower abs main; front delt supporting |
| Alternate Biceps Curl (with Arm Blaster) | biceps long head, biceps short head main; brachialis supporting |
| Alternate Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Alternate Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Alternate Hammer Preacher Curl | brachialis main; biceps long head supporting |
| Alternate Heel Touchers | upper abs, lower abs main |
| Alternate Lateral Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Alternate Leg Press | vastus lateralis, vastus medialis main; rectus femoris, adductor magnus, gluteus maximus supporting; biceps femoris minor |
| Alternate Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Alternate Seated Hammer Curl | brachialis main; biceps long head supporting |
| Alternate Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Alternate Side Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternate Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Alternating Arm Ups | lower lats main; upper lats, front delt supporting |
| Alternating Bicep Curl with Leg Raised on Exercise Ball | biceps long head, biceps short head main; brachialis, front delt supporting |
| Alternating Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Alternating Hang Clean | forearm flexors main; forearm extensors, front delt, upper traps supporting |
| Alternating Narrow Grip Seated Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Alternating Press on Floor | mid chest main; upper chest, lower chest, front delt, side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternating Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternating Renegade Row | rhomboids, lower lats, middle traps main; teres major, upper lats, rear delt supporting |
| Alternating Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Alternating Seated Bicep Curl on Exercise Ball | biceps long head, biceps short head main; brachialis supporting |
| Alternating V Up | upper abs, lower abs main |
| Anti Gravity Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Archer Pull Up | upper lats main; lower lats, brachialis, biceps long head supporting |
| Arm Slingers Hanging Bent Knee Legs | upper abs, lower abs main; front delt, rhomboids supporting |
| Arm Slingers Hanging Straight Legs | upper abs, lower abs main; front delt, rhomboids supporting |
| Arnold Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Around Pullover | mid chest main; lower chest, triceps long head, lower lats supporting |
| Assisted Chin Up | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Assisted Inverse Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Assisted Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| Assisted Wheel Rollerout | upper abs, lower abs main |
| Back Extension on Exercise Ball | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Extension with Arms Extended | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Extension with Hands Behind Head | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Extension with Knees Off Ground | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Extension with Rotation | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Back Lever | rhomboids main; teres major, brachialis, biceps long head supporting |
| Back Shrug | upper traps main; side delt supporting |
| Backward Jump | vastus lateralis, vastus medialis main; rectus femoris, biceps femoris, gluteus maximus supporting |
| Balance Board | vastus lateralis, vastus medialis main; rectus femoris, biceps femoris, gluteus maximus supporting |
| Bar Lateral Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Battling Ropes | front delt, side delt main |
| Bench Dip (knees Bent) | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Bench Dip on Floor | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Bench Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Bench Front Squat | vastus lateralis, vastus medialis main; rectus femoris, adductor magnus, gluteus maximus supporting; biceps femoris minor |
| Bench Hip Extension | gluteus maximus main; biceps femoris supporting |
| Bench Pull Ups | upper lats, lower lats main; brachialis, biceps long head supporting |
| Bench Seated Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Bench Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting; biceps femoris minor |
| Bench Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Bent Arm Pullover | lower lats main; upper lats, triceps long head, mid chest supporting |
| Bent Knee Good Morning | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Bent Over Hip Extension | gluteus maximus main; biceps femoris supporting |
| Bent Over Row with V Bar | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Bent Over Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Bent Press | upper abs, lower abs main; front delt, side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Bicep Curl Lunge with Bowling Motion | biceps long head, biceps short head main; brachialis, front delt supporting |
| Bicep Curl on Exercise Ball with Leg Raised | biceps long head, biceps short head main; brachialis, front delt supporting |
| Bicep Curl with Stork Stance | biceps long head, biceps short head main; brachialis supporting |
| Bicep Curl | biceps long head, biceps short head main; brachialis supporting |
| Biceps Curl (with Arm Blaster) | biceps long head, biceps short head main; brachialis supporting |
| Biceps Curl (with Arm Blaster) | biceps long head, biceps short head main; brachialis supporting |
| Biceps Curl (with Arm Blaster) | biceps long head, biceps short head main; brachialis supporting |
| Biceps Curl Reverse | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Biceps Curl Squat | biceps long head, biceps short head main; brachialis supporting |
| Biceps Curl V Sit on Bosu Ball | biceps long head, biceps short head main; brachialis, front delt supporting |
| Biceps Leg Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Biceps Narrow Pull Ups | biceps long head, biceps short head main; rear delt minor |
| Biceps Pull Up | biceps long head, biceps short head main; rear delt minor |
| Bicycle Crunch | upper abs, lower abs main |
| Bottoms Up Clean From the Hang Position | brachialis main; biceps long head, front delt supporting |
| Bottoms Up | upper abs, lower abs main |
| Box Jump Down with One Leg Stabilization | gastrocnemius main; soleus, vastus lateralis, vastus medialis, biceps femoris, gluteus maximus, gluteus medius supporting |
| Bridge Mountain Climber (cross Body) | lower abs main; upper abs, gluteus maximus, vastus lateralis, vastus medialis, biceps femoris, front delt supporting |
| Butt Ups | upper abs, lower abs main |
| Calf Press on Leg Press | gastrocnemius main; soleus supporting |
| Cambered Bar Lying Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Captains Chair Straight Leg Raise | lower abs main; upper abs supporting |
| Catch and Overhead Throw | lower lats main; upper lats, front delt supporting |
| Chair Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting; biceps femoris minor |
| Chest Dip (kneeling) | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| Chest Dip (on Dip Pull Up Cage) | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| Chest Dip on Straight Bar | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| Chest Pass | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Chest Push From 3 Point Stance | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Chest Push Multiple Response | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Chest Push Single Response | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Chest Push with Run Release | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Chin Ups (narrow Parallel Grip) | rhomboids main; teres major, biceps long head, biceps short head supporting |
| Clean Grip Front Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris, inner hamstrings minor |
| Clean | gluteus maximus main; biceps femoris, inner hamstrings, vastus lateralis, vastus medialis supporting |
| Clock Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Close Grip Bench Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Close Grip Chin Up on Dip Cage | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Close Grip Chin Up | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Close Grip Curl | biceps long head, biceps short head main; brachialis supporting |
| Close Grip Curl | biceps long head, biceps short head main; brachialis supporting |
| Close Grip Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Close Grip Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt, side delt supporting |
| Close Grip Pulldown | lower lats main; upper lats, brachialis, biceps long head supporting |
| Close Grip Push Up (on Knees) | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Close Grip Push Up | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Close Grip Push Up | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Closer Hack Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Cocoons | lower abs main; upper abs supporting |
| Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Concentration Extension (on Knee) | triceps lateral head, triceps long head main; triceps medial head supporting |
| Contralateral Forward Lunge | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Crab Twist Toe Touch | upper abs main; lower abs supporting |
| Cross Over Lateral Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Cross Over Revers Fly | rear delt main; rhomboids, middle traps supporting; side delt minor |
| Cross Over Variation | mid chest main; upper chest, lower chest, front delt, triceps lateral head, triceps medial head supporting |
| Crunch (full Range Hands Behind Head) | upper abs main; lower abs supporting |
| Crunch (hands Overhead) | upper abs main; lower abs supporting |
| Crunch (on Stability Ball) | upper abs main; lower abs supporting |
| Crunch (on Stability Ball, Arms Straight) | upper abs main; lower abs supporting |
| Crunch Floor | upper abs main; lower abs supporting |
| Curl Up | upper abs main; lower abs supporting |
| Curl | biceps long head, biceps short head main; brachialis supporting |
| Curl | biceps long head, biceps short head main; brachialis supporting |
| Curl | biceps long head, biceps short head main; brachialis supporting |
| Curtsey Squat | vastus lateralis, vastus medialis, gluteus medius, gluteus maximus main; rectus femoris, biceps femoris supporting |
| Deadlift | gluteus maximus main; biceps femoris, inner hamstrings, vastus lateralis, vastus medialis supporting |
| Deadlift | gluteus maximus main; biceps femoris, inner hamstrings, vastus lateralis, vastus medialis supporting |
| Decline Bent Arm Pullover | lower lats main; upper lats, triceps long head, lower chest supporting |
| Decline Close Grip Bench Press | triceps lateral head, triceps long head main; triceps medial head, lower chest supporting; front delt minor |
| Decline Close Grip Face Press | triceps lateral head, triceps long head main; triceps medial head, lower chest supporting; front delt minor |
| Decline Close Grip to Skull Press | triceps lateral head, triceps long head main; triceps medial head, lower chest supporting; front delt minor |
| Decline Fly | lower chest main; mid chest supporting; front delt, triceps long head minor |
| Decline Fly | lower chest main; mid chest supporting; front delt minor |
| Decline Hammer Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Decline One Arm Fly | lower chest main; mid chest supporting; front delt minor |
| Decline One Arm Hammer Press | triceps lateral head, triceps long head main; triceps medial head, lower chest supporting; front delt minor |
| Decline One Arm Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Decline Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Decline Pullover | lower chest main; mid chest, triceps long head supporting; front delt minor |
| Decline Reverse Grip Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Decline Seated Wide Grip Row | rhomboids, upper lats, middle traps main; lower lats, brachialis, biceps long head supporting |
| Decline Shrug | upper traps main; side delt, rhomboids supporting |
| Decline Sit Up | upper abs main; lower abs supporting |
| Decline Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting; front delt minor |
| Decline Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting; front delt minor |
| Decline Twist Fly | lower chest main; mid chest supporting; front delt, triceps long head minor |
| Decline Wide Grip Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Decline Wide Grip Pullover | lower lats main; upper lats, triceps long head, lower chest supporting |
| Deep Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Dips | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Donkey Calf Raise | gastrocnemius main; soleus supporting |
| Donkey Calf Raise | gastrocnemius main; soleus supporting |
| Double Alternating Hang Clean | brachialis main; biceps long head, front delt supporting |
| Double Jerk | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Double Push Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Double Snatch | front delt main; side delt, upper traps supporting |
| Double Windmill | upper abs, lower abs main; front delt, biceps femoris supporting |
| Drag Curl | biceps long head main; biceps short head supporting |
| Drop Jump Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting; biceps femoris minor |
| Drop Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Drop Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Dumbbells Seated Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Elbow Dips | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Elbow Lift Reverse Push Up | rhomboids main; triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Elevator | rhomboids main; teres major, front delt, upper traps supporting |
| Extended Range One Arm Press on Floor | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt, side delt supporting |
| Farmers Walk | forearm flexors, upper traps main; forearm extensors, middle traps supporting |
| Figure 8 | upper abs, lower abs main; front delt supporting |
| Finger Curls | forearm flexors main |
| Finger Curls | forearm flexors main |
| Fixed Back Close Grip Pulldown | lower lats main; upper lats, brachialis, biceps long head supporting |
| Fixed Back Underhand Pulldown | lower lats main; upper lats, biceps long head, biceps short head, teres major supporting; rear delt minor |
| Flag | upper abs, lower abs main; front delt supporting |
| Flexion Leg Sit Up (bent Knee) | upper abs main; lower abs supporting |
| Flexion Leg Sit Up (straight Arm) | upper abs main; lower abs, vastus lateralis, vastus medialis supporting |
| Floor Calf Raise | gastrocnemius main; soleus supporting |
| Floor Fly (with Barbell) | mid chest main; upper chest, front delt supporting; triceps long head minor |
| Floor Seated Wide Grip Row | rhomboids, upper lats, middle traps main; lower lats, brachialis, biceps long head supporting |
| Fly on Exercise Ball | mid chest main; upper chest, front delt supporting; triceps long head minor |
| Fly | mid chest main; upper chest, front delt supporting |
| Forward Angled Calf Raise | gastrocnemius main; soleus supporting |
| Forward Jump | vastus lateralis, vastus medialis main; rectus femoris, biceps femoris, gluteus maximus supporting |
| Forward Lunge Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Forward Raise | front delt main; triceps lateral head, triceps medial head supporting; side delt minor |
| Frankenstein Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| French Press on Exercise Ball | triceps long head main; triceps medial head, front delt, side delt supporting |
| Frog Crunch | upper abs main; lower abs supporting |
| Frog Planche | upper abs, lower abs main; front delt, mid chest, triceps long head, triceps lateral head, triceps medial head supporting |
| Front Chest Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Front Lateral Raise | front delt main; upper traps, rhomboids supporting; side delt minor |
| Front Lever Reps | rhomboids main; teres major, front delt supporting |
| Front Lever | upper abs, lower abs main; lower lats, front delt supporting |
| Front Plank with Twist | upper abs, lower abs main; front delt supporting |
| Front Plank | upper abs, lower abs main; front delt supporting |
| Front Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Front Raise and Pullover | mid chest main; lower chest, front delt, triceps long head supporting |
| Front Raise | front delt main; brachialis, biceps long head supporting; side delt minor |
| Front Shoulder Raise | front delt main; upper traps, brachialis, biceps long head supporting; side delt minor |
| Front Squat (clean Grip) | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris, inner hamstrings minor |
| Full Can Lateral Raise | side delt main; upper traps supporting; front delt minor |
| Full Maltese | upper abs, lower abs main; front delt, mid chest supporting |
| Full Planche Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Full Planche | upper abs, lower abs main; front delt, mid chest, triceps long head, triceps lateral head, triceps medial head supporting |
| Full Squat (back Pov) | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Full Squat (side Pov) | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Full Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Full Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Full Zercher Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Gironda Sternum Chin | lower lats main; upper lats, biceps long head, biceps short head, rhomboids, front delt supporting |
| Glute Bridge March | gluteus maximus main; biceps femoris, rectus femoris supporting |
| Gorilla Chin | upper abs, lower abs main; biceps long head, biceps short head supporting |
| Gripless Shrug | upper traps main; side delt supporting |
| Gripper Hands | forearm flexors main; brachialis, biceps long head, triceps lateral head, triceps medial head supporting |
| Groin Crunch | upper abs main; lower abs supporting |
| Guillotine Bench Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Hack Calf Raise | gastrocnemius main; soleus supporting |
| Hack One Leg Calf Raise | gastrocnemius main; soleus supporting |
| Hack Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Hammer Curl (with Rope) | brachialis main; biceps long head supporting |
| Hammer Curl on Exercise Ball | brachialis main; biceps long head supporting |
| Hammer Curl | brachialis main; biceps long head supporting |
| Hammer Curls (with Arm Blaster) | brachialis main; biceps long head supporting |
| Hammer Grip Preacher Curl | brachialis main; biceps long head supporting |
| Hands Bike | mid chest main; upper chest, lower chest, triceps lateral head, triceps medial head, front delt supporting |
| Handstand | triceps lateral head main; triceps medial head, front delt supporting |
| Hang Clean | biceps femoris, inner hamstrings main; gluteus maximus, vastus lateralis, vastus medialis supporting |
| Hanging Knee Raise with Throw Down | lower abs main; upper abs supporting |
| Hanging Knee Raise | lower abs main; upper abs supporting |
| Hanging Leg Hip Raise | lower abs main; upper abs supporting |
| Hanging Leg Hip Raise | lower abs main; upper abs supporting |
| Hanging Oblique Knee Raise | lower abs main; upper abs supporting |
| Hanging Pike | lower abs main; upper abs, front delt supporting |
| Hanging Straight Leg Hip Raise | lower abs main; upper abs supporting |
| Hanging Straight Leg Raise | lower abs main; upper abs supporting |
| Hanging Straight Twisting Leg Hip Raise | lower abs main; upper abs supporting |
| High Bar Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| High Curl | biceps long head, biceps short head main; brachialis supporting |
| High Pulley Overhead Tricep Extension | triceps long head main; triceps medial head, front delt supporting |
| High Row (kneeling) | rhomboids, upper lats, middle traps main; teres major, lower lats, brachialis, biceps long head, rear delt supporting |
| High Row | rhomboids, upper lats, middle traps main; teres major, lower lats, brachialis, biceps long head, rear delt supporting |
| Hip Adduction | short adductors, adductor magnus main; gluteus maximus, vastus lateralis, vastus medialis supporting |
| Hip Lift | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Hip Raise (bent Knee) | lower abs main; upper abs, gluteus maximus, biceps femoris supporting |
| Hip Raise | lower abs main; upper abs, gluteus maximus, biceps femoris supporting |
| Horizontal One Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Horizontal Pallof Press | upper abs, lower abs main; gluteus maximus supporting |
| Hug Keens to Chest | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Hug | front delt, mid chest supporting |
| Hyght Dumbbell Fly | mid chest main; upper chest, front delt supporting |
| Hyperextension (on Bench) | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Hyperextension (on Stability Ball) | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Impossible Dips | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Inchworm | upper abs, lower abs main; front delt, biceps femoris supporting |
| Incline Alternate Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Bench Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, front delt supporting |
| Incline Biceps Curl | biceps long head main; biceps short head supporting |
| Incline Breeding | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Close Grip Bench Press | triceps lateral head, triceps long head main; triceps medial head, upper chest, front delt supporting |
| Incline Close Grip Push Up | triceps lateral head, triceps long head main; triceps medial head, lower chest supporting; front delt minor |
| Incline Fly (on Stability Ball) | upper chest main; mid chest, front delt supporting; triceps long head minor |
| Incline Fly on Exercise Ball | upper chest main; mid chest, front delt supporting |
| Incline Fly | upper chest main; mid chest, front delt supporting; triceps long head minor |
| Incline Fly | upper chest main; mid chest, front delt supporting |
| Incline Hammer Curl | biceps long head main; biceps short head supporting |
| Incline Hammer Press on Exercise Ball | triceps lateral head, triceps long head main; triceps medial head, upper chest, front delt supporting |
| Incline Hammer Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Inner Biceps Curl | biceps long head main; biceps short head supporting |
| Incline Leg Hip Raise (leg Straight) | lower abs main; upper abs supporting |
| Incline One Arm Fly on Exercise Ball | upper chest main; mid chest, front delt supporting |
| Incline One Arm Fly | upper chest main; mid chest, front delt supporting; triceps long head minor |
| Incline One Arm Hammer Press on Exercise Ball | triceps lateral head, triceps long head main; triceps medial head, front delt, upper chest supporting |
| Incline One Arm Hammer Press | triceps lateral head, triceps long head main; triceps medial head, front delt, upper chest supporting |
| Incline One Arm Lateral Raise | side delt main; upper traps, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Incline One Arm Press on Exercise Ball | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline One Arm Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Palm in Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Press on Exercise Ball | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Push Up (on Box) | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Incline Push Up Depth Jump | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Incline Pushdown | lower lats main; upper lats, triceps lateral head, front delt supporting |
| Incline Raise | front delt main; side delt, upper traps, triceps long head, triceps lateral head, triceps medial head supporting |
| Incline Rear Lateral Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Incline Reverse Grip Press | triceps lateral head, triceps long head main; triceps medial head, upper chest, front delt supporting |
| Incline Reverse Grip Press | upper chest main; mid chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Incline Reverse Grip Push Up | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Incline Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Incline Scapula Push Up | lower chest supporting; front delt minor |
| Incline Shoulder Raise | upper chest main; mid chest, front delt, upper traps supporting |
| Incline Shoulder Raise | upper chest main; mid chest, front delt, upper traps supporting |
| Incline Shoulder Raises | upper chest main; mid chest, front delt, upper traps supporting |
| Incline Shrug | upper traps main; side delt supporting |
| Incline Side Plank | upper abs main; lower abs, front delt supporting |
| Incline T Raise | rear delt main; upper traps, rhomboids supporting; side delt minor |
| Incline Tricep Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Incline Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Incline Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Incline Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Incline Twisted Flyes | upper chest main; mid chest, front delt supporting; triceps long head minor |
| Incline Twisting Sit Up | upper abs main; lower abs supporting |
| Incline Two Arm Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Incline Y Raise | rhomboids main; side delt supporting |
| Inverse Leg Curl (bench Support) | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Inverse Leg Curl (on Pull Up Cable Machine) | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Inverted Row Bent Knees | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Inverted Row on Bench | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Inverted Row with Straps | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Iron Cross | front delt main; side delt, triceps lateral head, triceps medial head, mid chest supporting |
| Isometric Chest Squeeze | mid chest main; triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Isometric Wipers | mid chest main; upper chest, lower chest, front delt, triceps lateral head, triceps medial head supporting |
| Jack Knife Sit Up | upper abs, lower abs main |
| Janda Sit Up | upper abs main; lower abs supporting |
| Jefferson Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris, inner hamstrings minor |
| Jm Bench Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Jm Bench Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Judo Flip | upper abs, lower abs main; front delt supporting |
| Jump Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting; biceps femoris minor |
| Kick Out Sit | biceps femoris, inner hamstrings main; vastus lateralis, vastus medialis, gluteus maximus supporting |
| Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Kickbacks on Exercise Ball | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting; rhomboids minor |
| Kipping Muscle Up | upper lats main; lower lats, biceps long head, biceps short head, triceps lateral head, triceps medial head, front delt supporting |
| Knee Touch Crunch | upper abs main; lower abs supporting |
| Kneeling Bicep Curl Exercise Ball | biceps long head, biceps short head main; brachialis supporting |
| Kneeling Jump Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting; biceps femoris minor |
| Kneeling Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Kneeling One Arm Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Kneeling Step with Swing | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Kneeling Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt, mid chest supporting |
| Kneeling Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Kneeling Twist | upper abs main; lower abs supporting |
| Kneeling Twisting Crunch | upper abs main; lower abs supporting |
| Korean Dips | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| L Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| L Sit on Floor | lower abs main; upper abs supporting |
| Landmine 180 | upper abs, lower abs main; vastus lateralis, vastus medialis supporting |
| Landmine Lateral Raise | side delt main; upper traps, rhomboids supporting; front delt minor |
| Lat Pulldown Full Range of Motion | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Lateral Lunge | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Lateral Pulldown (with Rope Attachment) | upper lats, lower lats main; brachialis, biceps long head supporting |
| Lateral to Front Raise | side delt main; front delt, upper traps, brachialis, biceps long head supporting |
| Lean Planche | upper abs, lower abs main; front delt, mid chest, triceps long head, triceps lateral head, triceps medial head supporting |
| Left Hook. Boxing | front delt, side delt main; brachialis, biceps long head, triceps lateral head, triceps medial head supporting |
| Leg Extension | rectus femoris, vastus lateralis, vastus medialis main; biceps femoris supporting |
| Leg Press | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Leg Pull in Flat Bench | lower abs main; upper abs supporting |
| London Bridge | rhomboids main; teres major, front delt, brachialis, biceps long head supporting |
| Low Bar Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Low Bar Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Low Fly | mid chest main; upper chest, front delt supporting; triceps long head minor |
| Low Glute Bridge on Floor | gluteus maximus main; biceps femoris supporting |
| Low Seated Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Lower Back Curl | gluteus maximus, biceps femoris, inner hamstrings supporting |
| Lunge Pass Through | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Lunge with Bicep Curl | biceps long head, biceps short head main; brachialis, vastus lateralis, vastus medialis, biceps femoris, inner hamstrings supporting |
| Lunge with Jump | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Lunge with Swing | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris, inner hamstrings supporting |
| Lunge with Twist | upper abs main; lower abs, vastus lateralis, vastus medialis, gluteus maximus, gluteus medius, biceps femoris supporting |
| Lying Alternate Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Back of the Head Tricep Extension | triceps long head main; triceps medial head, front delt supporting |
| Lying Bent Arms Pullover | lower lats main; upper lats, triceps long head, mid chest supporting |
| Lying Bicep Curl | biceps long head, biceps short head main; brachialis supporting |
| Lying Calf Press | gastrocnemius main; soleus supporting |
| Lying Close Grip Curl | biceps long head, biceps short head main; brachialis supporting |
| Lying Close Grip Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt, side delt supporting |
| Lying Close Grip Triceps Extension Behind Head | triceps long head main; triceps medial head, front delt supporting |
| Lying Close Grip Triceps Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Elbow Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt, side delt supporting |
| Lying Elbow to Knee | upper abs, lower abs main |
| Lying Extension (across Face) | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Extension Pullover (with Rope Attachment) | lower lats main; upper lats, triceps long head, front delt supporting |
| Lying Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying External Shoulder Rotation | front delt, triceps lateral head, triceps medial head supporting |
| Lying Femoral | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Lying Fly | mid chest main; upper chest, front delt supporting; triceps long head minor |
| Lying Hammer Press | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt, side delt supporting |
| Lying Hip Internal Rotation | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Lying Leg Hip Raise | lower abs main; upper abs supporting |
| Lying Leg Raise Flat Bench | lower abs main; upper abs supporting |
| Lying Leg Raise with Lateral Throw Down | lower abs main; upper abs supporting |
| Lying Leg Raise with Throw Down | lower abs main; upper abs, vastus lateralis, vastus medialis supporting |
| Lying Lifting (on Hip) | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Lying One Arm Deltoid Rear | rear delt main; middle traps, teres major, rhomboids supporting; side delt minor |
| Lying One Arm Press | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt, side delt supporting |
| Lying One Arm Pronated Triceps Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying One Arm Rear Lateral Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Lying One Arm Supinated Triceps Extension | triceps long head main; triceps lateral head, triceps medial head supporting |
| Lying Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Lying Pronation on Floor | forearm extensors main; brachialis, biceps long head, triceps long head, triceps lateral head, triceps medial head supporting |
| Lying Pronation | forearm extensors main; brachialis, biceps long head, front delt supporting |
| Lying Pullover on Exercise Ball | mid chest main; lower chest, triceps long head, front delt, rhomboids supporting |
| Lying Rear Delt Row | rhomboids main; rear delt, brachialis, biceps long head supporting |
| Lying Rear Lateral Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Lying Single Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Lying Straight Leg Raise | lower abs main; upper abs supporting |
| Lying Supination on Floor | forearm extensors main; biceps long head, biceps short head, front delt supporting |
| Lying Supination | forearm extensors main; biceps long head, biceps short head, front delt supporting |
| Lying Supine Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Lying Supine Curl | biceps long head, biceps short head main; brachialis supporting |
| Lying Triceps Extension Skull Crusher | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Triceps Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Triceps Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Lying Two One Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus, gluteus medius supporting |
| Lying Wide Curl | biceps long head, biceps short head main; brachialis supporting |
| Lying on Floor Rear Delt Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Machine Inner Chest Press | mid chest main; triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| March Sit (wall) | gluteus maximus main; rectus femoris, biceps femoris supporting |
| Middle Fly | mid chest main; upper chest, front delt supporting; triceps long head minor |
| Military Press | front delt main; side delt, triceps lateral head, triceps medial head, mid chest supporting |
| Mixed Grip Chin Up | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Modified Push Up to Lower Arms | forearm flexors main; forearm extensors, triceps long head, triceps lateral head, triceps medial head, mid chest, front delt supporting |
| Monster Walk | gluteus medius main; gluteus maximus, biceps femoris, vastus lateralis, vastus medialis supporting |
| Motion Russian Twist | upper abs main; lower abs supporting |
| Muscle Up (on Bar) | upper lats main; lower lats, biceps long head, biceps short head, triceps lateral head, triceps medial head, front delt supporting |
| Muscle Up (on Vertical Bar) | upper lats main; lower lats, biceps long head, biceps short head, triceps lateral head, triceps medial head supporting |
| Muscle Up | upper lats main; lower lats, biceps long head, biceps short head, triceps lateral head, triceps medial head, front delt, lower chest supporting |
| Narrow Grip Seated Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Narrow Push Up on Exercise Ball | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Narrow Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head, rear delt supporting |
| Narrow Stance Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Negative Crunch | upper abs main; lower abs supporting |
| Neutral Grip Bench Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Oblique Crunches Floor | upper abs main; lower abs supporting |
| On the Wall Calf Raise (tennis Ball Between Ankles) | gastrocnemius main; soleus supporting |
| On the Wall Calf Raise (tennis Ball Between Knees) | gastrocnemius main; soleus supporting |
| On the Wall Calf Raise | gastrocnemius main; soleus supporting |
| One Arm Against Wall | lower lats main; upper lats, front delt, triceps lateral head, triceps medial head supporting |
| One Arm Bench Fly | mid chest main; upper chest, front delt supporting |
| One Arm Bent Over Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| One Arm Bent Over Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| One Arm Bent Over Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| One Arm Chest Fly on Exercise Ball | mid chest main; upper chest, front delt supporting; triceps long head minor |
| One Arm Chin Up | lower lats main; upper lats, biceps long head, biceps short head supporting |
| One Arm Clean and Jerk | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| One Arm Concentration Curl (on Stability Ball) | biceps long head, biceps short head main; brachialis supporting |
| One Arm Curl | biceps long head, biceps short head main; brachialis supporting |
| One Arm Decline Chest Fly | lower chest main; mid chest supporting; front delt, triceps long head minor |
| One Arm Decline Chest Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| One Arm Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| One Arm Floor Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| One Arm Floor Press | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| One Arm Fly on Exercise Ball | mid chest main; upper chest, front delt supporting; triceps long head minor |
| One Arm Fly on Exercise Ball | mid chest main; upper chest, front delt supporting; triceps long head minor |
| One Arm French Press on Exercise Ball | triceps long head main; triceps medial head, front delt, side delt supporting |
| One Arm Hammer Preacher Curl | brachialis main; biceps long head supporting |
| One Arm Hammer Press on Exercise Ball | triceps lateral head, triceps long head main; triceps medial head, front delt, side delt, mid chest supporting |
| One Arm Incline Chest Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| One Arm Incline Fly on Exercise Ball | upper chest main; mid chest, front delt supporting; triceps long head minor |
| One Arm Incline Press on Exercise Ball | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| One Arm Incline Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| One Arm Jerk | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| One Arm Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| One Arm Lateral Bent Over | mid chest main; upper chest, lower chest, front delt, middle traps supporting |
| One Arm Lateral High Row | rhomboids, upper lats main; teres major, lower lats, middle traps, brachialis, biceps long head, rear delt supporting |
| One Arm Lateral Raise with Support | side delt main; upper traps supporting; front delt minor |
| One Arm Lateral Raise | side delt main; upper traps, triceps lateral head, triceps medial head supporting; front delt minor |
| One Arm Lateral Raise | side delt main; upper traps, triceps lateral head, triceps medial head supporting; front delt minor |
| One Arm Lateral Wide Pulldown | upper lats main; lower lats, brachialis, biceps long head, teres major supporting; rear delt minor |
| One Arm Military Press to the Side | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| One Arm Overhead Biceps Curl | biceps long head, biceps short head main; brachialis, front delt supporting |
| One Arm Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| One Arm Press on Exercise Ball | mid chest main; upper chest, lower chest, front delt, side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| One Arm Press on Exercise Ball | mid chest main; upper chest, lower chest, front delt, side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| One Arm Prone Curl | biceps long head, biceps short head main; brachialis supporting |
| One Arm Prone Hammer Curl | brachialis main; biceps long head supporting |
| One Arm Pulldown | upper lats, lower lats main; brachialis, biceps long head supporting |
| One Arm Pullover on Exercise Ball | mid chest main; lower chest, triceps long head, lower lats, teres major, rhomboids supporting |
| One Arm Push Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| One Arm Reverse Fly (with Support) | rear delt main; middle traps, rhomboids supporting; side delt minor |
| One Arm Reverse Grip Press | upper chest main; mid chest, triceps long head, triceps lateral head, triceps medial head, front delt, side delt supporting |
| One Arm Reverse Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| One Arm Reverse Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| One Arm Reverse Spider Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| One Arm Reverse Wrist Curl | forearm extensors main |
| One Arm Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| One Arm Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| One Arm Seated Bicep Curl on Exercise Ball | biceps long head, biceps short head main; brachialis supporting |
| One Arm Seated Hammer Curl | brachialis main; biceps long head supporting |
| One Arm Seated Neutral Wrist Curl | forearm flexors, forearm extensors, brachioradialis main |
| One Arm Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| One Arm Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| One Arm Side Deadlift | gluteus maximus main; biceps femoris, inner hamstrings, vastus lateralis, vastus medialis supporting |
| One Arm Single Leg Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| One Arm Slam (with Medicine Ball) | upper abs main; lower abs, front delt, teres major, rhomboids supporting |
| One Arm Snatch | front delt main; side delt, upper traps supporting |
| One Arm Snatch | gluteus maximus main; biceps femoris, inner hamstrings, vastus lateralis, vastus medialis supporting |
| One Arm Snatch | front delt main; side delt, upper traps supporting |
| One Arm Standing Curl | biceps long head, biceps short head main; brachialis supporting |
| One Arm Standing Hammer Curl | brachialis main; biceps long head supporting |
| One Arm Standing Low Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head, rear delt supporting |
| One Arm Straight Back High Row (kneeling) | rhomboids, upper lats main; teres major, lower lats, middle traps, brachialis, biceps long head, rear delt supporting |
| One Arm Towel Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| One Arm Tricep Pushdown | triceps lateral head main; triceps medial head supporting |
| One Arm Triceps Extension (on Bench) | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| One Arm Twisting Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| One Arm Twisting Seated Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head, rear delt supporting |
| One Arm Upright Row | side delt main; front delt, upper traps, brachialis, biceps long head supporting |
| One Arm Wrist Curl | forearm flexors main; biceps long head, biceps short head supporting |
| One Arm Zottman Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| One Hand Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| One Leg Calf Press on Leg Press | gastrocnemius main; soleus supporting |
| One Leg Donkey Calf Raise | gastrocnemius main; soleus supporting |
| One Leg Floor Calf Raise | gastrocnemius main; soleus supporting |
| One Leg Floor Calf Raise | gastrocnemius main; soleus supporting |
| One Leg Fly on Exercise Ball | mid chest main; upper chest, front delt supporting; triceps long head minor |
| One Leg Prone Lower Body Rotation | gluteus maximus main; gluteus medius, biceps femoris, vastus lateralis, vastus medialis supporting |
| One Leg Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| One Leg Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| One Legged Diagonal Kick Hamstring Curl | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Otis Up | upper abs, lower abs main |
| Outside Leg Kick Push Up | gluteus maximus main; vastus lateralis, vastus medialis, biceps femoris supporting |
| Over Bench Neutral Wrist Curl | forearm flexors, forearm extensors, brachioradialis main |
| Over Bench One Arm Neutral Wrist Curl | forearm flexors, forearm extensors, brachioradialis main |
| Over Bench One Arm Reverse Wrist Curl | forearm extensors main; biceps long head, biceps short head supporting |
| Over Bench One Arm Wrist Curl | forearm flexors main; biceps long head, biceps short head, front delt supporting |
| Over Bench Revers Wrist Curl | forearm flexors main; biceps long head, biceps short head supporting |
| Over Bench Wrist Curl | forearm flexors main; biceps long head, biceps short head supporting |
| Overhand Triceps Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Overhead Crunch (on Stability Ball) | upper abs main; lower abs supporting |
| Overhead Curl on Exercise Ball | biceps long head, biceps short head main; brachialis, front delt supporting |
| Overhead Slam | rhomboids main; teres major, front delt supporting |
| Overhead Triceps Extension (rope Attachment) | triceps long head main; triceps medial head, front delt supporting |
| Palm Rotational Bent Over Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Palm Rotational Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Palms Down Wrist Curl Over a Bench | forearm flexors main; biceps long head, biceps short head supporting |
| Palms Up Wrist Curl Over a Bench | forearm flexors main; biceps long head, biceps short head, front delt supporting |
| Palms in Incline Bench Press | triceps lateral head, triceps long head main; triceps medial head, upper chest, front delt supporting |
| Parallel Close Grip Pull Up | lower lats main; upper lats, brachialis, biceps long head supporting |
| Peacher Hammer Curl | brachialis main; biceps long head supporting |
| Pelvic Tilt Into Bridge | gluteus maximus main; biceps femoris supporting |
| Pelvic Tilt | lower abs main; upper abs supporting |
| Pike Push Up | upper chest main; mid chest, front delt, triceps lateral head, triceps medial head supporting |
| Pike to Cobra Push Up | gluteus maximus main; front delt, triceps lateral head, triceps medial head supporting |
| Pin Presses | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Pirate Supper Legs | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Pistol Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Plyo Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Plyo Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Plyo Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting; biceps femoris minor |
| Posterior Step to Overhead Reach | upper abs, lower abs main; gluteus maximus, biceps femoris, vastus lateralis, vastus medialis, front delt supporting |
| Potty Squat with Support | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Potty Squat | upper abs, lower abs main; vastus lateralis, vastus medialis, gluteus maximus supporting |
| Power Point Plank | upper abs, lower abs main; front delt, triceps long head, triceps lateral head, triceps medial head, gluteus maximus supporting |
| Preacher Curl Over Exercise Ball | biceps long head, biceps short head main; brachialis supporting |
| Press Sit Up | upper abs main; lower abs, front delt, side delt, mid chest supporting |
| Press on Exercise Ball | mid chest main; upper chest, lower chest, front delt, side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Press on Exercise Ball | mid chest main; upper chest, lower chest, front delt, side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Pronate Grip Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting |
| Prone Hamstring | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Prone Incline Curl | biceps long head main; biceps short head supporting |
| Prone Incline Curl | biceps long head main; biceps short head supporting |
| Prone Incline Hammer Curl | biceps long head main; biceps short head supporting |
| Prone Leg Raise | gluteus maximus supporting |
| Prone Twist on Stability Ball | upper abs main; lower abs supporting |
| Pull Through (with Rope) | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Pull Through | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Pull in (on Stability Ball) | upper abs, lower abs main |
| Pulldown (pro Lat Bar) | upper lats, lower lats main; brachialis, biceps long head supporting |
| Pulldown Bicep Curl | biceps long head, biceps short head main; brachialis supporting |
| Pulldown | upper lats, lower lats main; brachialis, biceps long head supporting |
| Pullover Hip Extension on Exercise Ball | mid chest main; lower chest, triceps lateral head, triceps medial head, front delt supporting |
| Pullover on Exercise Ball | mid chest main; lower chest, triceps long head, lower lats supporting |
| Pullover to Press | lower lats main; upper lats, triceps long head, mid chest, front delt supporting |
| Push Sit Up | upper abs main; lower abs, front delt, mid chest supporting |
| Push Up (on Stability Ball) | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Push Up (wall) | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Push Up Close Grip Off Dumbbell | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Push Up Inside Leg Kick | gluteus maximus main; vastus lateralis, vastus medialis, biceps femoris supporting |
| Push Up Medicine Ball | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Push Up Plus | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Push Up on Bosu Ball | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Push Up on Lower Arms | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Push Up to Side Plank | upper abs main; lower abs, front delt, mid chest, triceps long head, triceps lateral head, triceps medial head supporting |
| Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Push and Pull Bodyweight | mid chest main; upper chest, lower chest, triceps lateral head, triceps medial head, front delt supporting |
| Pushdown (with Rope Attachment) | triceps lateral head main; triceps medial head supporting |
| Pushdown | triceps lateral head main; triceps medial head supporting |
| Quads | vastus lateralis, vastus medialis main; rectus femoris, biceps femoris, gluteus maximus supporting |
| Quarter Sit Up | upper abs main; lower abs supporting |
| Raise Single Arm Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Raise | side delt main; upper traps, rhomboids supporting; front delt minor |
| Rear Decline Bridge | gluteus maximus main; biceps femoris supporting |
| Rear Delt Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Rear Delt Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Rear Delt Row (stirrups) | rear delt main; middle traps, rhomboids, brachialis, biceps long head supporting; side delt minor |
| Rear Delt Row (with Rope) | rear delt main; middle traps, rhomboids, brachialis, biceps long head supporting; side delt minor |
| Rear Delt Row | rear delt main; middle traps, rhomboids, brachialis, biceps long head supporting; side delt minor |
| Rear Delt Row_shoulder | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Rear Drive | triceps lateral head, triceps long head main; triceps medial head, front delt, rhomboids supporting |
| Rear Fly | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Rear Lateral Raise (support Head) | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Rear Lateral Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Rear Lunge | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Rear Lunge | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Rear Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| Rear Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Revers Grip Biceps Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Bench Press | upper chest main; mid chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Reverse Calf Raises | gastrocnemius main; soleus supporting |
| Reverse Close Grip Bench Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Reverse Crunch | lower abs main; upper abs supporting |
| Reverse Crunch | lower abs main; upper abs supporting |
| Reverse Decline Close Grip Bench Press | lower chest main; mid chest, triceps lateral head, triceps long head supporting; front delt minor |
| Reverse Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Reverse Grip Bent Over Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Grip Bent Over Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Grip Bent Over Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Grip Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Grip Decline Bench Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Reverse Grip Incline Bench One Arm Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head, front delt supporting |
| Reverse Grip Incline Bench Press | upper chest main; mid chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Reverse Grip Incline Bench Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Grip Incline Bench Two Arm Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Grip Lateral Pulldown | lower lats main; upper lats, biceps long head, biceps short head, teres major supporting; rear delt minor |
| Reverse Grip Machine Lat Pulldown | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Reverse Grip Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Grip Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Grip Press | upper chest main; mid chest, triceps long head, triceps lateral head, triceps medial head, front delt, side delt supporting |
| Reverse Grip Pull Up | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Reverse Grip Pushdown | triceps lateral head, triceps medial head main; triceps long head supporting |
| Reverse Grip Skullcrusher | triceps long head main; triceps lateral head, triceps medial head supporting |
| Reverse Grip Straight Back Seated High Row | rhomboids, upper lats main; teres major, lower lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Grip Triceps Pushdown (sz Bar) (with Arm Blaster) | triceps lateral head, triceps medial head main; triceps long head supporting |
| Reverse Grip Vertical Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Reverse Hyper Extension (on Stability Ball) | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Reverse Hyper on Flat Bench | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Reverse Hyperextension | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Reverse One Arm Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Plank with Leg Lift | upper abs main; lower abs, gluteus maximus, biceps femoris, front delt supporting |
| Reverse Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Preacher Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse Spider Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Reverse T Bar Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Reverse Wrist Curl | forearm extensors main |
| Rocky Pull Up Pulldown | upper lats, lower lats main; brachialis, biceps long head supporting |
| Roller Body Saw | upper abs, lower abs main; front delt, triceps lateral head, triceps medial head supporting |
| Roller Reverse Crunch | lower abs main; upper abs supporting |
| Roller Seated Shoulder Flexor Depresor Retractor | mid chest main; upper chest, lower chest, front delt, triceps lateral head, triceps medial head supporting |
| Roller Seated Single Leg Shoulder Flexor Depresor Retractor | mid chest main; upper chest, lower chest, front delt, triceps lateral head, triceps medial head supporting |
| Rollerout From Bench | upper abs, lower abs main; front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Rollerout | upper abs, lower abs main |
| Rope Climb | rhomboids main; teres major, brachialis, biceps long head, front delt supporting |
| Rope Crossover Seated Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Rope Elevated Seated Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Rope Extension Incline Bench Row | rhomboids, lower lats, middle traps main; upper lats, brachialis, biceps long head, front delt supporting |
| Rope Hammer Preacher Curl | brachialis main; biceps long head supporting |
| Rope High Pulley Overhead Tricep Extension | triceps long head main; triceps medial head, front delt supporting |
| Rope Incline Tricep Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Rope Lying on Floor Tricep Extension | triceps long head main; triceps lateral head, triceps medial head, front delt supporting |
| Rope One Arm Hammer Preacher Curl | brachialis main; biceps long head supporting |
| Rope Seated Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Rotary Calf | gastrocnemius main; soleus supporting |
| Rotation Reverse Fly | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Round Arm | front delt main; side delt, triceps lateral head, triceps medial head, rhomboids supporting |
| Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Russian Twist (legs Up) | upper abs main; lower abs supporting |
| Russian Twists (on Stability Ball) | upper abs main; lower abs supporting |
| Scapula Dips | lower traps main; middle traps, rhomboids, front delt supporting |
| Scapula Push Up | mid chest, front delt supporting |
| Scott Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Seated Alternate Front Raise | front delt main; upper traps, brachialis, biceps long head supporting; side delt minor |
| Seated Alternate Hammer Curl on Exercise Ball | brachialis main; biceps long head supporting |
| Seated Alternate Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Seated Alternate Shoulder | front delt main; side delt, triceps lateral head, triceps medial head, rhomboids supporting |
| Seated Behind Head Military Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Bench Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Seated Bent Arm Lateral Raise | side delt main; upper traps, rhomboids supporting; front delt minor |
| Seated Bent Over Alternate Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting; rhomboids minor |
| Seated Bent Over Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting; rhomboids minor |
| Seated Bicep Curl (on Stability Ball) | biceps long head, biceps short head main; brachialis supporting |
| Seated Bicep Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Biceps Curl (on Stability Ball) | biceps long head, biceps short head main; brachialis supporting |
| Seated Biceps Curl to Shoulder Press | biceps long head, biceps short head main; brachialis, front delt, side delt supporting |
| Seated Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Bradford Rocky Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Calf Press | soleus main; gastrocnemius minor |
| Seated Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Seated Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Seated Close Grip Behind Neck Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Seated Close Grip Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Close Grip Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Crunch (chest Pad) | upper abs main; lower abs supporting |
| Seated Crunch | upper abs main; lower abs supporting |
| Seated Crunch | upper abs main; lower abs supporting |
| Seated Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Curls | biceps long head, biceps short head main; brachialis supporting |
| Seated Fly | mid chest main; upper chest, front delt, middle traps supporting |
| Seated Front Raise | front delt main; upper traps, brachialis, biceps long head supporting; side delt minor |
| Seated Good Morning | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Seated Good Morning | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Seated Hammer Curl | brachialis main; biceps long head supporting |
| Seated High Row (v Bar) | upper lats main; lower lats, brachialis, biceps long head, rhomboids, teres major, middle traps, rear delt supporting |
| Seated Hip Abduction | gluteus medius main; gluteus maximus, biceps femoris supporting |
| Seated Hip Abduction | gluteus medius main; gluteus maximus, biceps femoris supporting |
| Seated Hip Adduction | short adductors, adductor magnus main; biceps femoris, gluteus maximus supporting |
| Seated Hip Internal Rotation | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Seated Inner Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Seated Leg Raise Crunch | lower abs main; upper abs supporting |
| Seated Leg Raise | lower abs main; upper abs supporting |
| Seated Neutral Wrist Curl | forearm flexors, forearm extensors, brachioradialis main |
| Seated One Arm Alternate Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Seated One Arm Bicep Curl on Exercise Ball with Leg Raised | biceps long head, biceps short head main; brachialis, front delt supporting |
| Seated One Arm Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated One Arm Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Seated One Arm Rotate | forearm flexors main; forearm extensors, front delt, brachialis, biceps long head supporting |
| Seated One Leg Calf Raise Hammer Grip | soleus main; gastrocnemius minor |
| Seated One Leg Calf Raise Palm Up | soleus main; gastrocnemius minor |
| Seated One Leg Calf Raise | soleus main; gastrocnemius minor |
| Seated One Leg Calf Raise | soleus main; gastrocnemius minor |
| Seated Overhead Curl | biceps long head, biceps short head main; brachialis, front delt supporting |
| Seated Overhead Triceps Extension | triceps long head main; triceps medial head, front delt supporting |
| Seated Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Seated Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Seated Rear Lateral Raise | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Seated Revers Grip Concentration Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Seated Reverse Fly (parallel Grip) | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Seated Reverse Fly | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Seated Reverse Grip One Arm Overhead Tricep Extension | triceps long head main; triceps medial head, front delt supporting |
| Seated Shoulder Internal Rotation | front delt, triceps lateral head, triceps medial head supporting |
| Seated Shoulder Press (parallel Grip) | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Side Crunch (wall) | upper abs main; lower abs supporting |
| Seated Squat Calf Raise on Leg Press Machine | gastrocnemius main; soleus supporting |
| Seated Straight Back Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Seated Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Seated Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Seated Twist (on Stability Ball) | upper abs main; lower abs supporting |
| Seated Twist | upper abs main; lower abs supporting |
| Seated Twist | upper abs main; lower abs supporting |
| Seated Twist | upper abs main; lower abs supporting |
| Seated Two Arm Military Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Seated Wrist Curl | forearm flexors main; biceps short head supporting |
| Seesaw Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Self Assisted Inverse Leg Curl (on Floor) | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Self Assisted Inverse Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Shoulder Grip Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Shoulder Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Shoulder Tap Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head supporting |
| Shoulder Tap | upper abs main; lower abs, front delt, triceps lateral head, triceps medial head supporting |
| Shrug | upper traps main; side delt supporting |
| Side Bend (on Stability Ball) | upper abs main; lower abs supporting |
| Side Bend Crunch (bosu Ball) | upper abs main; lower abs supporting |
| Side Bridge Hip Abduction | gluteus medius main; gluteus maximus supporting |
| Side Crunch | upper abs main; lower abs supporting |
| Side Hip (on Parallel Bars) | upper abs, lower abs main |
| Side Hip Abduction | gluteus medius main; gluteus maximus, vastus lateralis, vastus medialis supporting |
| Side Lying Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Side Lying One Hand Raise | side delt main; upper traps, rhomboids supporting; front delt minor |
| Side Plank Hip Adduction | short adductors, adductor magnus main; gluteus maximus supporting |
| Side Plank with Rear Fly | rhomboids main; rear delt supporting |
| Side Push Up | triceps lateral head, triceps long head main; triceps medial head, front delt, mid chest supporting |
| Side Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Side Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Side to Side Chin | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Single Arm Overhead Carry | front delt, side delt main; upper traps supporting |
| Single Arm Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Single Leg Bridge with Outstretched Leg | gluteus maximus main; gluteus medius, biceps femoris, vastus lateralis, vastus medialis supporting |
| Single Leg Calf Raise (on a Dumbbell) | gastrocnemius main; soleus supporting |
| Single Leg Calf Raise | gastrocnemius main; soleus supporting |
| Single Leg Calf Raise | gastrocnemius main; soleus supporting |
| Single Leg Deadlift with Stepbox Support | gluteus maximus main; gluteus medius, biceps femoris, inner hamstrings supporting |
| Single Leg Deadlift | gluteus maximus main; gluteus medius, biceps femoris, inner hamstrings supporting |
| Single Leg Deadlift | gluteus maximus main; gluteus medius, biceps femoris, inner hamstrings supporting |
| Single Leg Platform Slide | biceps femoris, inner hamstrings main; gluteus medius, vastus lateralis, vastus medialis supporting |
| Single Leg Reverse Calf Raise | gastrocnemius main; soleus supporting |
| Single Leg Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Single Leg Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Single Leg Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Single Leg Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Single Leg Squat (pistol) Male | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Single Leg Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Sit Up with Arms on Chest | upper abs main; lower abs supporting |
| Sit Up | upper abs main; lower abs supporting |
| Sitted Alternate Leg Raise | lower abs main; upper abs supporting |
| Ski Ergometer | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Skier | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Skin the Cat | rhomboids main; teres major, front delt supporting |
| Sledge Hammer | upper abs, lower abs main; front delt supporting |
| Speed Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Spell Caster | upper abs, lower abs main |
| Sphinx | gluteus maximus, biceps femoris supporting |
| Spider Crawl Push Up | gluteus maximus main; mid chest, front delt supporting |
| Spine Twist | upper abs main; lower abs supporting |
| Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Sprint Lunge | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Squat (on Knees) | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, biceps femoris supporting |
| Squat Jerk | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, biceps femoris supporting |
| Squat Jump Step Rear Lunge | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Squat Row (with Rope Attachment) | lower lats main; upper lats, brachialis, biceps long head, rhomboids, teres major, rear delt supporting |
| Squat on Bosu Ball | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting; biceps femoris minor |
| Squat to Overhead Reach with Twist | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, biceps femoris supporting |
| Squat to Overhead Reach | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, biceps femoris supporting |
| Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Squatting Curl | biceps long head, biceps short head main; brachialis supporting |
| Squatting Row | rhomboids main; teres major, brachialis, biceps long head, rear delt supporting |
| Stalder Press | triceps lateral head, triceps long head main; triceps medial head, front delt, side delt supporting |
| Standing Ab Rollerout | upper abs, lower abs main; front delt supporting |
| Standing Alternate Hammer Curl and Press | brachialis main; biceps long head, front delt, side delt supporting |
| Standing Alternate Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Standing Alternate Raise | side delt main; upper traps supporting; front delt minor |
| Standing Alternating Tricep Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Standing Archer | rhomboids main; teres major, front delt, brachialis, biceps long head supporting |
| Standing Around World | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Standing Back Wrist Curl | forearm flexors main; biceps long head, biceps short head, front delt supporting |
| Standing Back Wrist Curl | forearm flexors main; biceps long head, biceps short head supporting |
| Standing Back Wrist Curl | forearm flexors main; biceps short head, triceps lateral head, triceps medial head supporting |
| Standing Behind Head Military Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Standing Behind Neck Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Standing Bent Over One Arm Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting; rhomboids minor |
| Standing Bent Over Two Arm Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting; rhomboids minor |
| Standing Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Bradford Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Standing Calf Raise (on a Staircase) | gastrocnemius main; soleus supporting |
| Standing Calf Raise | gastrocnemius main; soleus supporting |
| Standing Calves | gastrocnemius main; biceps femoris, gluteus maximus supporting; soleus minor |
| Standing Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Standing Chin Up | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Standing Close Grip Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Close Grip Military Press | front delt main; side delt, triceps lateral head, triceps long head supporting; rhomboids minor |
| Standing Close Grip One Arm Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Standing Close Grip Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Standing Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Cross Over High Reverse Fly | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Standing Crunch (with Rope Attachment) | upper abs main; lower abs supporting |
| Standing Crunch | upper abs main; lower abs supporting |
| Standing Crunch | upper abs main; lower abs supporting |
| Standing Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Fly | mid chest main; upper chest, front delt supporting; triceps long head minor |
| Standing French Press | triceps long head main; triceps medial head, front delt, side delt supporting |
| Standing Front Raise Above Head | front delt main; upper traps, brachialis, biceps long head supporting; side delt minor |
| Standing Front Raise Over Head | front delt main; triceps lateral head, triceps medial head, rhomboids supporting; side delt minor |
| Standing Hand Squeeze | forearm flexors main; brachialis, biceps long head, triceps lateral head, triceps medial head supporting |
| Standing Hip Extension | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Standing Inner Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Standing Leg Calf Raise | gastrocnemius main; soleus supporting |
| Standing Leg Calf Raise | gastrocnemius main; soleus supporting |
| Standing Lift | upper abs, lower abs main |
| Standing Military Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Standing One Arm Concentration Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing One Arm Curl (over Incline Bench) | biceps long head main; biceps short head supporting |
| Standing One Arm Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Standing One Arm Palm in Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Standing One Arm Reverse Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Standing One Arm Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Standing One Arm Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Standing One Leg Calf Raise | gastrocnemius main; soleus supporting |
| Standing Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Standing Overhead Triceps Extension | triceps long head main; triceps medial head, front delt supporting |
| Standing Palms in Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Standing Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| Standing Pulldown (with Rope) | brachialis main; biceps long head supporting; rear delt minor |
| Standing Rear Delt Row (with Rope) | rear delt main; middle traps, rhomboids, brachialis, biceps long head supporting; side delt minor |
| Standing Rear Delt Row | rear delt main; middle traps, rhomboids, brachialis, biceps long head supporting; side delt minor |
| Standing Reverse Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Standing Reverse Grip Curl | brachioradialis, brachialis main; forearm extensors, biceps long head supporting |
| Standing Reverse Grip One Arm Overhead Tricep Extension | triceps long head main; triceps medial head, front delt supporting |
| Standing Rocking Leg Calf Raise | gastrocnemius main; soleus supporting |
| Standing Row (v Bar) | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Standing Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Standing Shoulder External Rotation | rear delt, middle traps supporting |
| Standing Single Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus, gluteus medius supporting |
| Standing Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Standing Twist Row (v Bar) | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Standing Twist | upper abs main; lower abs supporting |
| Standing Twisting Crunch | upper abs main; lower abs supporting |
| Standing Up Straight Crossovers | mid chest main; lower chest, front delt, triceps lateral head, triceps medial head supporting |
| Standing Wheel Rollerout | upper abs, lower abs main; front delt supporting |
| Standing Wide Grip Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Wide Grip Biceps Curl | biceps long head, biceps short head main; brachialis supporting |
| Standing Wide Grip Curl | biceps long head, biceps short head main; brachialis, front delt supporting |
| Standing Wide Military Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Standing Zottman Preacher Curl | biceps long head, biceps short head main; brachialis supporting |
| Step Up Lunge | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Step Up Single Leg Balance with Bicep Curl | biceps long head, biceps short head main; brachialis, vastus lateralis, vastus medialis, gluteus maximus, gluteus medius, biceps femoris, inner hamstrings supporting |
| Step Up Split Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius, biceps femoris supporting |
| Step Up | gluteus maximus main; gluteus medius, vastus lateralis, vastus medialis, biceps femoris supporting |
| Stiff Leg Deadlift | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Stiff Leg Good Morning | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Straddle Maltese | upper abs, lower abs main; front delt, mid chest supporting |
| Straddle Planche | upper abs, lower abs main; front delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Straight Arm Pulldown (with Rope) | lower lats main; upper lats, brachialis, biceps long head supporting |
| Straight Arm Pulldown | lower lats main; upper lats, brachialis, biceps long head supporting; rear delt minor |
| Straight Arm Pullover | mid chest main; lower chest, lower lats, triceps long head supporting |
| Straight Back Seated Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Straight Back Stiff Leg Deadlift | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Straight Bar Dip | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| Straight Leg Deadlift | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Straight Leg Deadlift | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Straight Leg Outer Hip Abductor | gluteus medius main; gluteus maximus, biceps femoris supporting |
| Sumo High Pull | upper traps main; side delt, gluteus maximus, biceps femoris supporting |
| Sumo Pull Through | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Sumo Squat | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, short adductors supporting; biceps femoris minor |
| Superman Push Up | mid chest main; upper chest, lower chest, front delt supporting |
| Supine Chest Throw | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Supine Reverse Fly | rear delt main; middle traps, rhomboids supporting; side delt minor |
| Supine Triceps Extension | triceps lateral head, triceps long head main; triceps medial head, front delt supporting |
| Supported Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, adductor magnus supporting; biceps femoris minor |
| Svend Press | mid chest main; front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| T Bar Reverse Grip Row | rhomboids, lower lats main; teres major, upper lats, middle traps, biceps long head, biceps short head supporting |
| Thibaudeau Kayak Row | lower lats main; upper lats, brachialis, biceps long head, rhomboids, teres major, middle traps, rear delt supporting |
| Three Bench Dip | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Three Bench Dips | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Tire Flip | gluteus maximus main; biceps femoris, vastus lateralis, vastus medialis supporting |
| Toe Raise | gastrocnemius main; soleus minor |
| Tricep Kickback with Stork Stance | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Triceps Dip (bench Leg) | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Triceps Dip (between Benches) | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Triceps Dip (kneeling) | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Triceps Dip on High Parallel Bars | triceps long head, triceps lateral head main; triceps medial head, lower chest, front delt supporting |
| Triceps Press | triceps lateral head, triceps long head main; triceps medial head, front delt, side delt supporting |
| Triceps Pushdown (v Bar) (with Arm Blaster) | triceps lateral head main; triceps medial head supporting |
| Tuck Crunch | lower abs main; upper abs supporting |
| Tuck Reverse Crunch | lower abs main; upper abs supporting |
| Turkish Get Up (squat Style) | gluteus maximus main; vastus lateralis, vastus medialis, biceps femoris supporting |
| Twin Handle Parallel Grip Lat Pulldown | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Twist (up Down) | upper abs main; lower abs supporting |
| Twist Hip Lift | gluteus maximus main; biceps femoris supporting |
| Twisted Leg Raise | lower abs main; upper abs supporting |
| Twisting Bench Press | triceps lateral head, triceps long head main; triceps medial head, mid chest, front delt supporting |
| Twisting Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Twisting Pull | lower lats main; upper lats, front delt, brachialis, biceps long head supporting |
| Two Arm Clean | front delt main; side delt, upper traps supporting |
| Two Arm Curl on Incline Bench | biceps long head main; biceps short head supporting |
| Two Arm Military Press | front delt main; side delt, triceps lateral head, triceps medial head supporting; rhomboids minor |
| Two Arm Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Two Arm Tricep Kickback | triceps long head, triceps lateral head main; triceps medial head, rear delt supporting |
| Underhand Pulldown | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Underhand Pulldown | lower lats main; upper lats, biceps long head, biceps short head supporting |
| Unilateral Row | rhomboids, lower lats main; teres major, upper lats, middle traps, brachialis, biceps long head supporting |
| Upper Chest Crossovers | mid chest main; lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Upper Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Upright Row (back Pov) | side delt main; front delt, upper traps, brachialis, biceps long head supporting |
| Upright Row | side delt main; front delt, upper traps, brachialis, biceps long head supporting |
| Upright Shoulder External Rotation | rear delt, middle traps supporting |
| V Sit on Floor | upper abs, lower abs main |
| V Up | upper abs, lower abs main |
| Vertical Leg Raise (on Parallel Bars) | lower abs main; upper abs supporting |
| Vertical Pallof Press | upper abs, lower abs main; gluteus maximus supporting |
| W Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, mid chest supporting |
| Waiter Biceps Curl | biceps long head, biceps short head main; brachialis, front delt supporting |
| Wheel Rollerout | upper abs, lower abs main |
| Wide Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Wide Grip Bench Press | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Wide Grip Chest Dip (kneeling) | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| Wide Grip Chest Dip on High Parallel Bars | lower chest main; mid chest, triceps long head, triceps lateral head, front delt supporting |
| Wide Grip Decline Bench Press | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Wide Grip Pull Up | upper lats main; lower lats, brachialis, biceps long head supporting |
| Wide Grip Rear Pull Up | upper lats main; lower lats, brachialis, biceps long head supporting |
| Wide Grip Rear Pulldown Behind Neck | upper lats main; lower lats, brachialis, biceps long head, teres major supporting; rear delt minor |
| Wide Grip Upright Row | side delt main; front delt, upper traps, brachialis, biceps long head supporting |
| Wide Hand Push Up | mid chest main; upper chest, lower chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Wide Reverse Grip Bench Press | upper chest main; mid chest, triceps long head, triceps lateral head, triceps medial head, front delt supporting |
| Wide Squat | vastus lateralis, vastus medialis, adductor magnus main; rectus femoris, gluteus maximus, short adductors supporting; biceps femoris minor |
| Wind Sprints | upper abs, lower abs main; vastus lateralis, vastus medialis, biceps femoris supporting |
| Windmill | upper abs, lower abs main; front delt supporting |
| Wrist Curl | forearm flexors main; biceps long head, biceps short head, triceps lateral head, triceps medial head supporting |
| Wrist Rollerer | forearm flexors, forearm extensors main; brachialis, biceps long head, triceps lateral head, triceps medial head supporting |
| Y Raise | side delt main; rear delt, lower traps, rhomboids supporting |
| Zottman Preacher Curl | biceps long head, biceps short head main; brachialis supporting |

### Google Health list

| Movement | Heads |
|---|---|
| 45° Hip Extension | gluteus maximus main; biceps femoris supporting |
| A-Skip/B-Skip | rectus femoris main; vastus lateralis, gastrocnemius supporting |
| A-Skip | rectus femoris main; vastus lateralis, gastrocnemius supporting |
| Alternating Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternating Curtsy Lunge | gluteus medius, gluteus maximus, vastus lateralis, vastus medialis main; rectus femoris, adductor magnus supporting |
| Alternating Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternating Bent Over Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Alternating Renegade Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Alternating Incline Bench Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternating Leg Raise | lower abs main; upper abs supporting |
| Alternating Sandbag Shouldering | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, front delt, upper traps supporting |
| American Swing | gluteus maximus, biceps femoris, inner hamstrings main; front delt supporting |
| Ankle Hop | gastrocnemius main; soleus supporting |
| Anticlockwise Leg Circle | gluteus maximus, lower abs supporting |
| Arm Circles | side delt main; front delt supporting |
| Atlas Stone Load | gluteus maximus, biceps femoris, inner hamstrings main; vastus lateralis, vastus medialis, upper traps supporting |
| Atlas Stone to Shoulder | gluteus maximus, biceps femoris, inner hamstrings, vastus lateralis, vastus medialis main; rectus femoris, upper traps, brachialis, biceps long head supporting |
| Australian Pull Up/Chin Up | rhomboids, lower lats main; teres major, upper lats, biceps long head, biceps short head supporting; rear delt minor |
| Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; upper traps, middle traps, vastus lateralis, vastus medialis supporting |
| Axle Clean and Press | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps, lower traps, triceps lateral head, triceps medial head, biceps femoris, inner hamstrings supporting |
| B-Stance Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| B-Skip | rectus femoris main; vastus lateralis, gastrocnemius supporting |
| Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Backwards Roll | upper abs, lower abs main |
| Scarecrow | rear delt main; rhomboids, upper traps supporting; side delt minor |
| Wood Chop - Horizontal | upper abs, front delt supporting |
| Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Spanish Squat | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus supporting |
| Turkish Get Up | front delt, side delt, upper abs main; lower abs, gluteus maximus, vastus lateralis, vastus medialis supporting |
| Zottman Curl | biceps long head, biceps short head, brachioradialis main; brachialis, forearm extensors supporting |
| Finger Extension | forearm extensors main |
| Goblet Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Incline Bench Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Jump Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| No-Money Curl | front delt supporting |
| Pulse Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Reverse Wood Chop | upper abs, front delt supporting |
| Shoulder Dislocate | front delt, side delt main |
| Terminal Knee Extension | vastus lateralis, vastus medialis main; rectus femoris supporting |
| Anderson Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| B-Stance Hip Thrust | gluteus maximus main; biceps femoris supporting |
| French Press | triceps long head main; triceps medial head supporting |
| Sots Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, upper traps, lower traps, vastus lateralis, vastus medialis supporting |
| Bench Press - Spoto | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Yates Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Zercher Carry | forearm flexors, upper traps, middle traps, brachialis main; forearm extensors, biceps long head, vastus lateralis, vastus medialis, gluteus maximus supporting |
| Behind the Back Shrug | upper traps main |
| Block Clean | gluteus maximus, biceps femoris, inner hamstrings, vastus lateralis, vastus medialis main; rectus femoris, upper traps, front delt supporting |
| Block Snatch | gluteus maximus, vastus lateralis, vastus medialis, front delt main; rectus femoris, side delt, upper traps, biceps femoris, inner hamstrings supporting |
| Bench Press - Board | mid chest, triceps lateral head, triceps long head main; upper chest, lower chest, triceps medial head, front delt supporting |
| Burpee | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt, gluteus maximus supporting |
| Clean Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; vastus lateralis, vastus medialis, upper traps, middle traps supporting |
| Clean High Pull | upper traps, side delt main; front delt, gluteus maximus, biceps femoris, inner hamstrings, vastus lateralis, vastus medialis supporting |
| Cluster | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps, triceps lateral head, triceps medial head, biceps femoris supporting |
| Deadrow | rhomboids, lower lats main; teres major, upper lats, brachialis, biceps long head, biceps femoris supporting |
| Floor to Overhead | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps, triceps long head, triceps lateral head, triceps medial head, biceps femoris supporting |
| Front Rack Carry | forearm flexors, upper traps, middle traps main; forearm extensors, vastus lateralis, vastus medialis, front delt supporting |
| Hang Power Clean | gluteus maximus, biceps femoris, inner hamstrings main; upper traps, front delt, vastus lateralis, vastus medialis supporting |
| Hang Pull | biceps femoris, inner hamstrings, gluteus maximus main; upper traps supporting |
| Inverted Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Landmine Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Landmine Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Muscle Clean | upper traps, front delt main; side delt, gluteus maximus, biceps femoris, inner hamstrings, triceps lateral head, triceps medial head supporting |
| Muscle Snatch | upper traps, front delt main; side delt, gluteus maximus, triceps lateral head, triceps medial head supporting |
| Overhead Carry | front delt, side delt, forearm flexors, upper traps, middle traps main; forearm extensors, triceps lateral head, triceps medial head supporting |
| Bench Press - Pin | mid chest, triceps lateral head, triceps long head main; upper chest, lower chest, triceps medial head, front delt supporting |
| Rollout | upper abs, lower abs main; lower lats, front delt supporting |
| Skullcrusher to Close Grip Press | triceps long head main; triceps lateral head, triceps medial head, mid chest supporting |
| Snatch Balance | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps supporting |
| Snatch High Pull | upper traps, side delt main; front delt, gluteus maximus, biceps femoris, inner hamstrings supporting |
| Squat with Straight Arms | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, front delt, adductor magnus supporting |
| Tall Kneeling Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Triceps Floor Press | triceps lateral head, triceps long head, mid chest main; triceps medial head, upper chest, lower chest, front delt supporting |
| Behind The Neck Push Press | side delt main; front delt, triceps lateral head, triceps medial head, vastus lateralis, vastus medialis, upper traps, lower traps supporting |
| Bent Knee Kickback | gluteus maximus main; biceps femoris supporting |
| Bent Knee Control Balance | upper abs, lower abs main |
| Bent Knee Roll Over | lower abs main; upper abs supporting |
| Bent Knee Roll Up | lower abs main; upper abs supporting |
| Bent Leg Raise | lower abs main; upper abs supporting |
| Bent Leg Saw | upper abs supporting |
| Bicycle/Hip Lift | upper abs, lower abs main |
| cardio | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Boat Pose | upper abs, lower abs main |
| Boomerang | upper abs, lower abs main |
| Bounding for Distance | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius, biceps femoris supporting |
| Box Drill | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Box Jump and Step-Down | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Box Jump Burpee | vastus lateralis, vastus medialis, mid chest main; rectus femoris, gluteus maximus, front delt supporting |
| Box Jump Over | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Box Tuck Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius, lower abs supporting |
| Broad Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, biceps femoris, gastrocnemius supporting |
| Broad Jump Over Hurdle | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, biceps femoris, gastrocnemius supporting |
| Bulgarian Split Squat Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris, gastrocnemius supporting |
| Burpee Broad Jump | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt, gluteus maximus supporting |
| Burpee Over Step | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt supporting |
| Burpee/Mountain Climber | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt, lower abs supporting |
| Burpee/Tuck Jump | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt, lower abs supporting |
| Burpee/Press Up | vastus lateralis, vastus medialis, mid chest main; rectus femoris, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Alternating Pulldown - Bottom | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Alternating Pulldown - Top | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Rotational Lift | upper abs, front delt supporting |
| Rotational Press | upper abs, mid chest, front delt, side delt supporting |
| Rotational Pull | rhomboids main; teres major, upper abs, brachialis, biceps long head supporting |
| Rotational Push | mid chest main; upper chest, lower chest, upper abs, triceps lateral head, triceps medial head, front delt supporting |
| Seated Alternating Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head, rear delt supporting |
| Stability Pull | upper abs, lower lats supporting |
| Good Morning | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Carioca | vastus lateralis, vastus medialis, gluteus medius, adductor magnus, short adductors main; rectus femoris, gluteus maximus, gastrocnemius supporting |
| Chair Incline Plank | upper abs, lower abs main; front delt supporting |
| Chair Pistol Squat Assist | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Chin Up Hold | lower lats, biceps long head, biceps short head main; upper lats, teres major supporting |
| Clapping/Plyometric Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting; rear delt minor |
| Clockwise Leg Circle | gluteus maximus, lower abs supporting |
| Cocoon Crunch | lower abs main; upper abs supporting |
| Commando Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| Control Balance | upper abs, lower abs main |
| Copenhagen Plank - Ankle | short adductors main; adductor magnus, upper abs supporting |
| Copenhagen Plank - Knee | short adductors main; adductor magnus, upper abs supporting |
| Corkscrew | lower abs main; upper abs supporting |
| Cossack Squat | vastus lateralis, vastus medialis, gluteus medius, gluteus maximus, adductor magnus main; rectus femoris, short adductors, biceps femoris supporting |
| Counter Movement Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Crab | upper abs, lower abs, triceps lateral head, triceps long head main; triceps medial head, front delt, gluteus maximus supporting |
| Cross Jumps | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, soleus, gluteus maximus supporting |
| Cross-Body Mountain Climber | lower abs main; upper abs, front delt, vastus lateralis, vastus medialis supporting |
| Front Squat - Cross Grip | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Push Up - Crossed Leg | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Crow Pose | front delt, side delt, upper abs, lower abs main; triceps lateral head, triceps medial head, forearm flexors supporting |
| Curtsy Squat | gluteus medius, gluteus maximus, vastus lateralis, vastus medialis main; rectus femoris, adductor magnus supporting |
| Deep Squat Hold | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Deep Squat/Toe Reach | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, biceps femoris, inner hamstrings supporting |
| Defensive Slide | vastus lateralis, vastus medialis, adductor magnus, short adductors main; rectus femoris, gluteus medius, gastrocnemius supporting |
| Depth Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Double Dead Bug | upper abs, lower abs main |
| Double Rack Carry | forearm flexors, upper traps, middle traps main; forearm extensors, vastus lateralis, vastus medialis, front delt supporting |
| Double Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus, gastrocnemius supporting |
| Double-Leg Kick | gluteus maximus main; biceps femoris supporting |
| Double-Leg Stretch | lower abs main; upper abs, front delt supporting |
| Dowel Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Dowel Shoulder Pass-Through | front delt, side delt main |
| Dragon Flag Hold | upper abs, lower abs main |
| Drop Jump to Box | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Drop the Buckets | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Duck Walk | vastus lateralis, vastus medialis, gluteus medius main; rectus femoris, gluteus maximus, gastrocnemius supporting |
| ATG Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| FFE Goblet Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| FFE Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| FFE Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| GHD Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Kroc Row | lower lats, rhomboids main; upper lats, teres major, middle traps, brachialis, biceps long head supporting |
| Larsen Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| PJR Pullover | lower lats, mid chest main; upper lats, lower chest, triceps long head supporting |
| RFE Front-Rack Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| RFE Goblet Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| RFE Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Romanian Deadlift to Row | biceps femoris, inner hamstrings, gluteus maximus main; rhomboids, teres major, brachialis, biceps long head supporting |
| Crunch | upper abs main; lower abs supporting |
| Deficit Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris, adductor magnus supporting |
| Front Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Front-Rack Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Goblet Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Goblet Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Halo | side delt main; front delt supporting |
| Heavy Partial Lateral Raise | side delt main; front delt minor |
| High Row | rhomboids, upper lats, middle traps main; teres major, lower lats, brachialis, biceps long head supporting |
| Jump Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Kickstand Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Kneeling Bench Hammer Curl | brachialis, brachioradialis main; biceps long head supporting |
| Overhead Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, front delt, side delt, adductor magnus supporting |
| Partial Lateral Raise | side delt main; front delt minor |
| Pistol Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Pivot Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Radial/Ulnar Deviation | forearm flexors, forearm extensors main |
| Reverse Woodchop | upper abs, front delt supporting |
| Split-Stance Woodchop | upper abs, front delt supporting |
| Squat Clean | vastus lateralis, vastus medialis, gluteus maximus, biceps femoris, inner hamstrings main; rectus femoris, upper traps, front delt supporting |
| Sumo Deadlift | gluteus maximus, biceps femoris, inner hamstrings, adductor magnus main; vastus lateralis, vastus medialis supporting |
| Thruster/Jump | vastus lateralis, vastus medialis, front delt main; rectus femoris, side delt, gluteus maximus, triceps lateral head, triceps medial head supporting |
| Eccentric Nordic Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Eccentric Chin Up | lower lats, biceps long head, biceps short head main; upper lats, teres major supporting |
| Elephant Walk | biceps femoris, inner hamstrings main; gastrocnemius, gluteus maximus supporting |
| Russian Twist | upper abs supporting |
| Dead Bug | upper abs, lower abs main |
| Hamstring Curl | biceps femoris, inner hamstrings main; gluteus maximus, gastrocnemius supporting |
| Jackknife | upper abs, lower abs main; front delt supporting |
| Pass | upper abs, lower abs main |
| Pike | lower abs main; upper abs, front delt supporting |
| Wall Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Explosive Wall Throw | front delt, side delt, mid chest main; upper chest, lower chest, upper abs, triceps lateral head, triceps medial head supporting |
| Extended-Arm Scissor Kicks | lower abs main; upper abs supporting |
| FFE Goblet Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| FFE Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Flat-Back Spine Extension | gluteus maximus supporting |
| Chest Dip - Forward Leaning | lower chest, triceps long head, triceps lateral head main; mid chest, triceps medial head, front delt supporting |
| Forwards/Backwards Leg Swing | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Frankenstein Walk | biceps femoris, inner hamstrings main; vastus lateralis, vastus medialis supporting |
| Frog Stand | front delt, side delt main; triceps lateral head, triceps medial head, upper abs, forearm flexors supporting |
| Froggers | vastus lateralis, vastus medialis, mid chest main; rectus femoris, upper chest, lower chest, front delt, gluteus maximus supporting |
| Pallof Press | upper abs supporting |
| Sorenson Hold | gluteus maximus, biceps femoris supporting |
| Anterior Chain and Core | upper abs, lower abs main |
| Bent-Knee Hip Extension | gluteus maximus main; biceps femoris supporting |
| Hip Extension | gluteus maximus, biceps femoris, inner hamstrings main |
| Hip and Back Extension | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Muscle Snatch | front delt, upper traps main; side delt, gluteus maximus supporting |
| Posterior Chain | gluteus maximus, biceps femoris, inner hamstrings main |
| Razor Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Reverse Back Extension | gluteus maximus main; biceps femoris, inner hamstrings supporting |
| Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Sit Up to Parallel | upper abs main; lower abs supporting |
| German Hang | front delt, side delt main; lower lats supporting |
| Half-Kneeling Alternating Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Half-Kneeling Landmine Press - Opposite Side | front delt main; side delt, triceps lateral head, triceps medial head, upper chest supporting |
| Half-Kneeling Landmine Press - Same Side | front delt main; side delt, triceps lateral head, triceps medial head, upper chest supporting |
| Half-Kneeling Chop | upper abs, front delt supporting |
| Half-Kneeling Lift | upper abs, front delt supporting |
| Half-Kneeling Rotational Lift | upper abs, front delt supporting |
| Half-Kneeling Rotational Press | upper abs, mid chest, front delt, side delt supporting |
| Half-Kneeling Rotational Pull | rhomboids main; teres major, upper abs, brachialis, biceps long head supporting |
| Half-Kneeling Rotational Push | mid chest main; upper chest, lower chest, upper abs, triceps lateral head, triceps medial head, front delt supporting |
| Half-Kneeling Stability Pull | upper abs, lower lats supporting |
| Half-Kneeling Stability Push | upper abs, mid chest supporting |
| Half-Kneeling Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Half Kneeling Rotational Chop | upper abs, front delt supporting |
| Half-Kneeling Single-Arm Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Handstand Walk | front delt main; side delt, triceps lateral head, triceps medial head, upper abs supporting |
| Hanging L Sit | lower abs main; upper abs supporting |
| Hanging Oblique Leg Raise | lower abs main; upper abs supporting |
| Hanging Scapular Retraction | lower traps, rhomboids main; middle traps, teres major, front delt supporting |
| Hanging Windshield Wiper | lower abs main; upper abs, lower lats supporting |
| Heel Flicks | biceps femoris, inner hamstrings, gastrocnemius main; gluteus maximus supporting; soleus minor |
| Heel Flicks with Arm Drive | biceps femoris, inner hamstrings, gastrocnemius main; gluteus maximus supporting; soleus minor |
| Heel Flicks with Shuffle | biceps femoris, inner hamstrings, gastrocnemius main; gluteus medius supporting; soleus minor |
| High Knees with Arm Drive | rectus femoris main; vastus lateralis, gastrocnemius supporting |
| High Knees with Skipping Rope | rectus femoris main; vastus lateralis, gastrocnemius supporting |
| High Knees/Forward Shuffle | rectus femoris main; vastus lateralis, gastrocnemius supporting |
| High Leg Pull Facing Up | lower abs main; upper abs supporting |
| High Leg Pulls Facing Up | lower abs main; upper abs supporting |
| High Plank | upper abs, lower abs main; front delt supporting |
| High Plank Toe Touches | upper abs, lower abs main; front delt supporting |
| High Scissor Kicks | lower abs main; upper abs supporting |
| Hip CARs | gluteus maximus main |
| Hip Rockers | gluteus maximus, adductor magnus, short adductors main |
| Hip Twist | gluteus maximus main |
| Hundred | upper abs main; lower abs supporting |
| Hundred Arm Reaches | upper abs main; lower abs, front delt supporting |
| Hundred/Hug a Tree | upper abs main; lower abs supporting |
| Hundred/Leg Splits | upper abs main; lower abs supporting |
| Hurdle Hop | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Hurdle Step-Over | gluteus maximus main; gastrocnemius supporting |
| Husafell Carry | forearm flexors, upper traps, middle traps, front delt, side delt main; forearm extensors, vastus lateralis, vastus medialis supporting |
| Ickey Shuffle with Cones | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus medius supporting; soleus minor |
| Incline Skull Crusher | triceps long head main; triceps lateral head, triceps medial head supporting |
| Incline Squeeze Press with Bench | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Jump Squat/180° Turn | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius supporting |
| Jumping Bulgarian Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris, gastrocnemius supporting |
| Jumping Pull Up | upper lats, lower lats main; brachialis, biceps long head supporting |
| Jefferson Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| RFE Front-Rack Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Bent Over Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Bottom Up Curl | biceps long head, biceps short head, forearm flexors main; brachialis, forearm extensors supporting |
| Burpee Swing | vastus lateralis, vastus medialis, gluteus maximus, biceps femoris, inner hamstrings main; rectus femoris, mid chest, front delt supporting |
| Cross-Body Carry | forearm flexors main; forearm extensors, upper traps supporting |
| Curtsy Lunge | gluteus medius, gluteus maximus, vastus lateralis, vastus medialis main; rectus femoris, adductor magnus supporting |
| Floor Press | mid chest, triceps lateral head, triceps long head main; upper chest, lower chest, triceps medial head, front delt supporting |
| Front Raise | front delt main; side delt minor |
| Glute Bridge | gluteus maximus main; biceps femoris supporting |
| Side Lunge | vastus lateralis, vastus medialis, gluteus maximus, adductor magnus main; rectus femoris, gluteus medius, short adductors supporting |
| Push Press | front delt main; side delt, triceps lateral head, triceps medial head, vastus lateralis, vastus medialis supporting |
| Renegade Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Reverse Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Waiter Carry | front delt, side delt, forearm flexors main; forearm extensors, upper traps supporting |
| Walking Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Kicks | vastus lateralis, vastus medialis main; rectus femoris, upper abs supporting |
| Kneel to Stand | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Kneeling Alternating Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Kneeling Landmine Press | front delt main; side delt, triceps lateral head, triceps medial head, upper chest supporting |
| Kneeling Overhead | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Kneeling Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Kneeling Side Kick | gluteus medius, short adductors main; gluteus maximus, adductor magnus supporting |
| Ladder Hopscotch | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Ladder in and Out | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Lateral Bear Crawl | front delt, side delt, upper abs, lower abs main; vastus lateralis, vastus medialis supporting |
| Lateral Bound | gluteus medius, adductor magnus main; gluteus maximus, short adductors, vastus lateralis, vastus medialis, gastrocnemius supporting |
| Lateral Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting |
| Lateral Ladder Two-Step | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Lateral Leg Swing | adductor magnus, gluteus maximus main; short adductors supporting |
| Lateral Reaches | vastus lateralis, vastus medialis, gluteus maximus supporting |
| Lateral Shuffle with Hip Circle | gluteus medius, adductor magnus main; gluteus maximus, short adductors, vastus lateralis, vastus medialis, gastrocnemius, soleus supporting |
| Lateral Shuffles | vastus lateralis, vastus medialis, adductor magnus main; rectus femoris, short adductors, gluteus medius, gastrocnemius supporting |
| Leaning Lateral Raise | side delt main; front delt minor |
| Log Clean and Press | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps, lower traps, triceps lateral head, triceps medial head, biceps femoris, inner hamstrings supporting |
| Log Press | front delt main; side delt, triceps long head, triceps lateral head, triceps medial head, upper traps, lower traps supporting |
| Hip Abductor - Low | gluteus medius main; gluteus maximus supporting |
| Low Leg Pull Facing Up | lower abs main; upper abs supporting |
| Low-Leg Hundred/Leg Splits | upper abs main; lower abs supporting |
| Clean and Press | front delt, vastus lateralis, vastus medialis, gluteus maximus main; side delt, rectus femoris, upper traps, lower traps, triceps lateral head, triceps medial head supporting |
| Granny Toss | gluteus maximus, vastus lateralis, vastus medialis main; rectus femoris, front delt supporting |
| Kneeling Overhead Throw | front delt, side delt, triceps lateral head, triceps long head main; triceps medial head, upper abs, lower lats supporting |
| Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Partner Russian Twist | upper abs supporting |
| Rotational Throw | upper abs, front delt supporting |
| Scoop Toss | gluteus maximus, vastus lateralis, vastus medialis main; rectus femoris, front delt supporting |
| Shotput Throw | front delt, side delt, mid chest main; upper chest, lower chest, triceps lateral head, triceps medial head, vastus lateralis, vastus medialis supporting |
| Side Slam | upper abs, front delt, lower lats supporting |
| Snatch | vastus lateralis, vastus medialis, gluteus maximus, front delt main; rectus femoris, side delt, upper traps supporting |
| Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting |
| Mountain Climber with Twist | lower abs main; upper abs, front delt, vastus lateralis, vastus medialis supporting |
| Negative Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Oblique V Up | upper abs, lower abs main |
| Offset Farmer's Walk | forearm flexors main; forearm extensors, upper traps supporting |
| One-Leg Pallof Lift | upper abs supporting |
| One-Leg Pallof Press | upper abs supporting |
| Open-Leg Bent-Knee Rocker | lower abs main; upper abs supporting |
| Open-Leg Rocker | lower abs main; upper abs, biceps femoris supporting |
| Partner Wheelbarrow Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head, upper abs supporting |
| Paused Dip | lower chest, triceps long head, triceps lateral head main; mid chest, triceps medial head, front delt supporting |
| Paused Air Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, adductor magnus supporting; biceps femoris minor |
| Paused Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Paused Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Petersen Step-up | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius supporting |
| Pivot Lunge | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Plank Alternating Leg Lift | upper abs, lower abs, gluteus maximus main |
| Plank Body Saw | upper abs, lower abs main; front delt supporting |
| Plank Jacks | upper abs, lower abs main; front delt, vastus lateralis, vastus medialis, gastrocnemius supporting |
| Plank Jacks with Hip Dips | upper abs main; lower abs, front delt supporting |
| Plank Jacks with Shoulder Taps | upper abs, lower abs main; front delt supporting |
| Plank Leg Lift | upper abs, lower abs, gluteus maximus main |
| Plank Low Leg Lift | upper abs, lower abs, gluteus maximus main |
| Plank Reach | upper abs, lower abs main; front delt supporting |
| Plank with Arm Lifts | upper abs, lower abs main; front delt supporting |
| Plank Hip Dips | upper abs main; lower abs, front delt supporting |
| Around the World | mid chest, front delt main; upper chest, lower chest, side delt supporting |
| Standing Calf Raise | gastrocnemius main; soleus supporting |
| Neck Extension | upper traps supporting |
| Torture Twist | upper abs supporting |
| Plyometric Dip | lower chest, triceps long head, triceps lateral head main; mid chest, triceps medial head, front delt supporting |
| Pogo Jumps | gastrocnemius main; soleus, vastus lateralis, vastus medialis supporting |
| Poliquin Step-up | vastus lateralis, vastus medialis main; rectus femoris, gluteus maximus, gluteus medius supporting |
| Power Jacks | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, soleus, front delt supporting |
| Prone I/T/W/Y | rhomboids, lower traps main; teres major, middle traps, front delt supporting |
| Prone I/Y/T | rhomboids, lower traps main; teres major, middle traps, front delt supporting |
| Prone Neck Extension | upper traps supporting |
| Pseudo Planche Push Up | mid chest, front delt main; upper chest, lower chest, side delt, triceps long head, triceps lateral head, triceps medial head, upper abs supporting |
| Pull Up Hold | upper lats, lower lats, brachialis main; biceps long head, teres major supporting |
| Pulse Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris supporting |
| Quadruped T Spine Rotation | rhomboids main; teres major supporting |
| Quick Feet | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| RFE Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| RFE Split Squat with Riser | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Radial Deviation | forearm flexors, forearm extensors main |
| Reverse Nordic Curl | vastus lateralis, vastus medialis main; rectus femoris supporting |
| Reverse Nordic Curl ALT | vastus lateralis, vastus medialis main; rectus femoris supporting |
| Reverse Wood Chop - Split Stance | upper abs, front delt supporting |
| Reverse Lunge with Hop | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris, gastrocnemius supporting |
| Reverse Plank Low Leg Raise | gluteus maximus main; biceps femoris supporting |
| Support Hold | triceps lateral head, triceps long head, mid chest main; triceps medial head, upper chest, lower chest, front delt supporting |
| Rocking | upper abs, lower abs main |
| Rocking Prep | upper abs, lower abs main |
| Roll Over | lower abs main; upper abs supporting |
| Roll Up | lower abs main; upper abs supporting |
| Rolling Back | upper abs, lower abs main |
| Roman Chair Sit Up | upper abs main; lower abs supporting |
| Rotational Chop | upper abs, front delt supporting |
| Sandbag Bear Hug Carry | forearm flexors, upper traps, middle traps main; forearm extensors, vastus lateralis, vastus medialis supporting |
| Sandbag Load to Platform | gluteus maximus, biceps femoris, inner hamstrings, vastus lateralis, vastus medialis main; rectus femoris, upper traps supporting |
| Sandbag to Shoulder | gluteus maximus, biceps femoris, inner hamstrings, vastus lateralis, vastus medialis main; rectus femoris, upper traps, front delt supporting |
| Saw | upper abs supporting |
| Scapular Push Up | front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Scissor Crossover Kick | lower abs main; upper abs supporting |
| Scissor Kicks | lower abs main; upper abs supporting |
| Scorpion Kick | gluteus maximus main; biceps femoris supporting |
| Seal | upper abs, lower abs main |
| Seal Jumps | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, soleus, front delt supporting |
| Seated Knee Tuck | lower abs main; upper abs supporting |
| Seated Rope Pull | rhomboids, lower lats main; teres major, upper lats, brachialis, biceps long head supporting |
| Serratus Wall Slide | front delt supporting |
| Shotgun Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Shoulder CARs | front delt, side delt main |
| Shoulder Bridge with Leg Circle | gluteus maximus main; biceps femoris, lower abs supporting |
| Shoulder Bridge with Leg Extensions | gluteus maximus main; biceps femoris supporting |
| Shrimp Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, biceps femoris supporting |
| Side Kick | gluteus medius, short adductors main; gluteus maximus, adductor magnus supporting |
| Side Kneeling Leg Lift | gluteus maximus, adductor magnus, short adductors main |
| Side Leg Lift | gluteus medius, short adductors main; gluteus maximus, adductor magnus supporting |
| Side Plank Thread the Needle | upper abs, front delt supporting |
| Side Lying Hip Raise | gluteus medius, short adductors main; gluteus maximus, adductor magnus supporting |
| Side Lying Leg Kick | gluteus medius, short adductors main; gluteus maximus, adductor magnus supporting |
| Single Run with Ladder | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Single Arm Chest Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Single Arm Cross Body Triceps Extension | triceps lateral head, triceps long head main; triceps medial head supporting |
| Single Arm Bench Press | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Single Arm Thruster | vastus lateralis, vastus medialis, front delt main; rectus femoris, side delt, gluteus maximus, triceps lateral head, triceps medial head supporting |
| Single Arm Incline Bench Press | upper chest main; mid chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Single Arm Farmer's Walk | forearm flexors main; forearm extensors, upper traps supporting |
| Single Arm Swing | gluteus maximus, biceps femoris, inner hamstrings main; front delt supporting |
| Lat Pulldown - Underhand | lower lats, biceps long head, biceps short head main; upper lats, teres major supporting |
| Single Arm Suitcase Carry | forearm flexors main; forearm extensors, upper traps supporting |
| Single Leg Box Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, gastrocnemius supporting |
| Single Leg Chop | upper abs, gluteus maximus, gluteus medius supporting |
| Single Leg Lift | upper abs, gluteus maximus, gluteus medius supporting |
| Single Leg Stability Pull | upper abs, gluteus maximus, gluteus medius supporting |
| Single Leg Stability Push | upper abs, gluteus maximus, gluteus medius, mid chest supporting |
| Single Leg Glute Bridge and Squeeze | gluteus maximus main; gluteus medius, biceps femoris supporting |
| Single Leg Hop | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, gastrocnemius supporting |
| Single Leg Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; gluteus medius supporting |
| Single Leg Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Sled Rope Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Slider Mountain Climber | lower abs main; upper abs, front delt, vastus lateralis, vastus medialis supporting |
| Sliding Eccentric Leg Curl | biceps femoris, inner hamstrings main; gluteus maximus, gastrocnemius supporting |
| Single Leg Hip Thrust | gluteus maximus main; gluteus medius, biceps femoris supporting |
| Split Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Snatch Grip Deadlift | biceps femoris, inner hamstrings, gluteus maximus main; upper traps, middle traps, vastus lateralis, vastus medialis supporting |
| Soleus Press | soleus main; gastrocnemius minor |
| Speed Skater | gluteus medius, adductor magnus, short adductors main; gluteus maximus, vastus lateralis, vastus medialis supporting |
| Speed Skater with Touchdown | gluteus medius, adductor magnus, short adductors main; gluteus maximus, vastus lateralis, vastus medialis, biceps femoris supporting |
| Spiderman Mountain Climber | upper abs, lower abs main; front delt, vastus lateralis, vastus medialis supporting |
| Spiderman Plank Crunch | upper abs, lower abs main; front delt supporting |
| Spiderman Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Spine Twist/Leg Lift | upper abs supporting |
| Spine Twist/Pulse | upper abs supporting |
| Split Jacks | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius, front delt supporting |
| Split Squat Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris, gastrocnemius supporting |
| Split Stance Alternating Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Split Stance Rotational Lift | upper abs, front delt supporting |
| Split Stance Rotational Pull | rhomboids main; teres major, upper abs, brachialis, biceps long head supporting |
| Split Stance Rotational Push | mid chest main; upper chest, lower chest, upper abs, triceps lateral head, triceps medial head, front delt supporting |
| Split Stance Rotational Wood Chop | upper abs, front delt supporting |
| Split Stance Overhead Press | front delt main; side delt, triceps lateral head, triceps medial head supporting |
| Split Stance Wood Chop | upper abs, front delt supporting |
| Squat Jacks with Reach | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, front delt, gastrocnemius supporting |
| Stability Push | upper abs, mid chest supporting |
| Staggered Shotgun Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Standing Alternating Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| Standing Single Arm Rotational Press | upper abs, mid chest, front delt, side delt supporting |
| Standing Single Arm Rotational Lift | upper abs, front delt supporting |
| Star Jumps | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, front delt, gastrocnemius supporting |
| Star Plank | upper abs main; lower abs, front delt supporting |
| Stir the Pot | upper abs, lower abs main; front delt supporting |
| Chest Dip - Straight Bar | lower chest, triceps long head, triceps lateral head main; mid chest, triceps medial head, front delt supporting |
| Straight Leg Kickback | gluteus maximus main; biceps femoris supporting |
| Suitcase Carry | forearm flexors main; forearm extensors, upper traps supporting |
| Superman/Flutter Kick | gluteus maximus main; biceps femoris supporting |
| Swan Dive | gluteus maximus supporting |
| Swim | gluteus maximus main; front delt supporting |
| Swimming on the Mat | gluteus maximus main; front delt supporting |
| T/Y/W Deltoid Fly | front delt, rhomboids main; side delt, teres major, lower traps supporting |
| Ab Rollout/Fallout | upper abs, lower abs main; lower lats, front delt supporting |
| Body Saw | upper abs, lower abs main; front delt supporting |
| Hamstring Runner/Curl | biceps femoris, inner hamstrings main; gluteus maximus supporting |
| Incline Push Up | lower chest main; mid chest, triceps long head, triceps lateral head, triceps medial head supporting; front delt minor |
| Pike | lower abs main; upper abs, front delt supporting |
| Pistol Squat | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gluteus medius, biceps femoris supporting |
| Plank | upper abs, lower abs main; front delt supporting |
| Power Pull | rhomboids, lower lats main; teres major, upper lats, brachialis, biceps long head supporting |
| Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Tabletop Hip Twist with Bent Knees | upper abs supporting |
| Teaser | upper abs, lower abs main |
| Teaser/Jackknife | upper abs, lower abs main |
| Toe Reaches | biceps femoris, inner hamstrings main |
| Toe Elevated Romanian Deadlift | biceps femoris, inner hamstrings, gluteus maximus main |
| Torso Twist | upper abs supporting |
| Towel Hang | forearm flexors main; forearm extensors, lower lats supporting |
| Towel Pull Up | upper lats, lower lats main; brachialis, biceps long head, forearm flexors supporting |
| Towel Pull Up/Hang | upper lats, lower lats main; brachialis, biceps long head, forearm flexors supporting |
| Tuck Jump | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius, lower abs supporting |
| Tuck Jump with 180° Twist | vastus lateralis, vastus medialis, gluteus maximus main; rectus femoris, gastrocnemius, upper abs supporting |
| Tuck Planche | front delt, mid chest main; side delt, upper chest, lower chest, lower abs, triceps long head, triceps lateral head, triceps medial head supporting |
| Typewriter Pull Up | upper lats, lower lats main; brachialis, biceps long head, teres major supporting |
| Tyre Flip | gluteus maximus, biceps femoris, inner hamstrings, vastus lateralis, vastus medialis main; rectus femoris, upper traps, front delt supporting |
| Ulnar Deviation | forearm flexors, forearm extensors main |
| V-Bar Lat Row | rhomboids, lower lats, middle traps main; teres major, upper lats, brachialis, biceps long head supporting |
| W Drill with Cones | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Walking Knee Hug | gluteus maximus main; biceps femoris supporting |
| Wall Angel | front delt, side delt, rhomboids main; teres major supporting |
| Wall Tap Push Up | mid chest main; upper chest, lower chest, front delt, triceps long head, triceps lateral head, triceps medial head supporting |
| Lat Pulldown - Wide Neutral Grip | upper lats main; lower lats, brachialis, biceps long head, teres major supporting |
| Windmill | upper abs supporting |
| Windshield Wipers | lower abs main; upper abs supporting |
| X Drill with Cones | vastus lateralis, vastus medialis, gastrocnemius main; rectus femoris, gluteus maximus supporting; soleus minor |
| Yoke Walk | forearm flexors, upper traps, middle traps main; forearm extensors, vastus lateralis, vastus medialis, gluteus maximus supporting |
| Farmer's Walk | forearm flexors, upper traps main; forearm extensors, middle traps supporting |

### Credit no muscles: stretches, mobility holds and foam rolling

These log as before (most as seconds) but add no sets to any muscle, like the cardio lines. 61 lines: 90/90 Stretch, Adductor Roll, Ankle Circles, Ankle Roll, Bench Couch Stretch, Box Hamstring Stretch, Butterfly Stretch, Butterfly Yoga Pose, Calf Roll, Calf Stretch, Camel Pose, Cat and Cow, Child's Pose, Child's Pose Side Stretch, Cobra, Cow Face Arms, Doorway Pec Stretch, Downward Dog, Downward Dog/Cobra, Dynamic Chest Stretch Wall or Post, Figure of Four Stretch, Forearm Stretch, Frog Stretch, Glutes (Foam Roller), Hamstring Roll, Hip Flexor Stretch (GHD), Hip Flow, Hip Stretch, IT Band (Foam Roller), Isometric Sleeper Stretch (Band), Lat Roll, Leg Stretch, Neck Side Stretch, Open Book Stretch, Overhead Shoulder Stretch, Pancake Stretch, Pecs (Foam Roller), Pigeon Pose (GHD), Quad Pull, Quad Roll, Quad Stretch, Reclining Big Toe Pose with Rope (Rope), Rounded Spine Stretch, Scorpion Pose, Seated Wide Angle Pose Sequence, Shin Box, Shoulder Stretch, Side Stretch, Spinal Decompression (GHD), Standing Calf Stretch, Standing Chest Stretch, Standing Hamstring Stretch, T-Spine Extension (Foam Roller), Tabletop Stretch, Triceps Stretch, Upward Facing Dog, Wall Chest Stretch, Wall Lat Stretch, World's Greatest Stretch, Wrist Circles, Yoga Thread the Needle.
