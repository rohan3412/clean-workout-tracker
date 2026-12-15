package clean.core

/*
 * More built-in exercises, from the exercise picker of Google's Google Health app (the redesigned
 * Fitbit app), read off a screen recording of its list on 2026-11-23. Only facts were taken: the
 * names and which muscles an exercise trains. Nothing else of that app is here, and the list of
 * names itself is in tools/googlehealth/names.txt.
 * Same line format as the table in Library.kt. Stretches, poses and holds are logged as seconds
 * (`time`), drills and runs with a distance as `cardio`, the other bodyweight work as `bw`.
 * An exercise done one side at a time is one entry (docs/left-right.md), so "Neck rotation (right)"
 * is an alias of `Neck Rotation`, not a second exercise.
 * Google's other spelling of a name, and of an exercise the library already had, is in the alias
 * tables below: `their name = library name`, read like the alias table in Library.kt.
 */
private const val GOOGLE_TABLE_0 = """
45° Hip Extension: - | GL | HM LB | bw | GM +BF
90/90 Stretch: - |  |  | time
A-Skip/B-Skip: - | QD | HF CV | bw | RF +VL +GA
A-Skip: - | QD | HF CV | bw | RF +VL +GA
Adductor Roll: - |  |  | time
Alternating Chest Press: Cable | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Alternating Curtsy Lunge: - | GL QD | AD | bw | GE GM VL VM +RF +AM
Alternating Bench Press: Dumbbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Alternating Bent Over Row: Dumbbell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Alternating Renegade Row: Dumbbell | UB LT TP | BI ~AB ~FA |  | RH +TE LL +UL MT +BR +BL
Alternating Incline Bench Press: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Alternating Leg Raise: - | AB | HF | bw | LA +UA
Alternating Sandbag Shouldering: - | QD GL | SH TP ~AB |  | VL VM +RF GM +FD +UT
American Swing: Kettlebell | GL HM | LB SH ~AB |  | GM BF IH +FD
Ankle Hop: - | CV | TI | bw | GA +SO
Ankle Roll: - |  |  | time
Anticlockwise Leg Circle: - | HF | GL AB | bw | +GM +LA
Arm Circles: - | SH |  | bw | SD +FD
Atlas Stone Load: - | GL HM LB | QD TP ~FA |  | GM BF IH +VL +VM +UT
Atlas Stone to Shoulder: - | GL HM QD | LB TP BI ~FA |  | GM BF IH VL VM +RF +UT +BR +BL
Australian Pull Up/Chin Up: - | UB LT | BI SH ~FA | bw | +TE RH LL +UL +BL +BS ~RD
Deadlift: Axle Bar | HM GL LB | TP QD ~FA ~AB |  | BF IH GM +UT +MT +VL +VM
Axle Clean and Press: - | QD GL SH | TP TR HM ~AB |  | VL VM +RF GM FD +SD +UT +LW +TA +TM +BF +IH
B-Stance Romanian Deadlift: Barbell, Dumbbell | HM GL | LB ~AB |  | BF IH GM
B-Skip: - | QD | HF CV | bw | RF +VL +GA
Squat: Safety Bar | QD GL | HM AD ~LB ~AB |  | VL VM +RF GM +AM ~BF
Backwards Roll: - | AB LB |  | bw | UA LA
Scarecrow: Band | SH RC | UB TP |  | RD ~SD +RH +UT
Wood Chop - Horizontal: Band | OB | AB SH |  | +UA +FD
Neck Rotation: Band | NK | 
Romanian Deadlift: Band | HM GL | LB ~AB |  | BF IH GM
Spanish Squat: Band | QD | GL |  | VL VM +RF +GM
Turkish Get Up: Band | SH AB | GL QD |  | FD SD UA +LA +GM +VL +VM
Zottman Curl: Band | BI FA |  |  | BL BS +BR BO +FE
Finger Extension: Band | FA |  |  | FE
Goblet Squat: Band, Plate | QD GL | AD ~AB |  | VL VM +RF GM +AM
Incline Bench Press: Band | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Isometric Sleeper Stretch: Band |  |  | time
Jump Squat: Band, Medicine Ball | QD GL | CV ~AB |  | VL VM +RF GM +GA
No-Money Curl: Band | RC | SH |  | +FD
Partner Sprint: Band |  |  | cardio
Pulse Squat: Band, Dumbbell, Kettlebell, Plate | QD GL | ~AB |  | VL VM +RF GM
Reverse Wood Chop: Band, Kettlebell | OB | AB SH |  | +UA +FD
Shoulder Dislocate: Band | SH RC |  |  | FD SD
Terminal Knee Extension: Band | QD |  |  | VL VM +RF
Anderson Squat: Barbell | QD GL | AD ~AB ~LB |  | VL VM +RF GM +AM
B-Stance Hip Thrust: Barbell | GL | HM |  | GM +BF
French Press: Barbell | TR |  |  | TL +TM
Sots Press: Barbell | SH | TR TP QD |  | FD +SD +TL +TA +TM +UT +LW +VL +VM
Bench Press - Spoto: Barbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Yates Row: Barbell | UB LT TP | BI ~LB ~FA |  | RH +TE LL +UL MT +BR +BL
Zercher Carry: Barbell | FA TP BI | QD GL ~AB | time | FF +FE UT MT BR +BL +VL +VM +GM
Behind the Back Shrug: Barbell | TP | ~FA |  | UT
Block Clean: Barbell | GL HM QD | TP SH LB ~AB |  | GM BF IH VL VM +RF +UT +FD
Block Snatch: Barbell | GL QD SH | TP HM ~LB ~AB |  | GM VL VM +RF FD +SD +UT +BF +IH
Bench Press - Board: Barbell | CH TR | SH |  | MC +UC +LC TA TL +TM +FD
Burpee: Barbell, Dumbbell, Kettlebell | QD CH | SH GL ~AB |  | VL VM +RF MC +FD +GM
Clean Deadlift: Barbell | HM GL LB | QD TP ~FA ~AB |  | BF IH GM +VL +VM +UT +MT
Clean High Pull: Barbell | TP SH | GL HM QD ~AB |  | UT SD +FD +GM +BF +IH +VL +VM
Cluster: Barbell | QD GL SH | TP TR HM ~AB |  | VL VM +RF GM FD +SD +UT +TA +TM +BF
Deadrow: Barbell | UB LT | BI HM ~LB ~FA |  | RH +TE LL +UL +BR +BL +BF
Floor to Overhead: Barbell | QD GL SH | TP TR HM ~AB |  | VL VM +RF GM FD +SD +UT +TL +TA +TM +BF
Front Rack Carry: Barbell | FA TP | QD SH ~AB | time | FF +FE UT MT +VL +VM +FD
Hang Power Clean: Barbell | GL HM | TP SH QD ~AB |  | GM BF IH +UT +FD +VL +VM
Hang Pull: Barbell, Dumbbell | HM GL | TP LB ~AB |  | BF IH GM +UT
Inverted Row: Barbell, Smith Machine | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Landmine Romanian Deadlift: Barbell | HM GL | LB ~AB |  | BF IH GM
Landmine Squat: Barbell | QD GL | AD ~AB |  | VL VM +RF GM +AM
Muscle Clean: Barbell | TP SH | GL HM TR ~AB |  | UT FD +SD +GM +BF +IH +TA +TM
Muscle Snatch: Barbell | TP SH | GL TR ~AB |  | UT FD +SD +GM +TA +TM
Overhead Carry: Barbell | SH FA TP | TR ~AB | time | FD SD FF +FE UT MT +TA +TM
Bench Press - Pin: Barbell | CH TR | SH |  | MC +UC +LC TA TL +TM +FD
Rollout: Barbell | AB | LT SH |  | UA LA +LL +FD
Skullcrusher to Close Grip Press: Barbell | TR | CH |  | TL +TA +TM +MC
Snatch Balance: Barbell | QD GL SH | TP ~AB |  | VL VM +RF GM FD +SD +UT
Snatch High Pull: Barbell | TP SH | GL HM ~AB |  | UT SD +FD +GM +BF +IH
Squat with Straight Arms: Barbell | QD GL | SH AD ~AB |  | VL VM +RF GM +FD +AM
Tall Kneeling Press: Barbell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Triceps Floor Press: Barbell | TR CH | SH |  | TA TL +TM MC +UC +LC +FD
Battle Rope Figure of Eight: - |  |  | cardio
Battle Rope Slams: - |  |  | cardio
Battle Rope Alternating Waves: - |  |  | cardio
Behind The Neck Push Press: Barbell | SH | TR QD TP |  | SD +FD +TA +TM +VL +VM +UT +LW
Bench Couch Stretch: - |  |  | time
Bent Knee Kickback: Cable | GL | HM |  | GM +BF
Bent Knee Control Balance: - | AB | HF | time | UA LA
Bent Knee Roll Over: - | AB | LB | bw | LA +UA
Bent Knee Roll Up: - | AB | HF | bw | LA +UA
Bent Leg Raise: - | AB | HF | bw | LA +UA
Bent Leg Saw: - | OB | AB LB | bw | +UA
Bicycle/Hip Lift: - | AB OB | HF | bw | UA LA
cardio: - | QD GL | CV |  | VL VM +RF GM +GA
Boat Pose: - | AB | HF | time | UA LA
Boomerang: - | AB | LB | bw | UA LA
Bounding for Distance: - | QD GL | CV HM | bw | VL VM +RF GM +GA +BF
Box Drill: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Box Hamstring Stretch: - |  |  | time
Box Jump and Step-Down: - | QD GL | CV | bw | VL VM +RF GM +GA
Box Jump Burpee: - | QD CH | GL SH ~AB | bw | VL VM +RF MC +GM +FD
Box Jump Over: - | QD GL | CV | bw | VL VM +RF GM +GA
Box Tuck Jump: - | QD GL | CV AB | bw | VL VM +RF GM +GA +LA
Broad Jump: - | QD GL | HM CV | bw | VL VM +RF GM +BF +GA
Broad Jump Over Hurdle: - | QD GL | HM CV | bw | VL VM +RF GM +BF +GA
Bulgarian Split Squat Jump: - | QD GL | HM CV | bw | VL VM +RF GM +GE +BF +GA
Burpee Broad Jump: - | QD CH | SH GL | bw | VL VM +RF MC +FD +GM
Burpee Over Step: - | QD CH | SH ~AB | bw | VL VM +RF MC +FD
Burpee/Mountain Climber: - | QD CH | SH AB | bw | VL VM +RF MC +FD +LA
Burpee/Tuck Jump: - | QD CH | SH AB | bw | VL VM +RF MC +FD +LA
Burpee/Press Up: - | QD CH | SH TR | bw | VL VM +RF MC +FD +TL +TA +TM
Butterfly Stretch: - |  |  | time
Alternating Pulldown - Bottom: Cable | LT | BI UB ~FA |  | UL LL +BR +BL +TE
Alternating Pulldown - Top: Cable | LT | BI UB ~FA |  | UL LL +BR +BL +TE
Rotational Lift: Cable | OB | AB SH |  | +UA +FD
Rotational Press: Cable | OB | AB CH SH |  | +UA +MC +FD +SD
Rotational Pull: Cable | OB UB | AB BI |  | RH +TE +UA +BR +BL
Rotational Push: Cable | OB CH | AB TR SH |  | MC +UC +LC +UA +TA +TM +FD
Seated Alternating Row: Cable | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Stability Pull: Cable | OB | AB LT |  | +UA +LL
Calf Roll: - |  |  | time
Calf Stretch: - |  |  | time
Good Morning: Cambered Bar, Safety Bar | HM LB | GL ~AB |  | BF IH +GM
Camel Pose: - |  |  | time
Carioca: - | QD GL AD | CV | bw | VL VM +RF GE +GM AM SA +GA
Cat and Cow: - |  |  | time
Chair Incline Plank: - | AB | SH ~OB | time | UA LA +FD
Chair Pistol Squat Assist: - | QD GL | HM | bw | VL VM +RF GM +GE +BF
Child's Pose: - |  |  | time
Child's Pose Side Stretch: - |  |  | time
Chin Up Hold: - | LT BI | UB ~FA | time | LL +UL BL BS +TE
Clapping/Plyometric Pull Up: - | LT | BI UB SH | bw | UL LL +BR +BL +TE ~RD
Clockwise Leg Circle: - | HF | GL AB | bw | +GM +LA
Cobra: - |  |  | time
Cocoon Crunch: - | AB | HF | bw | LA +UA
Commando Pull Up: - | LT | BI OB ~FA | bw | UL LL +BR +BL
Control Balance: - | AB | HF | time | UA LA
Copenhagen Plank - Ankle: - | AD | OB AB | time | SA +AM +UA
Copenhagen Plank - Knee: - | AD | OB AB | time | SA +AM +UA
Corkscrew: - | AB OB | HF | bw | LA +UA
Cossack Squat: - | QD GL AD | HM | bw | VL VM +RF GE GM AM +SA +BF
Counter Movement Jump: - | QD GL | CV | bw | VL VM +RF GM +GA
Cow Face Arms: - |  |  | time
Crab: - | AB TR | SH GL | time | UA LA TA TL +TM +FD +GM
Cross Jumps: - | QD CV | GL | bw | VL VM +RF GA +SO +GM
Cross-Body Mountain Climber: - | AB OB | SH QD | bw | LA +UA +FD +VL +VM
Cross Country Ski: Ski Erg |  |  | cardio
Front Squat - Cross Grip: Barbell | QD GL | AD ~AB ~LB |  | VL VM +RF GM +AM
Push Up - Crossed Leg: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Crow Pose: - | SH AB | TR FA | time | FD SD UA LA +TA +TM +FF
Curtsy Squat: - | GL QD | AD | bw | GE GM VL VM +RF +AM
Deep Squat Hold: - | QD GL | AD | time | VL VM +RF GM +AM
Deep Squat/Toe Reach: - | QD GL | HM | bw | VL VM +RF GM +BF +IH
Defensive Slide: - | QD AD | GL CV | bw | VL VM +RF AM SA +GE +GA
Depth Push Up: - | CH | SH TR | bw | MC +UC +LC +FD +TL +TA +TM
Doorway Pec Stretch: - |  |  | time
Double Dead Bug: - | AB |  | bw | UA LA
Double Rack Carry: Kettlebell | FA TP | QD SH ~AB | time | FF +FE UT MT +VL +VM +FD
Double Leg Curl: - | HM | GL CV | bw | BF IH +GM +GA
Battle Rope Double Waves: - |  |  | cardio
Double-Leg Kick: - | LB GL | HM | bw | GM +BF
Double-Leg Stretch: - | AB | HF SH | bw | LA +UA +FD
Dowel Romanian Deadlift: - | HM GL | LB | bw | BF IH GM
Dowel Shoulder Pass-Through: - | SH RC |  | bw | FD SD
Downward Dog/Cobra: - |  |  | time
Dragon Flag Hold: - | AB |  | time | UA LA
Drop Jump to Box: - | QD GL | CV | bw | VL VM +RF GM +GA
Drop the Buckets: - | SH | TR | bw | FD +SD +TA +TM
Duck Walk: - | QD GL | CV | bw | VL VM +RF GE +GM +GA
ATG Split Squat: Dumbbell, Smith Machine | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
FFE Goblet Split Squat: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
FFE Split Squat: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
FFE Split Squat with Riser: Dumbbell, Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
GHD Row: Dumbbell | UB LT TP | BI ~LB ~FA |  | RH +TE LL +UL MT +BR +BL
Kroc Row: Dumbbell, - | LT UB | BI TP ~LB ~FA |  | LL +UL RH +TE +MT +BR +BL
Larsen Bench Press: Dumbbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
PJR Pullover: Dumbbell | LT CH | TR ~FA |  | LL +UL MC +LC +TL
RFE Front-Rack Split Squat: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
RFE Goblet Split Squat with Riser: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
RFE Split Squat: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Romanian Deadlift to Row: Dumbbell | HM GL | UB LB BI ~AB ~FA |  | BF IH GM +RH +TE +BR +BL
Crunch: Dumbbell | AB |  |  | UA +LA
Deficit Lunge: Dumbbell | QD GL | HM AD ~AB |  | VL VM +RF GM +GE +BF +AM
Front Squat: Dumbbell | QD GL | AD ~AB ~LB |  | VL VM +RF GM +AM
Front-Rack Split Squat with Riser: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Goblet Lunge: Dumbbell, Kettlebell, Plate | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Goblet Split Squat with Riser: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Halo: Dumbbell, Plate | SH | ~AB |  | SD +FD
Heavy Partial Lateral Raise: Dumbbell | SH | ~TP |  | SD ~FD
High Row: Dumbbell | UB LT TP | BI ~FA |  | RH +TE UL +LL MT +BR +BL
Jump Squat: Dumbbell, Kettlebell, Plate | QD GL | ~CV ~AB |  | VL VM +RF GM
Kickstand Deadlift: Dumbbell, - | HM GL | LB ~AB |  | BF IH GM
Kneeling Bench Hammer Curl: Dumbbell | BI FA |  |  | BR +BL BO
Overhead Squat: Dumbbell | QD GL | SH AD ~AB |  | VL VM +RF GM +FD +SD +AM
Partial Lateral Raise: Dumbbell | SH | ~TP |  | SD ~FD
Pistol Squat: Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Pivot Lunge: Dumbbell, Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Radial/Ulnar Deviation: Dumbbell | FA |  |  | FF FE
Reverse Woodchop: Dumbbell | OB | AB SH |  | +UA +FD
Split-Stance Woodchop: Dumbbell | OB | AB SH |  | +UA +FD
Squat Clean: Dumbbell | QD GL HM | TP SH LB ~AB |  | VL VM +RF GM BF IH +UT +FD
Sumo Deadlift: Dumbbell, Kettlebell | GL HM AD | QD LB ~AB |  | GM BF IH AM +VL +VM
Thruster/Jump: Dumbbell | QD SH | GL TR ~AB |  | VL VM +RF FD +SD +GM +TA +TM
Dynamic Chest Stretch Wall or Post: - |  |  | time
Eccentric Nordic Curl: - | HM | GL | bw | BF IH +GM
Eccentric Chin Up: - | LT BI | UB ~FA | bw | LL +UL BL BS +TE
Elephant Walk: - | HM | CV GL | bw | BF IH +GA +GM
Russian Twist: Stability Ball | OB | AB | bw | +UA
Dead Bug: Stability Ball | AB |  | bw | UA LA
Hamstring Curl: Stability Ball | HM | GL CV | bw | BF IH +GM +GA
Jackknife: Stability Ball | AB | HF SH | bw | UA LA +FD
Pass: Stability Ball | AB | HF | bw | UA LA
Pike: Stability Ball | AB | SH HF | bw | LA +UA +FD
Wall Squat: Stability Ball | QD GL |  | bw | VL VM +RF GM
Explosive Wall Throw: Medicine Ball | SH CH | AB TR |  | FD SD MC +UC +LC +UA +TA +TM
Extended-Arm Scissor Kicks: - | AB | HF | bw | LA +UA
FFE Goblet Split Squat with Riser: Dumbbell, Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
FFE Split Squat with Riser: - | QD GL | HM ~AB | bw | VL VM +RF GM +GE +BF
Figure of Four Stretch: - |  |  | time
Flat-Back Spine Extension: - | LB | GL | bw | +GM
IT Band: Foam Roller |  |  | time
Glutes: Foam Roller |  |  | time
Pecs: Foam Roller |  |  | time
T-Spine Extension: Foam Roller |  |  | time
Forearm Stretch: - |  |  | time
Chest Dip - Forward Leaning: - | CH TR | SH | bw | LC +MC TL TA +TM +FD
Forwards/Backwards Leg Swing: - | HF GL | HM | bw | GM +BF +IH
Frankenstein Walk: - | HF HM | QD | bw | BF IH +VL +VM
Frog Stand: - | SH | TR AB FA | time | FD SD +TA +TM +UA +FF
Frog Stretch: - |  |  | time
Froggers: - | QD CH | SH GL | bw | VL VM +RF MC +UC +LC +FD +GM
Pallof Press: GHD | OB | AB |  | +UA
Sorenson Hold: GHD | LB | GL HM | time | +GM +BF
Anterior Chain and Core: GHD | AB | HF | bw | UA LA
Bent-Knee Hip Extension: GHD | GL | HM LB | bw | GM +BF
Hip Extension: GHD | GL HM | LB | bw | GM BF IH
Hip Flexor Stretch: GHD |  |  | time
Hip and Back Extension: GHD | LB GL | HM | bw | GM +BF +IH
Muscle Snatch: GHD | SH TP | GL LB |  | FD +SD UT +GM
Pigeon Pose: GHD, - |  |  | time
Posterior Chain: GHD | LB GL HM |  | bw | GM BF IH
Razor Curl: GHD | HM | GL LB | bw | BF IH +GM
Reverse Back Extension: GHD | GL LB | HM | bw | GM +BF +IH
Row: GHD | UB LT TP | BI ~LB | bw | RH +TE LL +UL MT +BR +BL
Sit Up to Parallel: GHD | AB | HF | bw | UA +LA
Spinal Decompression: GHD |  |  | time
German Hang: - | SH | LT ~FA | time | FD SD +LL
Half-Kneeling Alternating Overhead Press: Dumbbell, Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Half-Kneeling Landmine Press - Opposite Side: Barbell | SH | TR CH ~AB |  | FD +SD +TA +TM +UC
Half-Kneeling Landmine Press - Same Side: Barbell | SH | TR CH ~AB |  | FD +SD +TA +TM +UC
Half-Kneeling Chop: Cable | OB | AB SH |  | +UA +FD
Half-Kneeling Lift: Cable | OB | AB SH |  | +UA +FD
Half-Kneeling Rotational Lift: Cable | OB | AB SH |  | +UA +FD
Half-Kneeling Rotational Press: Cable | OB | AB CH SH |  | +UA +MC +FD +SD
Half-Kneeling Rotational Pull: Cable | OB UB | AB BI |  | RH +TE +UA +BR +BL
Half-Kneeling Rotational Push: Cable | OB CH | AB TR SH |  | MC +UC +LC +UA +TA +TM +FD
Half-Kneeling Stability Pull: Cable | OB | AB LT |  | +UA +LL
Half-Kneeling Stability Push: Cable | OB | AB CH |  | +UA +MC
Half-Kneeling Overhead Press: Dumbbell | SH | TR ~AB |  | FD +SD +TA +TM
Half Kneeling Rotational Chop: Cable | OB | AB SH |  | +UA +FD
Half-Kneeling Single-Arm Overhead Press: Dumbbell | SH | TR ~AB |  | FD +SD +TA +TM
Hamstring Roll: - |  |  | time
Handstand Walk: - | SH | TR AB | bw | FD +SD +TA +TM +UA
Hanging L Sit: - | AB | HF | time | LA +UA
Hanging Oblique Leg Raise: - | OB AB | HF | bw | LA +UA
Hanging Scapular Retraction: - | TP UB | SH | bw | LW +MT RH +TE +FD
Hanging Windshield Wiper: - | AB OB | HF LT | bw | LA +UA +LL
Heel Flicks: - | HM CV | GL | bw | BF IH GA ~SO +GM
Heel Flicks with Arm Drive: - | HM CV | GL | bw | BF IH GA ~SO +GM
Heel Flicks with Shuffle: - | HM CV | GL | bw | BF IH GA ~SO +GE
High Knees with Arm Drive: - | QD HF | CV | bw | RF +VL +GA
High Knees with Skipping Rope: - | QD HF | CV | bw | RF +VL +GA
High Knees/Forward Shuffle: - | QD HF | CV | bw | RF +VL +GA
High Leg Pull Facing Up: - | AB | HF | bw | LA +UA
High Leg Pulls Facing Up: - | AB | HF | bw | LA +UA
High Plank: - | AB | SH OB | time | UA LA +FD
High Plank Toe Touches: - | AB OB | SH | bw | UA LA +FD
High Scissor Kicks: - | AB | HF | bw | LA +UA
Hip CARs: - | HF GL |  | bw | GM
Hip Flow: - |  |  | time
Hip Rockers: - | GL AD |  | bw | GM AM SA
Hip Stretch: - |  |  | time
Hip Twist: - | OB GL |  | bw | GM
Hundred: - | AB | HF | time | UA +LA
Hundred Arm Reaches: - | AB | SH | time | UA +LA +FD
Hundred/Hug a Tree: - | AB | HF | time | UA +LA
Hundred/Leg Splits: - | AB | HF | time | UA +LA
Hurdle Hop: - | QD GL | CV | bw | VL VM +RF GM +GA
Hurdle Step-Over: - | HF GL | CV | bw | GM +GA
Husafell Carry: - | FA TP SH | QD ~AB | time | FF +FE UT MT FD SD +VL +VM
Ickey Shuffle with Cones: - | QD CV | GL | bw | VL VM +RF GA ~SO +GE
Incline Skull Crusher: Barbell | TR |  |  | TL +TA +TM
Incline Squeeze Press with Bench: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Isometric Neck Press: - | NK |  | time
Jog on the Spot: - |  |  | cardio
Jump Rope Side Swing: - |  |  | cardio
Jump Squat/180° Turn: - | QD GL | CV ~AB | bw | VL VM +RF GM +GA
Jumping Bulgarian Split Squat: - | QD GL | HM CV | bw | VL VM +RF GM +GE +BF +GA
Jumping Pull Up: - | LT | BI ~FA | bw | UL LL +BR +BL
Jefferson Curl: Kettlebell | LB HM | GL ~AB |  | BF IH +GM
RFE Front-Rack Split Squat with Riser: Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Bent Over Row: Kettlebell | UB LT TP | BI ~LB ~FA |  | RH +TE LL +UL MT +BR +BL
Bottom Up Curl: Kettlebell | BI FA |  |  | BL BS +BR FF +FE
Burpee Swing: Kettlebell | QD GL HM | CH SH ~AB |  | VL VM +RF GM BF IH +MC +FD
Cross-Body Carry: Kettlebell | FA OB | TP ~AB | time | FF +FE +UT
Curtsy Lunge: Kettlebell | GL QD | AD ~AB |  | GE GM VL VM +RF +AM
Floor Press: Kettlebell | CH TR | SH |  | MC +UC +LC TA TL +TM +FD
Front Raise: Kettlebell | SH | ~TP |  | FD ~SD
Glute Bridge: Kettlebell | GL | HM |  | GM +BF
Side Lunge: Kettlebell | QD GL AD | ~AB |  | VL VM +RF GM +GE AM +SA
Push Press: Kettlebell | SH | TR QD ~AB |  | FD +SD +TA +TM +VL +VM
Renegade Row: Kettlebell | UB LT TP | BI ~AB ~FA |  | RH +TE LL +UL MT +BR +BL
Reverse Lunge: Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Waiter Carry: Kettlebell | SH FA | TP ~AB | time | FD SD FF +FE +UT
Walking Lunge: Kettlebell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Kicks: - | QD HF | AB | bw | VL VM +RF +UA
Kneel to Stand: - | QD GL | HF | bw | VL VM +RF GM
Kneeling Alternating Overhead Press: Dumbbell, Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Kneeling Landmine Press: Barbell | SH | TR CH ~AB |  | FD +SD +TA +TM +UC
Kneeling Overhead: Dumbbell | SH | TR ~AB |  | FD +SD +TA +TM
Kneeling Overhead Press: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Kneeling Side Kick: - | GL AD | OB | bw | GE +GM SA +AM
Ladder Hopscotch: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Ladder in and Out: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Lat Roll: - |  |  | time
Lateral Bear Crawl: - | SH AB | QD OB | bw | FD SD UA LA +VL +VM
Lateral Bound: - | GL AD | QD CV | bw | GE +GM AM +SA +VL +VM +GA
Lateral Triceps Extension: Cable | TR |  |  | TA TL +TM
Lateral Ladder Two-Step: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Lateral Leg Swing: - | AD GL | HF | bw | AM +SA GM
Lateral Reaches: - | OB | QD GL | bw | +VL +VM +GM
Lateral Shuffle with Hip Circle: Band | GL AD | QD CV |  | GE +GM AM +SA +VL +VM +GA +SO
Lateral Shuffles: - | QD AD | GL CV | bw | VL VM +RF AM +SA +GE +GA
Leaning Lateral Raise: Cable | SH | ~TP |  | SD ~FD
Leg Stretch: - |  |  | time
Log Clean and Press: - | QD GL SH | TP TR HM ~AB |  | VL VM +RF GM FD +SD +UT +LW +TA +TM +BF +IH
Log Press: - | SH | TR TP ~AB |  | FD +SD +TL +TA +TM +UT +LW
Hip Abductor - Low: Cable | GL |  |  | GE +GM
Low Leg Pull Facing Up: - | AB | HF | bw | LA +UA
Low-Leg Hundred/Leg Splits: - | AB | HF | time | UA +LA
Clean and Press: Medicine Ball | SH QD GL | TP TR ~AB |  | FD +SD VL VM +RF GM +UT +LW +TA +TM
Granny Toss: Medicine Ball | GL QD | SH ~AB |  | GM VL VM +RF +FD
Kneeling Overhead Throw: Medicine Ball | SH TR | AB LT |  | FD SD TA TL +TM +UA +LL
Lunge: Medicine Ball | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Partner Russian Twist: Medicine Ball | OB | AB |  | +UA
Rotational Throw: Medicine Ball | OB | AB SH |  | +UA +FD
Scoop Toss: Medicine Ball | GL QD | SH ~AB |  | GM VL VM +RF +FD
Shotput Throw: Medicine Ball | SH CH | TR QD ~AB |  | FD SD MC +UC +LC +TA +TM +VL +VM
Side Slam: Medicine Ball | OB | AB SH LT |  | +UA +FD +LL
Snatch: Medicine Ball | QD GL SH | TP ~AB |  | VL VM +RF GM FD +SD +UT
Squat: Medicine Ball | QD GL | AD ~AB |  | VL VM +RF GM +AM
Mountain Climber with Twist: - | AB OB | SH QD | bw | LA +UA +FD +VL +VM
Neck Harness Extension: - | NK | 
Neck Pull: - | NK | 
Neck Pull with Bent Knees: - | NK | 
Neck Rotation: - | NK |  | bw
Neck Side Stretch: - |  |  | time
Neck-Harness Lateral Flexion: - | NK | 
Negative Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Oblique V Up: - | OB AB | HF | bw | UA LA
Offset Farmer's Walk: Dumbbell, Kettlebell | FA OB | TP ~AB | time | FF +FE +UT
One-Leg Pallof Lift: Cable | OB | AB |  | +UA
One-Leg Pallof Press: Cable | OB | AB |  | +UA
Open Book Stretch: - |  |  | time
Open-Leg Bent-Knee Rocker: - | AB | HF | bw | LA +UA
Open-Leg Rocker: - | AB | HF HM | bw | LA +UA +BF
Overhead Shoulder Stretch: - |  |  | time
Pancake Stretch: - |  |  | time
Partner Wheelbarrow Push Up: - | CH | SH TR AB | bw | MC +UC +LC +FD +TL +TA +TM +UA
Paused Dip: - | CH TR | SH | bw | LC +MC TL TA +TM +FD
Paused Air Squat: - | QD GL | HM AD | bw | VL VM +RF GM +AM ~BF
Paused Pull Up: - | LT | BI UB ~FA | bw | UL LL +BR +BL +TE
Paused Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Petersen Step-up: - | QD | GL | bw | VL VM +RF +GM +GE
Pivot Lunge: - | QD GL | HM ~AB | bw | VL VM +RF GM +GE +BF
Plank Alternating Leg Lift: - | AB GL | LB OB | bw | UA LA GM
Plank Body Saw: - | AB | SH | bw | UA LA +FD
Plank Jacks: - | AB | SH QD CV | bw | UA LA +FD +VL +VM +GA
Plank Jacks with Hip Dips: - | AB OB | SH | bw | UA +LA +FD
Plank Jacks with Shoulder Taps: - | AB | SH OB | bw | UA LA +FD
Plank Leg Lift: - | AB GL | LB | bw | UA LA GM
Plank Low Leg Lift: - | AB GL | LB | bw | UA LA GM
Plank Reach: - | AB | SH | bw | UA LA +FD
Plank with Arm Lifts: - | AB | SH | bw | UA LA +FD
Plank Hip Dips: - | OB AB | SH | bw | UA +LA +FD
Around the World: Plate | CH SH |  |  | MC +UC +LC FD +SD
Standing Calf Raise: Plate | CV |  |  | GA +SO
Neck Curl: Plate | NK | 
Neck Extension: Plate | NK | TP |  | +UT
Torture Twist: Plate | OB | AB |  | +UA
Plyometric Dip: - | CH TR | SH | bw | LC +MC TL TA +TM +FD
Pogo Jumps: - | CV | QD | bw | GA +SO +VL +VM
Poliquin Step-up: - | QD | GL | bw | VL VM +RF +GM +GE
Power Jacks: - | QD CV | SH | bw | VL VM +RF GA +SO +FD
Prone I/T/W/Y: - | UB TP | SH RC | bw | RH +TE LW +MT +FD
Prone I/Y/T: - | UB TP | SH | bw | RH +TE LW +MT +FD
Prone Neck Extension: - | NK | TP | bw | +UT
Pseudo Planche Push Up: - | CH SH | TR AB | bw | MC +UC +LC FD +SD +TL +TA +TM +UA
Pull Up Hold: - | LT BI | UB ~FA | time | UL LL BR +BL +TE
Pulse Squat: - | QD GL | ~AB | bw | VL VM +RF GM
Quad Pull: - |  |  | time
Quad Roll: - |  |  | time
Quad Stretch: - |  |  | time
Quadruped T Spine Rotation: - | UB OB |  | bw | RH +TE
Quick Feet: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
RFE Split Squat with Riser: Kettlebell, Dumbbell | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
RFE Split Squat with Riser: - | QD GL | HM ~AB | bw | VL VM +RF GM +GE +BF
Radial Deviation: Dumbbell | FA |  |  | FF FE
Reverse Nordic Curl: - | QD | HF | bw | VL VM +RF
Reverse Nordic Curl ALT: - | QD | HF | bw | VL VM +RF
Reverse Wood Chop - Split Stance: Kettlebell, Dumbbell | OB | AB SH |  | +UA +FD
Reverse Lunge with Hop: - | QD GL | HM CV | bw | VL VM +RF GM +GE +BF +GA
Reverse Plank Low Leg Raise: - | GL LB | HM | bw | GM +BF
Support Hold: Rings | TR CH | SH | time | TA TL +TM MC +UC +LC +FD
Rocking: - | LB AB |  | bw | UA LA
Rocking Prep: - | LB AB |  | bw | UA LA
Roll Over: - | AB | LB | bw | LA +UA
Roll Up: - | AB | HF | bw | LA +UA
Rolling Back: - | AB LB |  | bw | UA LA
Roman Chair Sit Up: - | AB | HF | bw | UA +LA
Rotational Chop: Cable | OB | AB SH |  | +UA +FD
Rounded Spine Stretch: - |  |  | time
Sandbag Bear Hug Carry: - | FA TP | QD ~AB | time | FF +FE UT MT +VL +VM
Sandbag Load to Platform: - | GL HM QD | LB TP ~FA |  | GM BF IH VL VM +RF +UT
Sandbag to Shoulder: - | GL HM QD | LB TP SH ~FA |  | GM BF IH VL VM +RF +UT +FD
Saw: - | OB | AB | bw | +UA
Scapular Push Up: - | SE | SH TR | bw | +FD +TL +TA +TM
Scissor Crossover Kick: - | AB | HF | bw | LA +UA
Scissor Kicks: - | AB | HF | bw | LA +UA
Scorpion Kick: - | GL LB | HM | bw | GM +BF
Scorpion Pose: - |  |  | time
Seal: - | AB | HF | bw | UA LA
Seal Jumps: - | QD CV | SH | bw | VL VM +RF GA +SO +FD
Seated Knee Tuck: - | AB | HF | bw | LA +UA
Seated Rope Pull: - | UB LT | BI ~FA |  | RH +TE LL +UL +BR +BL
Seated Toe Raise: - | TI | 
Serratus Wall Slide: - | SE | SH | bw | +FD
Shin Box: - |  |  | time
Shotgun Row: - | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Shoulder CARs: - | SH RC |  | bw | FD SD
Shoulder Bridge with Leg Circle: - | GL | HM AB | bw | GM +BF +LA
Shoulder Bridge with Leg Extensions: - | GL | HM | bw | GM +BF
Shoulder Stretch: - |  |  | time
Shrimp Squat: - | QD GL | HM | bw | VL VM +RF GM +BF
Shuttle Runs: - |  |  | cardio
Side Kick: - | GL AD | OB | bw | GE +GM SA +AM
Side Kneeling Leg Lift: - | GL AD |  | bw | GM AM SA
Side Leg Lift: - | GL AD |  | bw | GE +GM SA +AM
Side Plank Thread the Needle: - | OB | AB SH | bw | +UA +FD
Side Stretch: - |  |  | time
Side Lying Hip Raise: - | GL AD | OB | bw | GE +GM SA +AM
Side Lying Leg Kick: - | GL AD |  | bw | GE +GM SA +AM
Single Run with Ladder: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Single Arm Chest Press: Cable | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Single Arm Cross Body Triceps Extension: Cable | TR |  |  | TA TL +TM
Single Arm Bench Press: Dumbbell | CH | SH TR ~AB |  | MC +UC +LC +FD +TL +TA +TM
Single Arm Thruster: Dumbbell | QD SH | GL TR ~AB |  | VL VM +RF FD +SD +GM +TA +TM
Single Arm Incline Bench Press: Dumbbell | CH | SH TR ~AB |  | UC +MC +FD +TL +TA +TM
Single Arm Farmer's Walk: Kettlebell | FA OB | TP ~AB | time | FF +FE +UT
Single Arm Swing: Kettlebell | GL HM | LB SH ~AB |  | GM BF IH +FD
Lat Pulldown - Underhand: Single Arm | LT BI | UB ~FA |  | LL +UL BL BS +TE
Single Arm Suitcase Carry: - | FA OB | TP ~AB | time | FF +FE +UT
Single Leg Box Jump: - | QD GL | CV | bw | VL VM +RF GM +GE +GA
Single Leg Chop: Cable | OB | AB GL |  | +UA +GM +GE
Single Leg Lift: Cable | OB | AB GL |  | +UA +GM +GE
Single Leg Stability Pull: Cable | OB | AB GL |  | +UA +GM +GE
Single Leg Stability Push: Cable | OB | AB GL CH |  | +UA +GM +GE +MC
Single Leg Glute Bridge and Squeeze: - | GL | HM | bw | GM +GE +BF
Single Leg Hop: - | QD GL | CV | bw | VL VM +RF GM +GE +GA
Single Leg Deadlift: Kettlebell | HM GL | LB ~AB |  | BF IH GM +GE
Single Leg Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Sled Drag/Pull: - |  |  | cardio
Sled Rope Row: - | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Slider Mountain Climber: - | AB | SH QD | bw | LA +UA +FD +VL +VM
Sliding Eccentric Leg Curl: - | HM | GL CV | bw | BF IH +GM +GA
Single Leg Hip Thrust: Smith Machine | GL | HM |  | GM +GE +BF
Split Squat: Smith Machine | QD GL | HM ~AB |  | VL VM +RF GM +GE +BF
Snatch Grip Deadlift: Barbell | HM GL LB | TP QD ~FA ~AB |  | BF IH GM +UT +MT +VL +VM
Soleus Press: - | CV |  |  | SO ~GA
Speed Skater: - | GL AD | QD | bw | GE +GM AM SA +VL +VM
Speed Skater with Touchdown: - | GL AD | QD HM | bw | GE +GM AM SA +VL +VM +BF
Spiderman Mountain Climber: - | AB OB | SH QD | bw | UA LA +FD +VL +VM
Spiderman Plank Crunch: - | AB OB | SH | bw | UA LA +FD
Spiderman Push Up: - | CH | SH TR ~AB OB | bw | MC +UC +LC +FD +TL +TA +TM
Spine Twist/Leg Lift: - | OB | AB | bw | +UA
Spine Twist/Pulse: - | OB | AB | bw | +UA
Split Jacks: - | QD GL | CV SH | bw | VL VM +RF GM +GA +FD
Split Squat Jump: - | QD GL | HM CV | bw | VL VM +RF GM +GE +BF +GA
Split Stance Alternating Overhead Press: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Split Stance Rotational Lift: Cable | OB | AB SH |  | +UA +FD
Split Stance Rotational Pull: Cable | OB UB | AB BI |  | RH +TE +UA +BR +BL
Split Stance Rotational Push: Cable | OB CH | AB TR SH |  | MC +UC +LC +UA +TA +TM +FD
Split Stance Rotational Wood Chop: Cable | OB | AB SH |  | +UA +FD
Split Stance Overhead Press: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Split Stance Wood Chop: Kettlebell | OB | AB SH |  | +UA +FD
Squat Jacks with Reach: - | QD GL | SH CV | bw | VL VM +RF GM +FD +GA
Stability Push: Cable | OB | AB CH |  | +UA +MC
Staggered Shotgun Row: - | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Standing Calf Stretch: - |  |  | time
Standing Chest Stretch: - |  |  | time
Standing Hamstring Stretch: - |  |  | time
Standing Alternating Row: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Standing Single Arm Rotational Press: Cable | OB | AB CH SH |  | +UA +MC +FD +SD
Standing Single Arm Rotational Lift: - | OB | AB SH |  | +UA +FD
Star Jumps: - | QD GL | SH CV | bw | VL VM +RF GM +FD +GA
Star Plank: - | OB AB | SH | time | UA +LA +FD
Stir the Pot: - | AB | SH | bw | UA LA +FD
Chest Dip - Straight Bar: - | CH TR | SH | bw | LC +MC TL TA +TM +FD
Straight Leg Kickback: Cable | GL | HM |  | GM +BF
Suitcase Carry: - | FA OB | TP ~AB | time | FF +FE +UT
Superman/Flutter Kick: - | LB GL | HM | bw | GM +BF
Swan Dive: - | LB | GL | bw | +GM
Swim: - | LB GL | SH | bw | GM +FD
Swimming on the Mat: - | LB GL | SH | bw | GM +FD
T/Y/W Deltoid Fly: Suspension | SH UB | TP ~FA | bw | FD +SD RH +TE +LW
Ab Rollout/Fallout: Suspension | AB | LT SH | bw | UA LA +LL +FD
Body Saw: Suspension | AB | SH | bw | UA LA +FD
Hamstring Runner/Curl: Suspension | HM | GL | bw | BF IH +GM
Incline Push Up: Suspension | CH | SH TR ~AB | bw | LC +MC ~FD +TL +TA +TM
Pike: Suspension | AB | SH | bw | LA +UA +FD
Pistol Squat: Suspension | QD GL | HM | bw | VL VM +RF GM +GE +BF
Plank: Suspension | AB | SH | time | UA LA +FD
Power Pull: Suspension | UB LT | BI ~FA | bw | RH +TE LL +UL +BR +BL
Pull Up: Suspension | LT | BI UB ~FA | bw | UL LL +BR +BL +TE
Tabletop Hip Twist with Bent Knees: - | OB | AB | bw | +UA
Tabletop Stretch: - |  |  | time
Teaser: - | AB | HF | bw | UA LA
Teaser/Jackknife: - | AB | HF | bw | UA LA
Toe Reaches: - | HM | LB | bw | BF IH
Toe Elevated Romanian Deadlift: Barbell | HM GL | LB ~AB |  | BF IH GM
Torso Twist: - | OB | AB | bw | +UA
Towel Hang: - | FA | LT | time | FF +FE +LL
Towel Pull Up: - | LT | BI FA | bw | UL LL +BR +BL +FF
Towel Pull Up/Hang: - | LT | BI FA | bw | UL LL +BR +BL +FF
Triceps Stretch: - |  |  | time
Tuck Jump: - | QD GL | CV AB | bw | VL VM +RF GM +GA +LA
Tuck Jump with 180° Twist: - | QD GL | CV AB | bw | VL VM +RF GM +GA +UA
Tuck Planche: - | SH CH | AB TR | time | FD +SD MC +UC +LC +LA +TL +TA +TM
Typewriter Pull Up: - | LT | BI UB OB ~FA | bw | UL LL +BR +BL +TE
Tyre Flip: - | GL HM QD | LB TP SH ~FA |  | GM BF IH VL VM +RF +UT +FD
Ulnar Deviation: Dumbbell | FA |  |  | FF FE
V-Bar Lat Row: - | UB LT TP | BI ~FA |  | +TE RH LL +UL MT +BR +BL
W Drill with Cones: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Walking Knee Hug: - | HF GL | HM | bw | GM +BF
Wall Angel: - | SH UB |  | bw | FD SD RH +TE
Wall Chest Stretch: - |  |  | time
Wall Lat Stretch: - |  |  | time
Wall Tap Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Lat Pulldown - Wide Neutral Grip: Cable | LT | BI UB ~FA |  | UL +LL +BR +BL +TE
Windmill: - | OB | AB | bw | +UA
Windshield Wipers: - | AB OB | HF | bw | LA +UA
World's Greatest Stretch: - |  |  | time
X Drill with Cones: - | QD CV | GL | bw | VL VM +RF GA ~SO +GM
Yoga Thread the Needle: - |  |  | time
Yoke Walk: - | FA TP | QD GL ~AB | time | FF +FE UT MT +VL +VM +GM
Farmer's Walk: Kettlebell | FA TP | ~AB | time | FF +FE UT +MT
"""

internal val GOOGLE_TABLE: String get() = GOOGLE_TABLE_0

private const val GOOGLE_ALIASES_0 = """
Active hang with pull-up bar = Dead Hang
Alternating cable chest press = Alternating Chest Press (Cable)
Alternating curtsy lunges = Alternating Curtsy Lunge
Alternating dumbbell bench press = Alternating Bench Press (Dumbbell)
Alternating dumbbell bent-over row = Alternating Bent Over Row (Dumbbell)
Alternating dumbbell renegade row = Alternating Renegade Row (Dumbbell)
Alternating incline dumbbell bench press = Alternating Incline Bench Press (Dumbbell)
Alternating leg raises = Alternating Leg Raise
American kettlebell swing = American Swing (Kettlebell)
Archer press-up = Archer Push Up
Archer pull-up pull-up bar = Archer Pull Up
ASkip = A-Skip
Assisted chin-up = Chin Up (Assisted)
Assisted pull-up = Pull Up (Assisted)
Axle bar deadlift = Deadlift (Axle Bar)
B-stance barbell Romanian deadlift = B-Stance Romanian Deadlift (Barbell)
Back lever hold = Back Lever
Back squat with safety bar = Squat (Safety Bar)
Band woodchop horizontal = Wood Chop - Horizontal (Band)
Band-assisted chin-up with squat rack = Chin Up (Assisted)
Band-assisted neck rotation = Neck Rotation (Band)
Banded bent-over row = Bent Over Row (Band)
Banded bicep curl = Bicep Curl (Band)
Banded chest fly = Chest Fly (Band)
Banded chest press = Chest Press (Band)
Banded clamshell = Clamshell (Band)
Banded donkey kick = Donkey Kick (Band)
Banded face pull = Face Pull (Band)
Banded finger extension = Finger Extension (Band)
Banded front raise = Front Raise (Band)
Banded glute bridge = Glute Bridge (Band)
Banded goblet squat = Goblet Squat (Band)
Banded hip thrust with bench = Hip Thrust (Band)
Banded incline bench press = Incline Bench Press (Band)
Banded isometric sleeper stretch = Isometric Sleeper Stretch (Band)
Banded jump squat = Jump Squat (Band)
Banded lateral raise = Lateral Raise (Band)
Banded lateral walk = Lateral Band Walks
Banded monster walk = Monster Walk
Banded no-money curl = No-Money Curl (Band)
Banded Nordic hamstring curl = Nordic Hamstring Curl
Banded partner sprint = Partner Sprint (Band)
Banded press-up = Push Up (Band)
Banded pulse squat = Pulse Squat (Band)
Banded reverse fly = Reverse Fly (Band)
Banded reverse woodchops = Reverse Wood Chop (Band)
Banded Romanian deadlift = Romanian Deadlift (Band)
Banded seated hip abduction = Seated Hip Abduction (Band)
Banded shoulder dislocate = Shoulder Dislocate (Band)
Banded shoulder press = Shoulder Press (Band)
Banded Spanish squat = Spanish Squat (Band)
Banded terminal knee extension = Terminal Knee Extension (Band)
Banded tricep extension = Triceps Extension (Band)
Banded Turkish get-up = Turkish Get Up (Band)
Banded woodchops = Wood Chop (Band)
Banded Zottman curl = Zottman Curl (Band)
Bar muscle-up = Muscle Up
Barbell 21s = 21s Bicep Curl
Barbell arm-blaster curl = Biceps Curl (with Arm Blaster) (Barbell)
Barbell back squat = Squat (Barbell)
Barbell board press = Bench Press - Board (Barbell)
Barbell Bradford press = Standing Bradford Press (Barbell)
Barbell French press = French Press (Barbell)
Barbell guillotine press (to upper chest) = Guillotine Bench Press (Barbell)
Barbell hip thrust with bench = Hip Thrust (Barbell)
Barbell landmine row = Landmine Row
Barbell landmine shoulder press = Landmine Press
Barbell landmine T-bar row = T Bar Row
Barbell lat pullover = Pullover (Barbell)
Barbell Meadows landmine row = Meadows Row
Barbell pin press (bench height) = Bench Press - Pin (Barbell)
Barbell preacher curl with adjustable bench = Preacher Curl (Barbell)
Barbell push press = Push Press
Barbell reverse-grip row = Bent Over Row - Underhand (Barbell)
Barbell shoulder press = Overhead Press (Barbell)
Barbell skull crusher/close-grip press = Skullcrusher to Close Grip Press (Barbell)
Barbell Spoto bench press = Bench Press - Spoto (Barbell)
Barbell trap-bar shrug = Shrug (Trap Bar)
Barbell tricep floor press = Triceps Floor Press (Barbell)
Battle ropes alternating waves = Battle Rope Alternating Waves
Behind-the-neck barbell push press = Behind The Neck Push Press (Barbell)
Behind-the-neck Smith machine press = Behind The Neck Press (Smith Machine)
Belt squat = Belt Squat (Machine)
Bent-knee cable kickback = Bent Knee Kickback (Cable)
Bent-over row with dumbbells = Bent Over Row (Dumbbell)
Bicep curl machine = Bicep Curl (Machine)
Bike = Cycling
Bike intervals standing = cardio
Box step-ups = Step-up
BSkip = B-Skip
Bulgarian dumbbell split squat with bench = Bulgarian Split Squat (Dumbbell)
Bulgarian split squat jumps (right) with bench = Bulgarian Split Squat Jump
Cable alternating pulldowns (bottom) with bench = Alternating Pulldown - Bottom (Cable)
Cable alternating pulldowns (top) with bench = Alternating Pulldown - Top (Cable)
Cable chop = Wood Chop (Cable)
Cable crossover fly = Cable Crossover
Cable crunch kneeling = Cable Crunch
Cable external rotation = Shoulder External Rotation (Cable)
Cable face pull with external rotation = Face Pull (Cable)
Cable hip extension = Standing Hip Extension (Cable)
Cable internal rotation = Shoulder Internal Rotation (Cable)
Cable lift = Standing Lift (Cable)
Cable rope hammer curl = Hammer Curl (with Rope) (Cable)
Cable rope overhead extension = Overhead Triceps Extension (Cable)
Cable seated alternating rows = Seated Alternating Row (Cable)
Cable straight arm pulldown rope = Straight Arm Pulldown (with Rope) (Cable)
Cable V-bar pulldown = Lat Pulldown - Neutral Grip (Cable)
Cable V-bar tricep pushdown = Triceps Pushdown (Cable - V Bar)
Cable woodchop = Wood Chop (Cable)
Calf press = Calf Press (Machine)
Cambered-bar good morning = Good Morning (Cambered Bar)
Chest fly machine = Chest Fly
Chest press machine = Chest Press (Machine)
Chest-supported barbell incline row = Incline Row (Barbell)
Chest-supported barbell row = Chest Supported Row (Barbell)
Chest-supported dumbbell row with adjustable bench = Chest Supported Row (Dumbbell)
Close-grip cable lat pulldown with bench = Lat Pulldown - Close Grip (Cable)
Close-grip cable seated row = Seated Row - Neutral Grip (Cable)
Copenhagen plank (ankle) = Copenhagen Plank - Ankle
Copenhagen plank (knee) = Copenhagen Plank - Knee
Counter movement jump (CMJ) = Counter Movement Jump
Cross-country ski with ski erg = Cross Country Ski (Ski Erg)
Cross-grip barbell front squat with squat rack = Front Squat - Cross Grip (Barbell)
Crossed-leg press-up = Push Up - Crossed Leg
Crunches = Crunch
Cuban dumbbell rotation/press = Cuban Press (Dumbbell)
Curtsy lunge = Curtsy Lunge (Bodyweight)
Deadbug = Dead Bug
Decline press-up with bench = Decline Push Up
Decline press-up with box = Decline Push Up
Decline sit-up = Sit Up (Decline)
Depth press-up = Depth Push Up
Diamond press-up = Diamond Push Up
Double kettlebell rack carry = Double Rack Carry (Kettlebell)
Double waves with battle ropes = Battle Rope Double Waves
Downward-facing dog = Downward Dog
Dumbbell around the world = Around the World
Dumbbell concentration curl with bench = Concentration Curl (Dumbbell)
Dumbbell farmer's walk = Farmers Walk (Dumbbell)
Dumbbell fly with bench = Chest Fly (Dumbbell)
Dumbbell forward lunge = Lunge (Dumbbell)
Dumbbell forward lunge biceps curl = Lunge with Bicep Curl (Dumbbell)
Dumbbell forward lunge to bicep curl = Lunge with Bicep Curl (Dumbbell)
Dumbbell hip thrust with bench = Hip Thrust (Dumbbell)
Dumbbell incline hammer curl with adjustable bench = Incline Hammer Curl (Dumbbell)
Dumbbell lat pullover = Pullover (Dumbbell)
Dumbbell lateral lunge = Side Lunge (Dumbbell)
Dumbbell pinwheel curl = Cross Body Hammer Curl (Dumbbell)
Dumbbell pullover with bench = Pullover (Dumbbell)
Dumbbell rear delt flyes = Reverse Fly (Dumbbell)
Dumbbell Russian twist = Russian Twist (Weighted)
Dumbbell seated calf raise with bench = Seated Calf Raise (Dumbbell)
Dumbbell skull crusher with bench = Skullcrusher (Dumbbell)
Dumbbell squeeze press with bench = Squeeze Press (Dumbbell)
Dumbbell walking lunge with bicep curl = Lunge with Bicep Curl (Dumbbell)
Elbow-to-knee crunch = Elbow to Knee
Elliptical cross trainer = Elliptical Machine
Exercise ball back extension = Back Extension on Exercise Ball (Stability Ball)
Exercise ball crunches = Crunch (Stability Ball)
Exercise ball dead bug = Dead Bug (Stability Ball)
Exercise ball dumbbell chest press = Press on Exercise Ball (Dumbbell)
Exercise ball hamstring curl = Hamstring Curl (Stability Ball)
Exercise ball jackknife = Jackknife (Stability Ball)
Exercise ball pass = Pass (Stability Ball)
Exercise ball pike = Pike (Stability Ball)
Exercise ball press-up = Push Up (on Stability Ball) (Stability Ball)
Exercise ball Russian twist = Russian Twist (Stability Ball)
Exercise ball wall squat = Wall Squat (Stability Ball)
Exercise bike = Cycling (Indoor)
Explosive medicine ball chest pass = Chest Pass (Medicine Ball)
Explosive medicine ball wall throw = Explosive Wall Throw (Medicine Ball)
Face pull with cable machine = Face Pull (Cable)
Farmer's walk with kettlebell = Farmer's Walk (Kettlebell)
FFE dumbbell goblet split squat with riser = FFE Goblet Split Squat with Riser (Dumbbell)
FFE dumbbell split squat with riser = FFE Split Squat with Riser (Dumbbell)
FFE kettlebell goblet split squat with riser = FFE Goblet Split Squat with Riser (Kettlebell)
FFE kettlebell split squat with riser = FFE Split Squat with Riser (Kettlebell)
Fire hydrant = Fire Hydrant (Bodyweight)
Foam roll glutes = Glutes (Foam Roller)
Foam roll IT band = IT Band (Foam Roller)
Foam roll pecs = Pecs (Foam Roller)
Foam roller T-spine extension = T-Spine Extension (Foam Roller)
Forearm plank = Plank
Forward lunge = Lunge (Bodyweight)
Forward-leaning dips with dip bar = Chest Dip - Forward Leaning
Frog jump = Frog Jumps
GHD anterior chain and core = Anterior Chain and Core (GHD)
GHD back extension = Back Extension
GHD bent-knee hip extension = Bent-Knee Hip Extension (GHD)
GHD glute-ham raise = Glute Ham Raise
GHD hip extension = Hip Extension (GHD)
GHD hip flexor stretch = Hip Flexor Stretch (GHD)
GHD hip-and-back extension = Hip and Back Extension (GHD)
GHD muscle snatch = Muscle Snatch (GHD)
GHD oblique crunch = Oblique Crunch
GHD Pallof press = Pallof Press (GHD)
GHD pigeon pose = Pigeon Pose (GHD)
GHD posterior chain = Posterior Chain (GHD)
GHD razor curl = Razor Curl (GHD)
GHD reverse back extension = Reverse Back Extension (GHD)
GHD row = Row (GHD)
GHD Russian twist = Russian Twist
GHD sit-up = Sit Up
GHD sit-up to parallel = Sit Up to Parallel (GHD)
GHD Sorenson hold = Sorenson Hold (GHD)
GHD spinal decompression = Spinal Decompression (GHD)
Glute kickback = Glute Kickback (Machine)
Good mornings with barbell = Good Morning (Barbell)
Guillotine press with barbell = Guillotine Bench Press (Barbell)
Hack squat calf raise = Hack Calf Raise (Machine)
Half-kneeling alternating dumbbell overhead press = Half-Kneeling Alternating Overhead Press (Dumbbell)
Half-kneeling alternating kettlebell overhead press = Half-Kneeling Alternating Overhead Press (Kettlebell)
Half-kneeling barbell landmine press (opposite side) = Half-Kneeling Landmine Press - Opposite Side (Barbell)
Half-kneeling barbell landmine press (same side) = Half-Kneeling Landmine Press - Same Side (Barbell)
Half-kneeling cable chop = Half-Kneeling Chop (Cable)
Half-kneeling cable lift = Half-Kneeling Lift (Cable)
Half-kneeling cable Pallof press = Pallof Press (Cable)
Half-kneeling cable rotational lift = Half-Kneeling Rotational Lift (Cable)
Half-kneeling cable rotational press = Half-Kneeling Rotational Press (Cable)
Half-kneeling cable rotational pull = Half-Kneeling Rotational Pull (Cable)
Half-kneeling cable rotational push = Half-Kneeling Rotational Push (Cable)
Half-kneeling cable stability pull = Half-Kneeling Stability Pull (Cable)
Half-kneeling cable stability push = Half-Kneeling Stability Push (Cable)
Half-kneeling dumbbell overhead press = Half-Kneeling Overhead Press (Dumbbell)
Half-kneeling rotational chop with cable machine = Half Kneeling Rotational Chop (Cable)
Half-kneeling single-arm dumbbell overhead press = Half-Kneeling Single-Arm Overhead Press (Dumbbell)
Hand gripper = Gripper Hands (Machine)
Handstand press-up = Handstand Push Up
Hanging knee raise with pull-up bar = Hanging Knee Raise
Hanging oblique knee raise with pull-up bar = Hanging Oblique Knee Raise
Hanging oblique leg raise with pull-up bar = Hanging Oblique Leg Raise
Hanging pull-up bar leg raise = Hanging Leg Raise
Hanging windscreen wiper = Hanging Windshield Wiper
High row = High Row (Machine)
High side plank = Side Plank
Hip abduction = Hip Abductor (Machine)
Hollow body hold = Hollow Hold
"""

private const val GOOGLE_ALIASES_1 = """
Hollow body rocks = Hollow Rock
Inchworms = Inchworm
Incline barbell bench press = Incline Bench Press (Barbell)
Incline barbell skull crusher = Incline Skull Crusher (Barbell)
Incline bench press-up = Incline Push Up
Incline box press-up = Incline Push Up (on Box)
Incline chest press = Incline Chest Press (Machine)
Incline dumbbell bench press = Incline Bench Press (Dumbbell)
Incline dumbbell curl = Incline Curl (Dumbbell)
Incline dumbbell squeeze press with bench = Incline Squeeze Press with Bench (Dumbbell)
Incline leg press = Leg Press (Machine)
Iso-lateral machine row = Iso-Lateral Row (Machine)
Jack knives = Jackknife Sit Up
Jump lunges = Lunge with Jump
Jumping Bulgarian split squat (left) with bench = Jumping Bulgarian Split Squat
Jumping pull-up with squat rack = Jumping Pull Up
Kettlebell forward lunge = Lunge (Kettlebell)
Kettlebell lateral lunge = Side Lunge (Kettlebell)
Kettlebell reverse woodchops = Reverse Wood Chop (Kettlebell)
Kettlebell single-arm clean = Clean (Kettlebell)
Kipping handstand press-up = Handstand Push Up
Kipping/Butterfly pull-up = Kipping Pull Up
Knee press-up = Push Up (Knees)
Kneeling alternating dumbbell overhead press = Kneeling Alternating Overhead Press (Dumbbell)
Kneeling alternating kettlebell overhead press = Kneeling Alternating Overhead Press (Kettlebell)
Kneeling barbell landmine press = Kneeling Landmine Press (Barbell)
Kneeling dumbbell overhead = Kneeling Overhead (Dumbbell)
Kneeling kettlebell overhead press = Kneeling Overhead Press (Kettlebell)
L-sit pull-up = L Pull Up
Landmine barbell bent-over row = Landmine Row
Lateral cable tricep extension = Lateral Triceps Extension (Cable)
Lateral shuffle with hip circle band = Lateral Shuffle with Hip Circle (Band)
Leaning cable lateral raise = Leaning Lateral Raise (Cable)
Leg abductor = Hip Abductor (Machine)
Leg adductor = Hip Adductor (Machine)
Leg extension machine = Leg Extension (Machine)
Leg press horizontal = Horizontal Leg Press (Machine)
Leg press narrow stance = Leg Press - Narrow Stance (Machine)
Leg raises = Flat Leg Raise
Low cable hip abduction = Hip Abductor - Low (Cable)
Low side plank = Side Plank
Lying leg curl machine = Lying Leg Curl (Machine)
Man maker = Man Maker (Dumbbell)
Medicine ball clean and press = Clean and Press (Medicine Ball)
Medicine ball granny toss = Granny Toss (Medicine Ball)
Medicine ball jump squat = Jump Squat (Medicine Ball)
Medicine ball kneeling overhead throw = Kneeling Overhead Throw (Medicine Ball)
Medicine ball lunge = Lunge (Medicine Ball)
Medicine ball overhead throw = Catch and Overhead Throw (Medicine Ball)
Medicine ball partner chest pass = Chest Pass (Medicine Ball)
Medicine ball partner Russian twist = Partner Russian Twist (Medicine Ball)
Medicine ball rotational throw = Rotational Throw (Medicine Ball)
Medicine ball scoop toss = Scoop Toss (Medicine Ball)
Medicine ball shotput throw = Shotput Throw (Medicine Ball)
Medicine ball side slam = Side Slam (Medicine Ball)
Medicine ball slam = Overhead Slam (Medicine Ball)
Medicine ball snatch = Snatch (Medicine Ball)
Medicine ball squat = Squat (Medicine Ball)
Medicine ball toe touch = Toe Touch
Mini band squat = Squat (Band)
Neck rotation (right) = Neck Rotation
Neck rotations = Neck Rotation
Negative press-up = Negative Push Up
Offset farmer's walk with dumbbells' = Offset Farmer's Walk (Dumbbell)
Offset farmer's walk with kettlebell = Offset Farmer's Walk (Kettlebell)
One-leg pallof lift with cable machine = One-Leg Pallof Lift (Cable)
One-leg pallof press with cable machine = One-Leg Pallof Press (Cable)
Pallof press with cable machine = Pallof Press (Cable)
Pallof press/lift with cable machine = Pallof Press (Cable)
Parallel bar leg raise = Vertical Leg Raise (on Parallel Bars)
Partner floor glute-ham raise = Glute Ham Raise
Partner wheelbarrow press-up = Partner Wheelbarrow Push Up
Paused barbell bench press = Pause Bench Press (Barbell)
Pendulum squat = Pendulum Squat (Machine)
Pike press-up = Pike Push Up
Planche lean = Lean Planche
Plank alternating leg lifts = Plank Alternating Leg Lift
Plank/Hip dips = Plank Hip Dips
Plank/leg lifts = Plank Leg Lift
Plate around the world = Around the World (Plate)
Plate calf raise = Standing Calf Raise (Plate)
Plate chin-up = Chin Up (Weighted)
Plate goblet lunge = Goblet Lunge (Plate)
Plate goblet squat = Goblet Squat (Plate)
Plate jump squat = Jump Squat (Plate)
Plate neck curl = Neck Curl (Plate)
Plate neck extension = Neck Extension (Plate)
Plate plank = Plank (Weighted)
Plate pulse squat = Pulse Squat (Plate)
Plate Svend press = Svend Press
Plate torture twist = Torture Twist (Plate)
Plate-loaded chest press = Chest Press (Machine)
Plate-loaded high row = High Row (Machine)
Plyo press-up = Plyo Push Up
Plyo press-up/clap = Clap Push Up
Preacher curl = Preacher Curl (Machine)
Pseudo-planche press-up = Pseudo Planche Push Up
Pullover machine = Pullover (Machine)
Radial deviation with dumbbell = Radial Deviation (Dumbbell)
Reverse back extension = Reverse Hyperextension
Reverse barbell curl = Reverse Curl (Barbell)
Reverse fly = Reverse Fly (Machine)
Reverse kettlebell woodchops/split stance = Reverse Wood Chop - Split Stance (Kettlebell)
Reverse plank low leg raises = Reverse Plank Low Leg Raise
Reverse woodchops/dumbbell split stance = Reverse Wood Chop - Split Stance (Dumbbell)
Reverse-grip barbell bench press = Bench Press - Reverse Grip (Barbell)
Reverse-grip cable pulldown with bench = Lat Pulldown - Underhand (Cable)
Reverse-grip cable pushdown = Reverse Grip Pushdown (Cable)
RFE kettlebell split squat with riser = RFE Split Squat with Riser (Kettlebell)
RFE split squat with dumbbell and riser = RFE Split Squat with Riser (Dumbbell)
Ring muscle-up = Muscle Up
Ring support hold = Support Hold (Rings)
Romanian deadlift = Romanian Deadlift (Barbell)
Romanian deadlift with kettlebell = Romanian Deadlift (Kettlebell)
Romanian deadlift with kettlebells = Romanian Deadlift (Kettlebell)
Rope climb = Rope Climb (Rope)
Rotational cable chop = Rotational Chop (Cable)
Safety bar squat = Squat (Safety Bar)
Safety squat bar good morning = Good Morning (Safety Bar)
Scapular press-up = Scapular Push Up
Seated band row = Seated Row (Band)
Seated banded knee abduction = Seated Hip Abduction (Band)
Seated barbell good morning = Seated Good Morning (Barbell)
Seated cable chest press = Seated Chest Press (Cable)
Seated cable shoulder press = Shoulder Press (Cable)
Seated dumbbell overhead press = Seated Overhead Press (Dumbbell)
Seated leg curl = Seated Leg Curl (Machine)
Seated Smith machine behind the neck press = Behind The Neck Press (Smith Machine)
Seated Smith machine shoulder press = Seated Shoulder Press (Smith Machine)
Shoulder bridge single-leg raise = Single Leg Bridge
Shoulder press = Shoulder Press (Machine)
Shoulder stretch (right) = Shoulder Stretch
Shrug = Shrug (Machine)
Side lunge = Side Lunge (Bodyweight)
Side-lying dumbbell external rotation = Lying External Shoulder Rotation (Dumbbell)
Side-lying dumbbell lateral raise = Lying Lateral Raise (Dumbbell)
Single leg curl = Standing Single Leg Curl
Single leg extension = Leg Extension (Single Leg)
Single leg press = Leg Press (Single Leg)
Single-arm cable chest press = Single Arm Chest Press (Cable)
Single-arm cable cross-body extension = Single Arm Cross Body Triceps Extension (Cable)
Single-arm cable seated row = Single Arm Row (Cable)
Single-arm dumbbell bench press = Single Arm Bench Press (Dumbbell)
Single-arm dumbbell bent-over row = Bent Over One Arm Row (Dumbbell)
Single-arm dumbbell clean = Clean (Dumbbell)
Single-arm dumbbell snatch = One Arm Snatch (Dumbbell)
Single-arm dumbbell thruster = Single Arm Thruster (Dumbbell)
Single-arm incline dumbbell bench press = Single Arm Incline Bench Press (Dumbbell)
Single-arm kettlebell farmer's walk = Single Arm Farmer's Walk (Kettlebell)
Single-arm kettlebell snatch = One Arm Snatch (Kettlebell)
Single-arm kettlebell swing = Single Arm Swing (Kettlebell)
Single-arm kneeling pulldown = Lat Pulldown (Single Arm)
Single-arm reverse-grip cable lat pulldown = Lat Pulldown - Underhand (Single Arm)
Single-leg barbell deadlift = Single Leg Deadlift (Barbell)
Single-leg box jumps = Single Leg Box Jump
Single-leg cable chop = Single Leg Chop (Cable)
Single-leg cable lift = Single Leg Lift (Cable)
Single-leg cable stability pull = Single Leg Stability Pull (Cable)
Single-leg cable stability push = Single Leg Stability Push (Cable)
Single-leg calf raise = Single Leg Standing Calf Raise (Bodyweight)
Single-leg dumbbell deadlift = Single Leg Deadlift (Dumbbell)
Single-leg dumbbell Romanian deadlift = Single Leg Romanian Deadlift (Dumbbell)
Single-leg kettlebell deadlift = Single Leg Deadlift (Kettlebell)
Single-leg press-up = Single Leg Push Up
Skipping rope = Jump Rope
Slider mountain climbers = Slider Mountain Climber
Smith machine back squat = Squat (Smith Machine)
Smith machine close-grip bench press = Bench Press - Close Grip (Smith Machine)
Smith machine shoulder press standing = Overhead Press (Smith Machine)
Snatch-grip barbell deadlift = Snatch Grip Deadlift (Barbell)
Spiderman press-up = Spiderman Push Up
Spine twists = Spine Twist
Split squat = Split Squat (Bodyweight)
Split-stance alternating kettlebell overhead press = Split Stance Alternating Overhead Press (Kettlebell)
Split-stance cable rotational lift = Split Stance Rotational Lift (Cable)
Split-stance cable rotational pull = Split Stance Rotational Pull (Cable)
Split-stance cable rotational push = Split Stance Rotational Push (Cable)
Split-stance cable rotational woodchop = Split Stance Rotational Wood Chop (Cable)
Split-stance kettlebell overhead press = Split Stance Overhead Press (Kettlebell)
Split-stance kettlebell woodchop = Split Stance Wood Chop (Kettlebell)
Squat = Squat (Bodyweight)
Squat jumps = Jump Squat
Squat rack band-assisted pull-up = Assisted Pull Up (Band)
Squat rack barbell decline bench press = Decline Bench Press (Barbell)
Squat rack ring dip = Ring Dip
Stability cable push = Stability Push (Cable)
Standing cable row = Standing Row (v Bar) (Cable)
Standing dumbbell Arnold press = Arnold Press (Dumbbell)
Standing leg curl = Standing Leg Curl (Machine)
Standing rows alternating with cable machine = Standing Alternating Row (Cable)
Standing single-arm cable rotational press = Standing Single Arm Rotational Press (Cable)
Standing single-arm dumbbell preacher curl = Standing Preacher Curl (Dumbbell)
Step-ups with bench = Step-up
Stiff-leg barbell deadlift = Stiff Leg Deadlift (Barbell)
Straight bar dip = Chest Dip - Straight Bar
Straight-arm pulldown = Straight Arm Pulldown (Cable)
Straight-bar cable pushdown = Triceps Pushdown (Cable - Straight Bar)
Straight-leg cable kickback = Straight Leg Kickback (Cable)
Sumo squat with barbell = Sumo Squat (Barbell)
Suspended tricep extension = Triceps Extension (Suspension)
Tibialis raise = Tibialis Raise (Machine)
Toe-elevated barbell Romanian deadlift = Toe Elevated Romanian Deadlift (Barbell)
Treadmill run = Running (Treadmill)
Treadmill walk = Walking (Treadmill)
Tricep bench dips = Bench Dip
Tricep dip from bench = Bench Dip
Tricep press-up = Push Up - Close Grip
Tricep rope pushdown = Triceps Pushdown (Cable - Rope)
Tricep stretches = Triceps Stretch
TRX ab rollout/fallout = Ab Rollout/Fallout (Suspension)
TRX body saw = Body Saw (Suspension)
TRX chest fly = Chest Fly (Suspension)
TRX hamstring runner/curl = Hamstring Runner/Curl (Suspension)
TRX incline press-up = Incline Push Up (Suspension)
TRX pike = Pike (Suspension)
TRX pistol squat = Pistol Squat (Suspension)
TRX plank = Plank (Suspension)
TRX power pull = Power Pull (Suspension)
TRX press-up = Push Up (Suspension)
TRX pull-up = Pull Up (Suspension)
TRX row = Row (Suspension)
TRX squat = Squat (Suspension)
TRX suspended triceps extension = Triceps Extension (Suspension)
TRX T/Y/W deltoid fly = T/Y/W Deltoid Fly (Suspension)
Ulnar deviation with dumbbells = Ulnar Deviation (Dumbbell)
V-squat = V Squat (Machine)
V-ups = V Up
Vertical chest press = Chest Press (Machine)
Walk = Walking
Wall sit with squat rack = Wall Sit
Wall tap press-up = Wall Tap Push Up
Weight plate halo = Halo (Plate)
Weighted back extension = Back Extension (Weighted)
Weighted sit-up = Sit Up (Weighted)
Wide neutral-grip bar lat pulldown = Lat Pulldown - Wide Neutral Grip (Cable)
Wide press-up = Wide Push Up
Wide-grip barbell curl = Bicep Curl - Wide Grip (Barbell)
Wide-grip cable lat pulldown with bench = Lat Pulldown - Wide Grip (Cable)
"""

internal val GOOGLE_ALIASES: String get() = GOOGLE_ALIASES_0 + GOOGLE_ALIASES_1
