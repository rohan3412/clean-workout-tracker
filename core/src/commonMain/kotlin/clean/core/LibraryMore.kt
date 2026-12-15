package clean.core

/*
 * More built-in exercises, generated from the open exercise dataset that openGym ships
 * (hasaneyldrm/exercises-dataset). Only facts were taken: names, equipment and muscles. The names
 * were rewritten into the `Movement (Equipment)` form by a script, so some read less naturally than
 * the hand-written table in Library.kt; correct a line here when one is wrong. Same line format,
 * with `~` marking a minor muscle; the split into supporting and minor was made by rule (grip, trunk
 * and lower-leg helpers are minor).
 * Nothing here duplicates the hand-written table or its aliases.
 */
private const val MORE_0 = """
3/4 Sit Up: - | AB | ~LB | bw | UA +LA
45 Degrees One Leg Press: Machine | QD GL | HM ~CV |  | VL VM +RF GM +GE +BF
45° Leg Press (side Pov): Machine | QD GL | HM AD ~CV |  | VL VM +RF GM +AM ~BF
45° Side Bend: - | AB | OB | bw | UA +LA
45в° Calf Press: Machine | CV |  |  | GA +SO
45в° Leg Press (back Pov): Machine | QD GL | HM AD ~CV |  | VL VM +RF GM +AM ~BF
45в° Leg Press: Machine | QD GL | HM AD ~CV |  | VL VM +RF GM +AM ~BF
45в° Leg Wide Press: Machine | QD GL AD | HM ~CV |  | VL VM +RF GM AM +SA ~BF
Abdominal Fallout: Suspension | AB | OB | bw | UA LA
Advanced Windmill: Kettlebell | AB | OB SH |  | UA LA +FD
Alternate Biceps Curl (with Arm Blaster): Dumbbell | BI | ~FA |  | BL BS +BR
Alternate Biceps Curl: Barbell | BI | ~FA |  | BL BS +BR
Alternate Biceps Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Alternate Hammer Preacher Curl: Dumbbell | BI | ~FA |  | BR +BL
Alternate Heel Touchers: - | AB | OB | bw | UA LA
Alternate Lateral Pulldown: Cable | LT | BI UB ~FA |  | UL LL +BR +BL +TE
Alternate Leg Press: Machine | QD | HM GL AD |  | VL VM +RF +AM ~BF +GM
Alternate Preacher Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Alternate Seated Hammer Curl: Dumbbell | BI | ~FA |  | BR +BL
Alternate Shoulder Press: Cable | SH | TR UB |  | FD +SD +TA +TM ~RH
Alternate Side Press: Dumbbell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Alternate Triceps Extension: Cable | TR | SH |  | TA TL +TM +FD
Alternating Arm Ups: Stability Ball | LT | SH ~AB ~FA | bw | LL +UL +FD
Alternating Bicep Curl with Leg Raised on Exercise Ball: Dumbbell | BI | SH ~FA |  | BL BS +BR +FD
Alternating Biceps Curl: Band | BI | ~FA |  | BL BS +BR
Alternating Hang Clean: Kettlebell | FA | SH TP ~AB |  | FF +FE +FD +UT
Alternating Narrow Grip Seated Row: Machine | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BR +BL
Alternating Press on Floor: Kettlebell | CH | SH TR |  | MC +UC +LC +FD +SD +TL +TA +TM
Alternating Press: Kettlebell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Alternating Renegade Row: Kettlebell | UB LT TP | SH ~AB ~FA |  | RH +TE LL +UL MT +RD
Alternating Row: Kettlebell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Alternating Seated Bicep Curl on Exercise Ball: Dumbbell | BI | ~FA |  | BL BS +BR
Alternating V Up: Band | AB |  |  | UA LA
Ankle Circles: - |  |  | bw
Anti Gravity Press: EZ Bar | SH | TR CH |  | FD +SD +TL +TA +TM +MC
Archer Pull Up: - | LT | BI ~FA | bw | UL +LL +BR +BL
Arm Slingers Hanging Bent Knee Legs: - | AB | SH UB | bw | UA LA +FD +RH
Arm Slingers Hanging Straight Legs: - | AB | SH UB | bw | UA LA +FD +RH
Arnold Press: Kettlebell | SH | TR UB |  | FD +SD +TA +TM ~RH
Around Pullover: Dumbbell | CH | TR LT |  | MC +LC +TL +LL
Assisted Chin Up: Machine | LT | BI ~FA |  | LL +UL +BL +BS
Assisted Inverse Leg Curl: Cable | HM | GL ~CV |  | BF IH +GM
Assisted Pull Up: Band | LT | BI ~FA |  | UL LL +BR +BL
Assisted Wheel Rollerout: Band | AB | ~LB |  | UA LA
Back Extension on Exercise Ball: Stability Ball | LB | GL HM | bw | +GM +BF +IH
Back Extension with Arms Extended: Stability Ball | LB | GL HM | bw | +GM +BF +IH
Back Extension with Hands Behind Head: Stability Ball | LB | GL HM | bw | +GM +BF +IH
Back Extension with Knees Off Ground: Stability Ball | LB | GL HM | bw | +GM +BF +IH
Back Extension with Rotation: Stability Ball | LB | GL HM | bw | +GM +BF +IH
Back Lever: - | UB | BI ~FA ~AB | bw | RH +TE +BR +BL
Back Shrug: Smith Machine | TP | SH |  | UT +SD
Back and Forth Step: - | | | cardio
Backward Jump: - | QD | HM GL ~CV | bw | VL VM +RF +BF +GM
Balance Board: - | QD | HM GL ~CV | bw | VL VM +RF +BF +GM
Bar Lateral Pulldown: Cable | LT | BI UB SH ~FA |  | UL LL +BR +BL +TE ~RD
Battling Ropes: Rope | SH | ~FA ~AB |  | FD SD
Bear Crawl: - | | | cardio
Bench Dip (knees Bent): - | TR | CH SH | bw | TL TA +TM +LC +FD
Bench Dip on Floor: - | TR | CH SH | bw | TL TA +TM +LC +FD
Bench Dip: Weighted | TR | CH SH | bw | TL TA +TM +LC +FD
Bench Front Squat: Barbell | QD | HM GL AD ~CV ~AB |  | VL VM +RF +AM ~BF +GM
Bench Hip Extension: - | GL | HM | bw | GM +BF
Bench Pull Ups: - | LT | BI ~FA | bw | UL LL +BR +BL
Bench Seated Press: Dumbbell | SH | TR CH |  | FD +SD +TL +TA +TM +MC
Bench Squat: Barbell | QD | GL HM AD ~CV ~AB |  | VL VM +RF +GM +AM ~BF
Bench Squat: Dumbbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Bent Arm Pullover: Barbell | LT | TR CH ~FA |  | LL +UL +TL +MC
Bent Knee Good Morning: Smith Machine | GL | HM ~LB ~AB |  | GM +BF +IH
Bent Over Hip Extension: Band | GL | HM ~LB |  | GM +BF
Bent Over Row with V Bar: Machine | UB LT TP | BI ~FA ~AB |  | RH +TE LL +UL MT +BR +BL
Bent Over Row: Machine | UB LT TP | BI ~FA ~AB |  | RH +TE LL +UL MT +BR +BL
Bent Press: Kettlebell | AB | SH TR OB |  | UA LA +FD +SD +TL +TA +TM
Bicep Curl Lunge with Bowling Motion: Dumbbell | BI | SH ~FA ~AB |  | BL BS +BR +FD
Bicep Curl on Exercise Ball with Leg Raised: Dumbbell | BI | SH ~FA |  | BL BS +BR +FD
Bicep Curl with Stork Stance: Dumbbell | BI | ~FA |  | BL BS +BR
Bicep Curl: Smith Machine | BI | ~FA |  | BL BS +BR
Biceps Curl (with Arm Blaster): Barbell | BI | ~FA |  | BL BS +BR
Biceps Curl (with Arm Blaster): Dumbbell | BI | ~FA |  | BL BS +BR
Biceps Curl (with Arm Blaster): EZ Bar | BI | ~FA |  | BL BS +BR
Biceps Curl Reverse: Dumbbell | FA BI |  |  | BO BR +FE +BL
Biceps Curl Squat: Dumbbell | BI | ~FA ~AB |  | BL BS +BR
Biceps Curl V Sit on Bosu Ball: Dumbbell | BI | SH ~FA |  | BL BS +BR +FD
Biceps Leg Concentration Curl: - | BI | ~FA | bw | BL BS +BR
Biceps Narrow Pull Ups: - | BI | SH ~FA | bw | BL BS ~RD
Biceps Pull Up: - | BI | SH ~FA | bw | BL BS ~RD
Bicycle Crunch: Band | AB | OB |  | UA LA
Bottoms Up Clean From the Hang Position: Kettlebell | BI | SH ~FA ~AB | time | BR +BL +FD
Bottoms Up: - | AB | OB | bw | UA LA
Box Jump Down with One Leg Stabilization: - | CV | QD HM GL | bw | GA +SO +VL +VM +BF +GM +GE
Bridge Mountain Climber (cross Body): - | AB | GL QD HM SH | bw | LA +UA +GM +VL +VM +BF +FD
Butt Ups: - | AB | ~LB | bw | UA LA
Butterfly Yoga Pose: - |  |  | bw
Calf Press on Leg Press: Machine | CV |  |  | GA +SO
Cambered Bar Lying Row: Barbell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Captains Chair Straight Leg Raise: - | AB | HF | bw | LA +UA
Catch and Overhead Throw: Medicine Ball | LT | SH ~AB ~FA |  | LL +UL +FD
Chair Squat: Smith Machine | QD | GL HM AD ~CV ~AB |  | VL VM +RF +GM +AM ~BF
Chest Dip (kneeling): Assisted | CH | TR SH | bw | LC +MC +TL +TA +FD
Chest Dip (on Dip Pull Up Cage): - | CH | TR SH | bw | LC +MC +TL +TA +FD
Chest Dip on Straight Bar: - | CH | TR SH | bw | LC +MC +TL +TA +FD
Chest Pass: Medicine Ball | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Chest Push From 3 Point Stance: Medicine Ball | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Chest Push Multiple Response: Medicine Ball | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD
Chest Push Single Response: Medicine Ball | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD
Chest Push with Run Release: Medicine Ball | CH | TR SH ~AB |  | MC +UC +LC +TL +TA +TM +FD
Chin Ups (narrow Parallel Grip): - | UB | BI ~FA | bw | +TE RH +BL +BS
Clean Grip Front Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF ~IH
Clean: Dumbbell | GL | HM QD ~CV ~AB |  | GM +BF +IH +VL +VM
Clock Push Up: - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Close Grip Bench Press: EZ Bar | TR | CH SH |  | TA TL +TM +MC +FD
Close Grip Chin Up on Dip Cage: Weighted | LT | BI ~FA | bw | LL +UL +BL +BS
Close Grip Chin Up: - | LT | BI ~FA | bw | LL +UL +BL +BS
Close Grip Curl: Cable | BI | ~FA |  | BL BS +BR
Close Grip Curl: EZ Bar | BI | ~FA |  | BL BS +BR
Close Grip Preacher Curl: EZ Bar | BI | ~FA |  | BL BS +BR
Close Grip Press: Dumbbell | TR | CH SH |  | TA TL +TM +MC +FD +SD
Close Grip Pulldown: Band | LT | BI ~FA |  | LL +UL +BR +BL
Close Grip Push Up (on Knees): - | TR | CH SH ~AB | bw | TA TL +TM +MC +FD
Close Grip Push Up: Band | TR | CH SH ~AB |  | TA TL +TM +MC +FD
Close Grip Push Up: Medicine Ball | TR | CH SH ~AB |  | TA TL +TM +MC +FD
Closer Hack Squat: Machine | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Cocoons: - | AB | ~LB | bw | LA +UA
Concentration Curl: Band | BI | ~FA |  | BL BS +BR
Concentration Extension (on Knee): Cable | TR | ~FA |  | TA TL +TM
Contralateral Forward Lunge: Dumbbell | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Crab Twist Toe Touch: - | AB | OB | bw | UA +LA
Cross Over Lateral Pulldown: Cable | LT | BI UB SH ~FA |  | UL LL +BR +BL +TE ~RD
Cross Over Revers Fly: Cable | SH | UB TP |  | RD ~SD +RH +MT
Cross Over Variation: Cable | CH | SH TR |  | MC +UC +LC +FD +TA +TM
Crunch (full Range Hands Behind Head): Stability Ball | AB |  | bw | UA +LA
Crunch (hands Overhead): - | AB |  | bw | UA +LA
Crunch (on Stability Ball): Stability Ball | AB |  | bw | UA +LA
Crunch (on Stability Ball, Arms Straight): Stability Ball | AB |  | bw | UA +LA
Crunch Floor: - | AB |  | bw | UA +LA
Curl Up: - | AB |  | bw | UA +LA
Curl: Barbell | BI | ~FA |  | BL BS +BR
Curl: Cable | BI | ~FA |  | BL BS +BR
Curl: EZ Bar | BI | ~FA |  | BL BS +BR
Curtsey Squat: - | QD GL | HM ~CV ~AB | bw | VL VM +RF GE GM +BF
Cycle Cross Trainer: - | | | cardio
Deadlift: Cable | GL | HM QD ~LB ~AB |  | GM +BF +IH +VL +VM
Deadlift: Machine | GL | HM QD ~AB |  | GM +BF +IH +VL +VM
Decline Bent Arm Pullover: Barbell | LT | TR CH ~FA |  | LL +UL +TL +LC
Decline Close Grip Bench Press: Smith Machine | TR | CH SH |  | TA TL +TM +LC ~FD
Decline Close Grip Face Press: EZ Bar | TR | CH SH |  | TA TL +TM +LC ~FD
Decline Close Grip to Skull Press: Barbell | TR | CH SH |  | TA TL +TM +LC ~FD
Decline Fly: Cable | CH | SH TR |  | LC +MC ~FD ~TL
Decline Fly: Dumbbell | CH | SH |  | LC +MC ~FD
Decline Hammer Press: Dumbbell | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Decline One Arm Fly: Dumbbell | CH | SH |  | LC +MC ~FD
Decline One Arm Hammer Press: Dumbbell | TR | CH SH |  | TA TL +TM +LC ~FD
Decline One Arm Press: Cable | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Decline Press: Cable | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Decline Pullover: Barbell | CH | TR SH |  | LC +MC +TL ~FD
Decline Reverse Grip Press: Smith Machine | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Decline Seated Wide Grip Row: Cable | UB LT TP | BI ~FA |  | RH UL +LL MT +BR +BL
Decline Shrug: Dumbbell | TP | SH UB |  | UT +SD +RH
Decline Sit Up: Weighted | AB | ~LB | bw | UA +LA
Decline Triceps Extension: Dumbbell | TR | SH |  | TA TL +TM ~FD
Decline Triceps Extension: EZ Bar | TR | SH |  | TA TL +TM ~FD
Decline Twist Fly: Dumbbell | CH | SH TR |  | LC +MC ~FD ~TL
Decline Wide Grip Press: Barbell | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Decline Wide Grip Pullover: Barbell | LT | TR CH ~FA |  | LL +UL +TL +LC
Deep Push Up: Dumbbell | CH | TR SH ~AB |  | MC +UC +LC +TL +TA +TM +FD
Dip: Stability Ball | TR | CH SH | bw | TL TA +TM +LC +FD
Dips: Rings | TR | CH SH | bw | TL TA +TM +LC +FD
Donkey Calf Raise: - | CV |  | bw | GA +SO
Donkey Calf Raise: Weighted | CV |  | bw | GA +SO
Double Alternating Hang Clean: Kettlebell | BI | SH ~FA ~AB |  | BR +BL +FD
Double Jerk: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Double Push Press: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
Double Snatch: Kettlebell | SH | TP ~FA ~AB |  | FD +SD +UT
Double Windmill: Kettlebell | AB | SH HM |  | UA LA +FD +BF
Drag Curl: Cable | BI | ~FA |  | BL +BS
Drop Jump Squat: - | QD GL | HM ~CV ~AB | bw | VL VM +RF GM ~BF
Drop Push Up: - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Drop Push Up: Weighted | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Dumbbells Seated Triceps Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Elbow Dips: - | TR | CH SH | bw | TL TA +TM +LC +FD
Elbow Lift Reverse Push Up: - | UB | TR SH ~FA ~AB | bw | RH +TL +TA +TM +FD
Elevator: - | UB | SH TP ~FA | bw | RH +TE +FD +UT
Extended Range One Arm Press on Floor: Kettlebell | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD +SD
Farmers Walk: Dumbbell | FA TP | ~AB |  | FF +FE UT +MT
Figure 8: Kettlebell | AB | SH ~FA |  | UA LA +FD
Finger Curls: Barbell | FA |  |  | FF
Finger Curls: Dumbbell | FA |  |  | FF
Fixed Back Close Grip Pulldown: Band | LT | BI ~FA |  | LL +UL +BR +BL
Fixed Back Underhand Pulldown: Band | LT | BI UB SH ~FA |  | LL +UL +BL +BS +TE ~RD
Flag: - | AB | OB SH | bw | UA LA +FD
Flexion Leg Sit Up (bent Knee): - | AB |  | bw | UA +LA
Flexion Leg Sit Up (straight Arm): - | AB | QD | bw | UA +LA +VL +VM
Floor Calf Raise: Barbell | CV |  |  | GA +SO
Floor Fly (with Barbell): Barbell | CH | SH TR |  | MC +UC +FD ~TL
Floor Seated Wide Grip Row: Cable | UB LT TP | BI ~FA |  | RH UL +LL MT +BR +BL
Fly on Exercise Ball: Dumbbell | CH | SH TR |  | MC +UC +FD ~TL
Fly: Dumbbell | CH | SH |  | MC +UC +FD
Forward Angled Calf Raise: Machine | CV |  |  | GA +SO
Forward Jump: - | QD | HM GL ~CV | bw | VL VM +RF +BF +GM
Forward Lunge Triceps Extension: Dumbbell | TR | SH ~AB |  | TA TL +TM +FD
Forward Raise: Cable | SH | TR ~FA ~TP |  | FD ~SD +TA +TM
Frankenstein Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
French Press on Exercise Ball: EZ Bar | TR | SH |  | TL +TM +FD +SD
Frog Crunch: - | AB |  | bw | UA +LA
Frog Planche: - | AB | SH CH TR | bw | UA LA +FD +MC +TL +TA +TM
Front Chest Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Front Lateral Raise: Band | SH | TP UB |  | FD ~SD +UT +RH
Front Lever Reps: - | UB | SH ~AB ~FA | bw | RH +TE +FD
Front Lever: - | AB | LT SH ~FA | bw | UA LA +LL +FD
Front Plank with Twist: - | AB | OB SH | time | UA LA +FD
Front Plank: Weighted | AB | SH ~LB | time | UA LA +FD
Front Pulldown: Machine | LT | BI UB SH ~FA |  | UL LL +BR +BL +TE ~RD
Front Raise and Pullover: Barbell | CH | SH TR |  | MC +LC +FD +TL
Front Raise: Weighted | SH | BI ~FA ~TP | bw | FD ~SD +BR +BL
Front Shoulder Raise: Cable | SH | TP BI |  | FD ~SD +UT +BR +BL
Front Squat (clean Grip): Smith Machine | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF ~IH
Full Can Lateral Raise: Dumbbell | SH | TP |  | SD ~FD +UT
Full Maltese: - | AB | SH CH | bw | UA LA +FD +MC
Full Planche Push Up: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TL +TA +TM
Full Planche: - | AB | SH CH TR | bw | UA LA +FD +MC +TL +TA +TM
Full Squat (back Pov): Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Full Squat (side Pov): Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Full Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Full Squat: Smith Machine | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Full Zercher Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Gironda Sternum Chin: - | LT | BI UB SH ~FA | bw | LL +UL +BL +BS +RH +FD
Glute Bridge March: - | GL | HM QD | bw | GM +BF +RF
Gorilla Chin: - | AB | BI ~FA | bw | UA LA +BL +BS
Gripless Shrug: Machine | TP | SH ~FA |  | UT +SD
Gripper Hands: Machine | FA | BI TR |  | FF +BR +BL +TA +TM
Groin Crunch: - | AB | ~AD | bw | UA +LA
Guillotine Bench Press: Barbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Hack Calf Raise: Machine | CV |  |  | GA +SO
Hack One Leg Calf Raise: Machine | CV |  |  | GA +SO
Hack Squat: Smith Machine | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Hammer Curl (with Rope): Cable | BI | ~FA |  | BR +BL
Hammer Curl on Exercise Ball: Dumbbell | BI | ~FA |  | BR +BL
Hammer Curl: Barbell | BI | ~FA |  | BR +BL
Hammer Curls (with Arm Blaster): Dumbbell | BI | ~FA |  | BR +BL
Hammer Grip Preacher Curl: Machine | BI | ~FA |  | BR +BL
Hands Bike: - | CH | TR SH | bw | MC +UC +LC +TA +TM +FD
Handstand: - | TR | SH ~AB | bw | TA +TM +FD
Hang Clean: Kettlebell | HM | GL QD ~CV ~AB |  | BF IH +GM +VL +VM
Hanging Knee Raise with Throw Down: Assisted | AB | ~LB | bw | LA +UA
Hanging Knee Raise: Assisted | AB | HF | bw | LA +UA
Hanging Leg Hip Raise: - | AB | ~LB | bw | LA +UA
Hanging Leg Hip Raise: Weighted | AB | ~LB | bw | LA +UA
Hanging Oblique Knee Raise: - | AB | OB HF | bw | LA +UA
Hanging Pike: - | AB | SH | bw | LA +UA +FD
Hanging Straight Leg Hip Raise: - | AB |  | bw | LA +UA
Hanging Straight Leg Raise: - | AB | HF | bw | LA +UA
Hanging Straight Twisting Leg Hip Raise: - | AB | OB | bw | LA +UA
High Bar Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
High Curl: Dumbbell | BI | ~FA |  | BL BS +BR
High Knee Against Wall: - | | | cardio
High Pulley Overhead Tricep Extension: Cable | TR | SH |  | TL +TM +FD
High Row (kneeling): Cable | UB LT TP | BI SH ~FA |  | RH +TE UL +LL MT +BR +BL +RD
High Row: Machine | UB LT TP | BI SH ~FA |  | RH +TE UL +LL MT +BR +BL +RD
Hip Adduction: Cable | AD | GL QD |  | SA AM +GM +VL +VM
Hip Lift: Band | GL | HM QD |  | GM +BF +VL +VM
Hip Raise (bent Knee): - | AB | GL HM | bw | LA +UA +GM +BF
Hip Raise: Smith Machine | AB | GL HM |  | LA +UA +GM +BF
Horizontal One Leg Press: Machine | QD GL | HM ~CV |  | VL VM +RF GM +GE +BF
Horizontal Pallof Press: Band | AB | OB GL |  | UA LA +GM
Hug Keens to Chest: - | GL | HM QD | bw | GM +BF +VL +VM
Hug: Stability Ball | LB | SH CH | bw | +FD +MC
Hyght Dumbbell Fly: Dumbbell | CH | SH |  | MC +UC +FD
Hyperextension (on Bench): - | LB | GL HM | bw | +GM +BF +IH
Hyperextension (on Stability Ball): Weighted | LB | GL HM | bw | +GM +BF +IH
Impossible Dips: - | TR | CH SH | bw | TL TA +TM +LC +FD
Inchworm: - | AB | SH HM | bw | UA LA +FD +BF
Incline Alternate Press: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline Bench Row: Cable | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +FD
Incline Biceps Curl: Dumbbell | BI | ~FA |  | BL +BS
Incline Breeding: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline Close Grip Bench Press: Barbell | TR | CH SH |  | TA TL +TM +UC +FD
Incline Close Grip Push Up: - | TR | CH SH ~AB | bw | TA TL +TM +LC ~FD
Incline Fly (on Stability Ball): Cable | CH | SH TR |  | UC +MC +FD ~TL
Incline Fly on Exercise Ball: Dumbbell | CH | SH |  | UC +MC +FD
Incline Fly: Cable | CH | SH TR |  | UC +MC +FD ~TL
Incline Fly: Dumbbell | CH | SH |  | UC +MC +FD
Incline Hammer Curl: Dumbbell | BI | ~FA |  | BL +BS
Incline Hammer Press on Exercise Ball: Dumbbell | TR | CH SH |  | TA TL +TM +UC +FD
Incline Hammer Press: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline Inner Biceps Curl: Dumbbell | BI | ~FA |  | BL +BS
Incline Leg Hip Raise (leg Straight): - | AB |  | bw | LA +UA
Incline One Arm Fly on Exercise Ball: Dumbbell | CH | SH |  | UC +MC +FD
Incline One Arm Fly: Dumbbell | CH | SH TR |  | UC +MC +FD ~TL
Incline One Arm Hammer Press on Exercise Ball: Dumbbell | TR | SH CH |  | TA TL +TM +FD +UC
Incline One Arm Hammer Press: Dumbbell | TR | SH CH |  | TA TL +TM +FD +UC
Incline One Arm Lateral Raise: Dumbbell | SH | TP TR |  | SD ~FD +UT +TL +TA +TM
Incline One Arm Press on Exercise Ball: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline One Arm Press: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline Palm in Press: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline Press on Exercise Ball: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
Incline Push Up (on Box): - | CH | TR SH ~AB | bw | LC +MC +TL +TA +TM ~FD
Incline Push Up Depth Jump: - | CH | TR SH ~AB | bw | LC +MC +TL +TA +TM ~FD
Incline Pushdown: Cable | LT | TR SH ~FA |  | LL +UL +TA +FD
Incline Raise: Dumbbell | SH | TP TR |  | FD +SD +UT +TL +TA +TM
Incline Rear Lateral Raise: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Incline Reverse Grip Press: Barbell | TR | CH SH |  | TA TL +TM +UC +FD
Incline Reverse Grip Press: Smith Machine | CH | TR SH |  | UC +MC +TL +TA +TM +FD
Incline Reverse Grip Push Up: - | CH | TR SH ~AB | bw | LC +MC +TL +TA +TM ~FD
Incline Row: Barbell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Incline Scapula Push Up: - | SE | CH SH ~AB | bw | +LC ~FD
Incline Shoulder Raise: Barbell | CH | SH TP |  | UC +MC +FD +UT
Incline Shoulder Raise: Dumbbell | CH | SH TP |  | UC +MC +FD +UT
Incline Shoulder Raises: Smith Machine | CH | SH TP |  | UC +MC +FD +UT
Incline Shrug: Dumbbell | TP | SH |  | UT +SD
Incline Side Plank: - | AB | OB SH | time | UA +LA +FD
Incline T Raise: Dumbbell | SH | TP UB |  | RD ~SD +UT +RH
Incline Tricep Extension: Smith Machine | TR | SH |  | TA TL +TM +FD
Incline Triceps Extension: Cable | TR | SH |  | TA TL +TM +FD
Incline Triceps Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Incline Triceps Extension: EZ Bar | TR | SH |  | TA TL +TM +FD
Incline Twisted Flyes: Dumbbell | CH | SH TR |  | UC +MC +FD ~TL
Incline Twisting Sit Up: - | AB | OB | bw | UA +LA
Incline Two Arm Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Incline Y Raise: Dumbbell | UB | SH ~FA |  | RH +SD
Inverse Leg Curl (bench Support): - | HM | GL ~CV | bw | BF IH +GM
Inverse Leg Curl (on Pull Up Cable Machine): - | HM | GL ~CV | bw | BF IH +GM
Inverted Row Bent Knees: - | UB LT TP | BI ~FA | bw | RH +TE LL +UL MT +BR +BL
Inverted Row on Bench: - | UB LT TP | BI ~FA | bw | RH +TE LL +UL MT +BR +BL
Inverted Row with Straps: - | UB LT TP | BI ~FA | bw | RH +TE LL +UL MT +BR +BL
Iron Cross: Dumbbell | SH | TR CH |  | FD +SD +TA +TM +MC
Isometric Chest Squeeze: - | CH | TR SH | bw | MC +TL +TA +TM +FD
Isometric Wipers: - | CH | SH TR ~AB | bw | MC +UC +LC +FD +TA +TM
Jack Burpee: - | | | cardio
Jack Knife Sit Up: Band | AB |  |  | UA LA
Janda Sit Up: - | AB | ~LB | bw | UA +LA
Jefferson Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF ~IH
Jm Bench Press: Barbell | TR | CH SH |  | TA TL +TM +MC +FD
Jm Bench Press: EZ Bar | TR | CH SH |  | TA TL +TM +MC +FD
Judo Flip: Cable | AB | OB SH |  | UA LA +FD
Jump Squat: Barbell | QD GL | HM ~CV ~AB |  | VL VM +RF GM ~BF
Kick Out Sit: - | HM | QD GL | bw | BF IH +VL +VM +GM
Kickback: Dumbbell | TR | SH |  | TL TA +TM +RD
Kickbacks on Exercise Ball: Dumbbell | TR | SH UB |  | TL TA +TM +RD ~RH
Kipping Muscle Up: - | LT | BI TR SH ~AB ~FA | bw | UL +LL +BL +BS +TA +TM +FD
Knee Touch Crunch: - | AB |  | bw | UA +LA
Kneeling Bicep Curl Exercise Ball: Dumbbell | BI | ~FA |  | BL BS +BR
Kneeling Jump Squat: Barbell | QD GL | HM ~CV ~AB |  | VL VM +RF GM ~BF
Kneeling Leg Curl: Machine | HM | GL |  | BF IH +GM
Kneeling One Arm Pulldown: Band | LT | BI UB ~FA |  | UL LL +BR +BL +TE
Kneeling Step with Swing: Weighted | SH | TR ~AB | bw | FD +SD +TA +TM
Kneeling Triceps Extension: - | TR | SH CH | bw | TA TL +TM +FD +MC
Kneeling Triceps Extension: Cable | TR | SH |  | TA TL +TM +FD
Kneeling Twist: Machine | AB | OB ~LB |  | UA +LA
Kneeling Twisting Crunch: Band | AB | OB |  | UA +LA
Korean Dips: - | CH | TR SH | bw | LC +MC +TL +TA +FD
L Pull Up: - | LT | BI ~FA | bw | UL LL +BR +BL
L Sit on Floor: - | AB |  | bw | LA +UA
Landmine 180: Barbell | AB | OB QD |  | UA LA +VL +VM
Landmine Lateral Raise: Barbell | SH | TP UB ~AB |  | SD ~FD +UT +RH
Lat Pulldown Full Range of Motion: Cable | LT | BI UB SH ~FA |  | UL LL +BR +BL +TE ~RD
Lateral Lunge: Barbell | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Lateral Pulldown (with Rope Attachment): Cable | LT | BI ~FA |  | UL LL +BR +BL
Lateral to Front Raise: Dumbbell | SH | TP BI |  | SD +FD +UT +BR +BL
Lean Planche: - | AB | SH CH TR | bw | UA LA +FD +MC +TL +TA +TM
Left Hook. Boxing: - | SH | BI TR ~FA | bw | FD SD +BR +BL +TA +TM
Leg Extension: Band | QD | HM |  | RF VL VM +BF
Leg Press: Smith Machine | QD GL | HM AD ~CV |  | VL VM +RF GM +AM ~BF
Leg Pull in Flat Bench: - | AB | ~LB | bw | LA +UA
London Bridge: Rope | UB | SH BI ~FA |  | RH +TE +FD +BR +BL
Low Bar Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Low Bar Squat: Smith Machine | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Low Fly: Cable | CH | SH TR |  | MC +UC +FD ~TL
Low Glute Bridge on Floor: - | GL | HM ~AB | bw | GM +BF
Low Seated Row: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Lower Back Curl: - | LB | GL HM | bw | +GM +BF +IH
Lunge Pass Through: Kettlebell | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Lunge with Bicep Curl: Dumbbell | BI | QD HM ~FA ~AB |  | BL BS +BR +VL +VM +BF +IH
Lunge with Jump: - | GL | QD HM ~CV ~AB | bw | GM +GE +VL +VM +BF
Lunge with Swing: Weighted | GL | QD HM ~CV ~AB | bw | GM +GE +VL +VM +BF +IH
Lunge with Twist: - | AB | QD GL HM | bw | UA +LA +VL +VM +GM +GE +BF
Lying Alternate Extension: Dumbbell | TR | SH |  | TL +TA +TM +FD
Lying Back of the Head Tricep Extension: Barbell | TR | SH |  | TL +TM +FD
Lying Bent Arms Pullover: EZ Bar | LT | TR CH ~FA |  | LL +UL +TL +MC
Lying Bicep Curl: Cable | BI | ~FA |  | BL BS +BR
Lying Calf Press: Machine | CV |  |  | GA +SO
Lying Close Grip Curl: Cable | BI | ~FA |  | BL BS +BR
Lying Close Grip Press: Barbell | TR | CH SH |  | TA TL +TM +MC +FD +SD
Lying Close Grip Triceps Extension Behind Head: EZ Bar | TR | SH |  | TL +TM +FD
Lying Close Grip Triceps Extension: Barbell | TR | SH |  | TL +TA +TM +FD
Lying Elbow Press: Dumbbell | TR | CH SH |  | TA TL +TM +MC +FD +SD
Lying Elbow to Knee: - | AB | ~LB | bw | UA LA
Lying Extension (across Face): Dumbbell | TR | SH |  | TL +TA +TM +FD
Lying Extension Pullover (with Rope Attachment): Cable | LT | TR SH ~FA |  | LL +UL +TL +FD
Lying Extension: Barbell | TR | SH |  | TL +TA +TM +FD
Lying External Shoulder Rotation: Dumbbell | RC | SH TR |  | +FD +TA +TM
Lying Femoral: Dumbbell | HM | GL |  | BF IH +GM
Lying Fly: Cable | CH | SH TR |  | MC +UC +FD ~TL
Lying Hammer Press: Dumbbell | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD +SD
Lying Hip Internal Rotation: Band | GL | HM QD |  | GM +BF +VL +VM
Lying Leg Hip Raise: - | AB |  | bw | LA +UA
Lying Leg Raise Flat Bench: - | AB | HF | bw | LA +UA
Lying Leg Raise with Lateral Throw Down: Assisted | AB | OB | bw | LA +UA
Lying Leg Raise with Throw Down: Assisted | AB | QD | bw | LA +UA +VL +VM
Lying Lifting (on Hip): Barbell | GL | HM QD |  | GM +BF +VL +VM
Lying One Arm Deltoid Rear: Dumbbell | SH | TP UB |  | RD ~SD +MT +TE +RH
Lying One Arm Press: Dumbbell | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD +SD
Lying One Arm Pronated Triceps Extension: Dumbbell | TR | SH |  | TL +TA +TM +FD
Lying One Arm Rear Lateral Raise: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Lying One Arm Supinated Triceps Extension: Dumbbell | TR | ~FA |  | TL +TA +TM
Lying Preacher Curl: Barbell | BI | ~FA |  | BL BS +BR
Lying Pronation on Floor: Dumbbell | FA | BI TR |  | FE +BR +BL +TL +TA +TM
Lying Pronation: Dumbbell | FA | BI SH |  | FE +BR +BL +FD
Lying Pullover on Exercise Ball: Dumbbell | CH | TR SH UB |  | MC +LC +TL +FD +RH
Lying Rear Delt Row: Dumbbell | UB | SH BI ~FA |  | RH +RD +BR +BL
Lying Rear Lateral Raise: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Lying Single Extension: Dumbbell | TR | SH |  | TL +TA +TM +FD
Lying Squat: Machine | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Lying Straight Leg Raise: Band | AB | HF |  | LA +UA
Lying Supination on Floor: Dumbbell | FA | BI SH |  | FE +BL +BS +FD
Lying Supination: Dumbbell | FA | BI SH |  | FE +BL +BS +FD
Lying Supine Biceps Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Lying Supine Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Lying Triceps Extension Skull Crusher: Barbell | TR | SH |  | TL +TA +TM +FD
Lying Triceps Extension: Barbell | TR | SH |  | TL +TA +TM +FD
Lying Triceps Extension: Dumbbell | TR | SH |  | TL +TA +TM +FD
Lying Two One Leg Curl: Machine | HM | GL |  | BF IH +GM +GE
Lying Wide Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Lying on Floor Rear Delt Raise: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Machine Inner Chest Press: Machine | CH | TR SH |  | MC +TL +TA +TM +FD
March Sit (wall): - | GL | QD HM ~CV | bw | GM +RF +BF
Middle Fly: Cable | CH | SH TR |  | MC +UC +FD ~TL
Military Press: Machine | SH | TR CH ~AB |  | FD +SD +TA +TM +MC
Mixed Grip Chin Up: - | LT | BI ~FA | bw | LL +UL +BL +BS
Modified Push Up to Lower Arms: - | FA | TR CH SH ~AB | bw | FF +FE +TL +TA +TM +MC +FD
Monster Walk: - | GL | HM QD | bw | GE +GM +BF +VL +VM
Motion Russian Twist: Assisted | AB | OB ~LB | bw | UA +LA
Muscle Up (on Bar): Weighted | LT | BI TR SH ~FA | bw | UL +LL +BL +BS +TA +TM +FD
Muscle Up (on Vertical Bar): - | LT | BI TR ~FA | bw | UL +LL +BL +BS +TA +TM
Muscle Up: Weighted | LT | BI TR SH CH ~FA | bw | UL +LL +BL +BS +TA +TM +FD +LC
Narrow Grip Seated Row: Machine | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BR +BL
Narrow Push Up on Exercise Ball: Stability Ball | TR | CH SH ~AB | bw | TA TL +TM +MC +FD
Narrow Row: Smith Machine | LT UB | BI SH TP ~FA |  | RH +TE LL +UL +MT +BR +BL +RD
Narrow Stance Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Negative Crunch: - | AB |  | bw | UA +LA
Neutral Grip Bench Press: Dumbbell | TR | CH SH |  | TA TL +TM +MC +FD
Oblique Crunches Floor: - | AB | OB | bw | UA +LA
On the Wall Calf Raise (tennis Ball Between Ankles): Stability Ball | CV |  | bw | GA +SO
On the Wall Calf Raise (tennis Ball Between Knees): Stability Ball | CV |  | bw | GA +SO
On the Wall Calf Raise: Stability Ball | CV |  | bw | GA +SO
"""

private const val MORE_1 = """
One Arm Against Wall: - | LT | SH TR ~FA | bw | LL +UL +FD +TA +TM
One Arm Bench Fly: Dumbbell | CH | SH |  | MC +UC +FD
One Arm Bent Over Row: Barbell | LT UB | BI TP ~FA ~AB |  | +TE RH LL +UL +MT +BR +BL
One Arm Bent Over Row: Cable | LT UB | BI TP ~FA ~AB |  | +TE RH LL +UL +MT +BR +BL
One Arm Bent Over Row: Machine | LT UB | BI TP ~FA ~AB |  | +TE RH LL +UL +MT +BR +BL
One Arm Chest Fly on Exercise Ball: Dumbbell | CH | SH TR |  | MC +UC +FD ~TL
One Arm Chin Up: - | LT | BI ~FA | bw | LL +UL +BL +BS
One Arm Clean and Jerk: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
One Arm Concentration Curl (on Stability Ball): Dumbbell | BI | ~FA |  | BL BS +BR
One Arm Curl: Cable | BI | ~FA |  | BL BS +BR
One Arm Decline Chest Fly: Cable | CH | SH TR |  | LC +MC ~FD ~TL
One Arm Decline Chest Press: Dumbbell | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
One Arm Dip: - | TR | CH SH | bw | TL TA +TM +LC +FD
One Arm Floor Press: Barbell | TR | CH SH |  | TA TL +TM +MC +FD
One Arm Floor Press: Kettlebell | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD
One Arm Fly on Exercise Ball: Cable | CH | SH TR |  | MC +UC +FD ~TL
One Arm Fly on Exercise Ball: Dumbbell | CH | SH TR |  | MC +UC +FD ~TL
One Arm French Press on Exercise Ball: Dumbbell | TR | SH |  | TL +TM +FD +SD
One Arm Hammer Preacher Curl: Dumbbell | BI | ~FA |  | BR +BL
One Arm Hammer Press on Exercise Ball: Dumbbell | TR | SH CH |  | TA TL +TM +FD +SD +MC
One Arm Incline Chest Press: Dumbbell | CH | SH TR |  | UC +MC +FD +TL +TA +TM
One Arm Incline Fly on Exercise Ball: Cable | CH | SH TR |  | UC +MC +FD ~TL
One Arm Incline Press on Exercise Ball: Cable | CH | SH TR |  | UC +MC +FD +TL +TA +TM
One Arm Incline Press: Cable | CH | SH TR |  | UC +MC +FD +TL +TA +TM
One Arm Jerk: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
One Arm Kickback: Dumbbell | TR | SH |  | TL TA +TM +RD
One Arm Lateral Bent Over: Cable | CH | SH TP |  | MC +UC +LC +FD +MT
One Arm Lateral High Row: Machine | LT UB | BI SH TP ~FA |  | +TE RH UL +LL +MT +BR +BL +RD
One Arm Lateral Raise with Support: Dumbbell | SH | TP |  | SD ~FD +UT
One Arm Lateral Raise: Cable | SH | TP TR |  | SD ~FD +UT +TA +TM
One Arm Lateral Raise: Dumbbell | SH | TP TR |  | SD ~FD +UT +TA +TM
One Arm Lateral Wide Pulldown: Machine | LT | BI UB SH ~FA |  | UL +LL +BR +BL +TE ~RD
One Arm Military Press to the Side: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
One Arm Overhead Biceps Curl: Band | BI | SH ~FA |  | BL BS +BR +FD
One Arm Preacher Curl: Cable | BI | ~FA |  | BL BS +BR
One Arm Press on Exercise Ball: Cable | CH | SH TR |  | MC +UC +LC +FD +SD +TL +TA +TM
One Arm Press on Exercise Ball: Dumbbell | CH | SH TR ~AB |  | MC +UC +LC +FD +SD +TL +TA +TM
One Arm Prone Curl: Dumbbell | BI | ~FA |  | BL BS +BR
One Arm Prone Hammer Curl: Dumbbell | BI | ~FA |  | BR +BL
One Arm Pulldown: Cable | LT | BI ~FA |  | UL LL +BR +BL
One Arm Pullover on Exercise Ball: Dumbbell | CH | TR LT UB |  | MC +LC +TL +LL +TE +RH
One Arm Push Press: Kettlebell | SH | TR ~AB |  | FD +SD +TA +TM
One Arm Reverse Fly (with Support): Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
One Arm Reverse Grip Press: Dumbbell | CH | TR SH |  | UC +MC +TL +TA +TM +FD +SD
One Arm Reverse Preacher Curl: Cable | FA BI |  |  | BO BR +FE +BL
One Arm Reverse Preacher Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
One Arm Reverse Spider Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
One Arm Reverse Wrist Curl: Dumbbell | FA |  |  | FE
One Arm Row: Kettlebell | LT UB | BI TP ~FA |  | +TE RH LL +UL +MT +BR +BL
One Arm Row: Smith Machine | LT UB | BI TP ~FA |  | +TE RH LL +UL +MT +BR +BL
One Arm Seated Bicep Curl on Exercise Ball: Dumbbell | BI | ~FA |  | BL BS +BR
One Arm Seated Hammer Curl: Dumbbell | BI | ~FA |  | BR +BL
One Arm Seated Neutral Wrist Curl: Dumbbell | FA |  |  | FF FE BO
One Arm Shoulder Press: Dumbbell | SH | TR UB |  | FD +SD +TA +TM ~RH
One Arm Shoulder Press: Machine | SH | TR UB |  | FD +SD +TA +TM ~RH
One Arm Side Deadlift: Barbell | GL | HM QD ~LB ~AB |  | GM +BF +IH +VL +VM
One Arm Single Leg Split Squat: Band | QD | GL HM ~AB |  | VL VM +RF +GM +GE +BF
One Arm Slam (with Medicine Ball): Medicine Ball | AB | SH UB |  | UA +LA +FD +TE +RH
One Arm Snatch: Barbell | SH | TP ~FA ~AB |  | FD +SD +UT
One Arm Snatch: Dumbbell | GL | HM QD ~AB |  | GM +BF +IH +VL +VM
One Arm Snatch: Kettlebell | SH | TP ~FA ~AB |  | FD +SD +UT
One Arm Standing Curl: Dumbbell | BI | ~FA |  | BL BS +BR
One Arm Standing Hammer Curl: Dumbbell | BI | ~FA |  | BR +BL
One Arm Standing Low Row: Band | LT UB | BI SH TP ~FA |  | +TE RH LL +UL +MT +BR +BL +RD
One Arm Straight Back High Row (kneeling): Cable | LT UB | BI SH TP ~FA |  | +TE RH UL +LL +MT +BR +BL +RD
One Arm Towel Row: - | LT UB | BI TP ~FA | bw | +TE RH LL +UL +MT +BR +BL
One Arm Tricep Pushdown: Cable | TR | ~FA |  | TA +TM
One Arm Triceps Extension (on Bench): Dumbbell | TR | SH |  | TA TL +TM +FD
One Arm Twisting Chest Press: Band | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
One Arm Twisting Seated Row: Band | LT UB | BI SH TP ~FA |  | +TE RH LL +UL +MT +BR +BL +RD
One Arm Upright Row: Dumbbell | SH | TP BI |  | SD +FD +UT +BR +BL
One Arm Wrist Curl: Dumbbell | FA | BI |  | FF +BL +BS
One Arm Zottman Preacher Curl: Dumbbell | BI | ~FA |  | BL BS +BR
One Hand Pull Up: Weighted | LT | BI ~FA | bw | UL LL +BR +BL
One Leg Calf Press on Leg Press: Machine | CV |  |  | GA +SO
One Leg Donkey Calf Raise: - | CV |  | bw | GA +SO
One Leg Floor Calf Raise: - | CV |  | bw | GA +SO
One Leg Floor Calf Raise: Smith Machine | CV |  |  | GA +SO
One Leg Fly on Exercise Ball: Dumbbell | CH | SH TR |  | MC +UC +FD ~TL
One Leg Prone Lower Body Rotation: Stability Ball | GL | HM QD ~AB | bw | GM +GE +BF +VL +VM
One Leg Squat: - | QD GL | HM ~CV ~AB | bw | VL VM +RF GM +GE +BF
One Leg Squat: Barbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
One Legged Diagonal Kick Hamstring Curl: Stability Ball | GL | HM ~CV | bw | GM +BF +IH
Otis Up: Weighted | AB | ~LB | bw | UA LA
Outside Leg Kick Push Up: - | GL | QD HM ~CV ~AB | bw | GM +VL +VM +BF
Over Bench Neutral Wrist Curl: Dumbbell | FA |  |  | FF FE BO
Over Bench One Arm Neutral Wrist Curl: Dumbbell | FA |  |  | FF FE BO
Over Bench One Arm Reverse Wrist Curl: Dumbbell | FA | BI |  | FE +BL +BS
Over Bench One Arm Wrist Curl: Dumbbell | FA | BI SH |  | FF +BL +BS +FD
Over Bench Revers Wrist Curl: Dumbbell | FA | BI |  | FF +BL +BS
Over Bench Wrist Curl: Dumbbell | FA | BI |  | FF +BL +BS
Overhand Triceps Dip: Machine | TR | CH SH |  | TL TA +TM +LC +FD
Overhead Crunch (on Stability Ball): Weighted | AB | OB ~LB | bw | UA +LA
Overhead Curl on Exercise Ball: Cable | BI | SH ~FA |  | BL BS +BR +FD
Overhead Slam: Medicine Ball | UB | SH ~AB ~FA |  | RH +TE +FD
Overhead Triceps Extension (rope Attachment): Cable | TR | SH |  | TL +TM +FD
Palm Rotational Bent Over Row: Dumbbell | UB LT TP | BI ~FA ~AB |  | RH +TE LL +UL MT +BR +BL
Palm Rotational Row: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Palms Down Wrist Curl Over a Bench: Barbell | FA | BI |  | FF +BL +BS
Palms Up Wrist Curl Over a Bench: Barbell | FA | BI SH |  | FF +BL +BS +FD
Palms in Incline Bench Press: Dumbbell | TR | CH SH |  | TA TL +TM +UC +FD
Parallel Close Grip Pull Up: Assisted | LT | BI ~FA | bw | LL +UL +BR +BL
Peacher Hammer Curl: Dumbbell | BI | ~FA |  | BR +BL
Pelvic Tilt Into Bridge: - | GL | HM ~AB | bw | GM +BF
Pelvic Tilt: - | AB | ~LB | bw | LA +UA
Pike Push Up: Stability Ball | CH | SH TR ~AB | bw | UC +MC +FD +TA +TM
Pike to Cobra Push Up: - | GL | SH TR ~AB | bw | GM +FD +TA +TM
Pin Presses: Barbell | TR | SH |  | TA TL +TM +FD
Pirate Supper Legs: Kettlebell | SH | TR ~FA |  | FD +SD +TA +TM
Pistol Squat: Kettlebell | QD GL | HM ~CV ~AB |  | VL VM +RF GM +GE +BF
Plyo Push Up: - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Plyo Push Up: Kettlebell | CH | TR SH ~AB |  | MC +UC +LC +TL +TA +TM +FD
Plyo Squat: Dumbbell | QD GL | HM ~CV ~AB |  | VL VM +RF GM ~BF
Posterior Step to Overhead Reach: - | AB | GL HM QD SH | bw | UA LA +GM +BF +VL +VM +FD
Potty Squat with Support: - | QD GL | HM AD ~CV ~AB | bw | VL VM +RF GM +AM ~BF
Potty Squat: - | AB | QD GL | bw | UA LA +VL +VM +GM
Power Point Plank: - | AB | SH TR GL | time | UA LA +FD +TL +TA +TM +GM
Preacher Curl Over Exercise Ball: Dumbbell | BI | ~FA |  | BL BS +BR
Press Sit Up: Barbell | AB | SH CH |  | UA +LA +FD +SD +MC
Press on Exercise Ball: Cable | CH | SH TR |  | MC +UC +LC +FD +SD +TL +TA +TM
Press on Exercise Ball: Dumbbell | CH | SH TR |  | MC +UC +LC +FD +SD +TL +TA +TM
Pronate Grip Triceps Extension: Dumbbell | TR | ~FA |  | TA TL +TM
Prone Hamstring: Assisted | HM | GL LB | bw | BF IH +GM
Prone Incline Curl: Barbell | BI | ~FA |  | BL +BS
Prone Incline Curl: Dumbbell | BI | ~FA |  | BL +BS
Prone Incline Hammer Curl: Dumbbell | BI | ~FA |  | BL +BS
Prone Leg Raise: Stability Ball | LB | GL ~AB | bw | +GM
Prone Twist on Stability Ball: Stability Ball | AB | OB ~LB | bw | UA +LA
Pull Through (with Rope): Cable | GL | HM ~LB |  | GM +BF +IH
Pull Through: Band | GL | HM ~LB |  | GM +BF +IH
Pull in (on Stability Ball): Stability Ball | AB |  | bw | UA LA
Pulldown (pro Lat Bar): Cable | LT | BI ~FA |  | UL LL +BR +BL
Pulldown Bicep Curl: Cable | BI | ~FA |  | BL BS +BR
Pulldown: Cable | LT | BI ~FA |  | UL LL +BR +BL
Pullover Hip Extension on Exercise Ball: Dumbbell | CH | TR SH ~AB |  | MC +LC +TA +TM +FD
Pullover on Exercise Ball: Dumbbell | CH | TR LT |  | MC +LC +TL +LL
Pullover to Press: Barbell | LT | TR CH SH ~FA |  | LL +UL +TL +MC +FD
Push Sit Up: Band | AB | SH CH |  | UA +LA +FD +MC
Push Up (on Stability Ball): Stability Ball | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Push Up (wall): - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Push Up Close Grip Off Dumbbell: Dumbbell | TR | CH SH ~AB |  | TA TL +TM +MC +FD
Push Up Inside Leg Kick: - | GL | QD HM ~CV ~AB | bw | GM +VL +VM +BF
Push Up Medicine Ball: Medicine Ball | CH | TR SH ~AB |  | MC +UC +LC +TL +TA +TM +FD
Push Up Plus: - | CH SE | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Push Up on Bosu Ball: Bosu Ball | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Push Up on Lower Arms: - | TR | CH SH ~AB | bw | TA TL +TM +MC +FD
Push Up to Side Plank: - | AB | SH CH TR | time | UA +LA +FD +MC +TL +TA +TM
Push Up: Suspension | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Push and Pull Bodyweight: - | CH | TR SH | bw | MC +UC +LC +TA +TM +FD
Push to Run: - | | | cardio
Pushdown (with Rope Attachment): Cable | TR | ~FA |  | TA +TM
Pushdown: Cable | TR | ~FA |  | TA +TM
Quads: - | QD | HM GL | bw | VL VM +RF +BF +GM
Quarter Sit Up: - | AB |  | bw | UA +LA
Raise Single Arm Push Up: - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Raise: Dumbbell | SH | TP UB |  | SD ~FD +UT +RH
Rear Decline Bridge: - | GL | HM ~LB | bw | GM +BF
Rear Delt Raise: Barbell | SH | TP UB |  | RD ~SD +MT +RH
Rear Delt Raise: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Rear Delt Row (stirrups): Cable | SH | TP UB BI |  | RD ~SD +MT +RH +BR +BL
Rear Delt Row (with Rope): Cable | SH | TP UB BI |  | RD ~SD +MT +RH +BR +BL
Rear Delt Row: Smith Machine | SH | TP UB BI |  | RD ~SD +MT +RH +BR +BL
Rear Delt Row_shoulder: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Rear Drive: Cable | TR | SH UB |  | TA TL +TM +FD +RH
Rear Fly: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Rear Lateral Raise (support Head): Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Rear Lateral Raise: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Rear Lunge: Barbell | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Rear Lunge: Dumbbell | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Rear Pull Up: - | LT | BI ~FA | bw | UL LL +BR +BL
Rear Pulldown: Cable | LT | BI UB SH ~FA |  | UL LL +BR +BL +TE ~RD
Reclining Big Toe Pose with Rope: Rope |  |  |
Revers Grip Biceps Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Reverse Bench Press: Dumbbell | CH | TR SH |  | UC +MC +TL +TA +TM +FD
Reverse Calf Raises: Smith Machine | CV |  |  | GA +SO
Reverse Close Grip Bench Press: Barbell | TR | CH SH |  | TA TL +TM +MC +FD
Reverse Crunch: Cable | AB |  |  | LA +UA
Reverse Crunch: Suspension | AB |  | bw | LA +UA
Reverse Decline Close Grip Bench Press: Smith Machine | CH | TR SH |  | LC +MC +TA +TL ~FD
Reverse Dip: - | TR | CH SH | bw | TL TA +TM +LC +FD
Reverse Grip Bent Over Row: Barbell | LT UB | BI TP ~FA ~AB |  | RH +TE LL +UL +MT +BL +BS
Reverse Grip Bent Over Row: EZ Bar | LT UB | BI TP ~FA ~AB |  | RH +TE LL +UL +MT +BL +BS
Reverse Grip Bent Over Row: Smith Machine | LT UB | BI TP ~FA ~AB |  | RH +TE LL +UL +MT +BL +BS
Reverse Grip Curl: EZ Bar | FA BI |  |  | BO BR +FE +BL
Reverse Grip Decline Bench Press: Barbell | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Reverse Grip Incline Bench One Arm Row: Dumbbell | LT UB | BI SH TP ~FA |  | +TE RH LL +UL +MT +BL +BS +FD
Reverse Grip Incline Bench Press: Barbell | CH | TR SH |  | UC +MC +TL +TA +TM +FD
Reverse Grip Incline Bench Row: Barbell | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BL +BS
Reverse Grip Incline Bench Two Arm Row: Dumbbell | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BL +BS
Reverse Grip Lateral Pulldown: Machine | LT | BI UB SH ~FA |  | LL +UL +BL +BS +TE ~RD
Reverse Grip Machine Lat Pulldown: Machine | LT | BI ~FA |  | LL +UL +BL +BS
Reverse Grip Preacher Curl: EZ Bar | FA BI |  |  | BO BR +FE +BL
Reverse Grip Preacher Curl: Machine | FA BI |  |  | BO BR +FE +BL
Reverse Grip Press: Smith Machine | CH | TR SH |  | UC +MC +TL +TA +TM +FD +SD
Reverse Grip Pull Up: - | LT | BI ~FA | bw | LL +UL +BL +BS
Reverse Grip Pushdown: Cable | TR | ~FA |  | TA TM +TL
Reverse Grip Skullcrusher: Barbell | TR | ~FA |  | TL +TA +TM
Reverse Grip Straight Back Seated High Row: Cable | LT UB | BI TP ~FA |  | RH +TE UL +LL +MT +BL +BS
Reverse Grip Triceps Pushdown (sz Bar) (with Arm Blaster): Cable | TR | ~FA |  | TA TM +TL
Reverse Grip Vertical Row: Machine | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BL +BS
Reverse Hyper Extension (on Stability Ball): Stability Ball | GL | HM ~LB | bw | GM +BF +IH
Reverse Hyper on Flat Bench: - | GL | HM ~LB | bw | GM +BF +IH
Reverse Hyperextension: Machine | GL | HM ~LB |  | GM +BF +IH
Reverse One Arm Curl: Cable | FA BI |  |  | BO BR +FE +BL
Reverse Plank with Leg Lift: - | AB | GL HM SH | time | UA +LA +GM +BF +FD
Reverse Preacher Curl: Barbell | FA BI |  |  | BO BR +FE +BL
Reverse Preacher Curl: Cable | FA BI |  |  | BO BR +FE +BL
Reverse Preacher Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Reverse Spider Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Reverse T Bar Row: Machine | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Reverse Wrist Curl: Band | FA |  |  | FE
Rocky Pull Up Pulldown: - | LT | BI ~FA | bw | UL LL +BR +BL
Roller Body Saw: Roller | AB | SH TR | bw | UA LA +FD +TA +TM
Roller Reverse Crunch: Roller | AB |  | bw | LA +UA
Roller Seated Shoulder Flexor Depresor Retractor: Roller | CH | SH TR | bw | MC +UC +LC +FD +TA +TM
Roller Seated Single Leg Shoulder Flexor Depresor Retractor: Roller | CH | SH TR | bw | MC +UC +LC +FD +TA +TM
Rollerout From Bench: Barbell | AB | SH TR |  | UA LA +FD +TL +TA +TM
Rollerout: Barbell | AB | ~LB |  | UA LA
Rope Climb: Rope | UB | BI SH ~FA |  | RH +TE +BR +BL +FD
Rope Crossover Seated Row: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Rope Elevated Seated Row: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Rope Extension Incline Bench Row: Cable | UB LT TP | BI SH ~FA |  | RH LL +UL MT +BR +BL +FD
Rope Hammer Preacher Curl: Cable | BI | ~FA |  | BR +BL
Rope High Pulley Overhead Tricep Extension: Cable | TR | SH |  | TL +TM +FD
Rope Incline Tricep Extension: Cable | TR | SH |  | TA TL +TM +FD
Rope Lying on Floor Tricep Extension: Cable | TR | SH |  | TL +TA +TM +FD
Rope One Arm Hammer Preacher Curl: Cable | BI | ~FA |  | BR +BL
Rope Seated Row: Cable | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Rotary Calf: Machine | CV |  |  | GA +SO
Rotation Reverse Fly: Dumbbell | SH | TP UB |  | RD ~SD +MT +RH
Round Arm: Weighted | SH | TR UB | bw | FD +SD +TA +TM +RH
Row: Suspension | UB LT TP | BI SH ~FA | bw | RH +TE LL +UL MT +BR +BL +RD
Run (equipment): - | | | cardio
Run: - | | | cardio
Russian Twist (legs Up): Weighted | AB | OB | bw | UA +LA
Russian Twists (on Stability Ball): Cable | AB | OB ~LB |  | UA +LA
Scapula Dips: - | TP | UB SH | bw | LW +MT +RH +FD
Scapula Push Up: - | SE | CH SH ~AB | bw | +MC +FD
Scott Press: Dumbbell | SH | TR CH |  | FD +SD +TL +TA +TM +MC
Seated Alternate Front Raise: Dumbbell | SH | TP BI |  | FD ~SD +UT +BR +BL
Seated Alternate Hammer Curl on Exercise Ball: Dumbbell | BI | ~FA |  | BR +BL
Seated Alternate Press: Dumbbell | SH | TR CH |  | FD +SD +TL +TA +TM +MC
Seated Alternate Shoulder: Dumbbell | SH | TR UB |  | FD +SD +TA +TM +RH
Seated Behind Head Military Press: Barbell | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Seated Bench Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Seated Bent Arm Lateral Raise: Dumbbell | SH | TP UB |  | SD ~FD +UT +RH
Seated Bent Over Alternate Kickback: Dumbbell | TR | SH UB |  | TL TA +TM +RD ~RH
Seated Bent Over Triceps Extension: Dumbbell | TR | SH UB |  | TA TL +TM +FD ~RH
Seated Bicep Curl (on Stability Ball): Weighted | BI | ~FA | bw | BL BS +BR
Seated Bicep Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Seated Biceps Curl (on Stability Ball): Dumbbell | BI | ~FA |  | BL BS +BR
Seated Biceps Curl to Shoulder Press: Dumbbell | BI | SH ~FA |  | BL BS +BR +FD +SD
Seated Biceps Curl: Band | BI | ~FA |  | BL BS +BR
Seated Bradford Rocky Press: Barbell | SH | TR UB |  | FD +SD +TA +TM ~RH
Seated Calf Press: Machine | CV |  |  | SO ~GA
Seated Chest Press: Band | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Seated Chest Press: Cable | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Seated Close Grip Behind Neck Triceps Extension: Barbell | TR | SH |  | TA TL +TM +FD
Seated Close Grip Concentration Curl: Barbell | BI | ~FA |  | BL BS +BR
Seated Close Grip Concentration Curl: EZ Bar | BI | ~FA |  | BL BS +BR
Seated Crunch (chest Pad): Machine | AB | OB |  | UA +LA
Seated Crunch: Cable | AB | OB |  | UA +LA
Seated Crunch: Machine | AB | OB |  | UA +LA
Seated Curl: Cable | BI | ~FA |  | BL BS +BR
Seated Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Seated Curls: EZ Bar | BI | ~FA |  | BL BS +BR
Seated Fly: Machine | CH | SH TP |  | MC +UC +FD +MT
Seated Front Raise: Dumbbell | SH | TP BI |  | FD ~SD +UT +BR +BL
Seated Good Morning: Barbell | GL | HM ~LB ~AB |  | GM +BF +IH
Seated Good Morning: Machine | GL | HM ~LB ~AB |  | GM +BF +IH
Seated Hammer Curl: Dumbbell | BI | ~FA |  | BR +BL
Seated High Row (v Bar): Cable | LT | BI UB SH TP ~FA |  | UL +LL +BR +BL +RH +TE +MT +RD
Seated Hip Abduction: Band | GL | HM |  | GE +GM +BF
Seated Hip Abduction: Machine | GL | HM |  | GE +GM +BF
Seated Hip Adduction: Machine | AD | HM GL |  | SA AM +BF +GM
Seated Hip Internal Rotation: Band | GL | HM QD |  | GM +BF +VL +VM
Seated Inner Biceps Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Seated Kickback: Dumbbell | TR | SH |  | TL TA +TM +RD
Seated Leg Raise Crunch: Machine | AB |  |  | LA +UA
Seated Leg Raise: - | AB | HF | bw | LA +UA
Seated Neutral Wrist Curl: Dumbbell | FA |  |  | FF FE BO
Seated One Arm Alternate Row: Cable | LT UB | BI TP ~FA |  | +TE RH LL +UL +MT +BR +BL
Seated One Arm Bicep Curl on Exercise Ball with Leg Raised: Dumbbell | BI | SH ~FA |  | BL BS +BR +FD
Seated One Arm Concentration Curl: Cable | BI | ~FA |  | BL BS +BR
Seated One Arm Kickback: Dumbbell | TR | SH |  | TL TA +TM +RD
Seated One Arm Rotate: Dumbbell | FA | SH BI |  | FF +FE +FD +BR +BL
Seated One Leg Calf Raise Hammer Grip: Dumbbell | CV |  |  | SO ~GA
Seated One Leg Calf Raise Palm Up: Dumbbell | CV |  |  | SO ~GA
Seated One Leg Calf Raise: Dumbbell | CV |  |  | SO ~GA
Seated One Leg Calf Raise: Smith Machine | CV |  |  | SO ~GA
Seated Overhead Curl: Cable | BI | SH ~FA |  | BL BS +BR +FD
Seated Overhead Triceps Extension: Barbell | TR | SH |  | TL +TM +FD
Seated Preacher Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Seated Press: Kettlebell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Seated Rear Lateral Raise: Cable | SH | TP UB |  | RD ~SD +MT +RH
Seated Revers Grip Concentration Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Seated Reverse Fly (parallel Grip): Machine | SH | TP UB |  | RD ~SD +MT +RH
Seated Reverse Fly: Machine | SH | TP UB |  | RD ~SD +MT +RH
Seated Reverse Grip One Arm Overhead Tricep Extension: Dumbbell | TR | SH |  | TL +TM +FD
Seated Shoulder Internal Rotation: Cable | RC | SH TR |  | +FD +TA +TM
Seated Shoulder Press (parallel Grip): Dumbbell | SH | TR UB |  | FD +SD +TA +TM ~RH
Seated Shoulder Press: Band | SH | TR UB |  | FD +SD +TA +TM ~RH
Seated Shoulder Press: Dumbbell | SH | TR UB |  | FD +SD +TA +TM ~RH
Seated Shoulder Press: Smith Machine | SH | TR UB |  | FD +SD +TA +TM ~RH
Seated Side Crunch (wall): - | AB | OB | bw | UA +LA
Seated Squat Calf Raise on Leg Press Machine: Machine | CV | ~AB |  | GA +SO
Seated Straight Back Row: Band | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Seated Triceps Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Seated Triceps Extension: EZ Bar | TR | SH |  | TA TL +TM +FD
Seated Twist (on Stability Ball): Weighted | AB | OB ~LB | bw | UA +LA
Seated Twist: Band | AB | OB |  | UA +LA
Seated Twist: Barbell | AB | OB ~LB |  | UA +LA
Seated Twist: Cable | AB | OB |  | UA +LA
Seated Two Arm Military Press: Kettlebell | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Seated Wide Angle Pose Sequence: - |  |  | bw
Seated Wrist Curl: Smith Machine | FA | BI |  | FF +BS
Seesaw Press: Kettlebell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Self Assisted Inverse Leg Curl (on Floor): - | HM | GL ~CV | bw | BF IH +GM
Self Assisted Inverse Leg Curl: - | HM | GL ~CV | bw | BF IH +GM
Short Stride Run: - | | | cardio
Shoulder Grip Pull Up: - | LT | BI ~FA | bw | UL LL +BR +BL
Shoulder Press: Band | SH | TR UB |  | FD +SD +TA +TM ~RH
Shoulder Press: Smith Machine | SH | TR UB |  | FD +SD +TA +TM ~RH
Shoulder Tap Push Up: - | CH | TR ~AB | bw | MC +UC +LC +TL +TA +TM
Shoulder Tap: - | AB | SH TR | bw | UA +LA +FD +TA +TM
Shrug: Band | TP | SH |  | UT +SD
Side Bend (on Stability Ball): Weighted | AB | OB ~LB | bw | UA +LA
Side Bend Crunch (bosu Ball): Cable | AB | OB |  | UA +LA
Side Bridge Hip Abduction: - | GL | ~OB | bw | GE +GM
Side Crunch: Cable | AB | OB |  | UA +LA
Side Hip (on Parallel Bars): - | AB | OB | bw | UA LA
Side Hip Abduction: - | GL | QD | bw | GE +GM +VL +VM
Side Lying Biceps Curl: - | BI | ~FA | bw | BL BS +BR
Side Lying One Hand Raise: Dumbbell | SH | TP UB |  | SD ~FD +UT +RH
Side Plank Hip Adduction: - | AD | GL ~OB | time | SA AM +GM
Side Plank with Rear Fly: Dumbbell | UB | SH ~AB ~FA | time | RH +RD
Side Push Up: - | TR | SH CH ~AB | bw | TA TL +TM +FD +MC
Side Split Squat: Barbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
Side Triceps Extension: Band | TR | SH |  | TA TL +TM +FD
Side to Side Chin: - | LT | BI ~FA | bw | LL +UL +BL +BS
Single Arm Overhead Carry: Dumbbell | SH | TP ~AB |  | FD SD +UT
Single Arm Push Up: - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Single Leg Bridge with Outstretched Leg: - | GL | HM QD | bw | GM +GE +BF +VL +VM
Single Leg Calf Raise (on a Dumbbell): Dumbbell | CV |  |  | GA +SO
Single Leg Calf Raise: Band | CV |  |  | GA +SO
Single Leg Calf Raise: Dumbbell | CV |  |  | GA +SO
Single Leg Deadlift with Stepbox Support: Dumbbell | GL | HM ~LB ~AB |  | GM +GE +BF +IH
Single Leg Deadlift: Barbell | GL | HM ~LB ~AB |  | GM +GE +BF +IH
Single Leg Deadlift: Dumbbell | GL | HM ~LB ~AB |  | GM +GE +BF +IH
Single Leg Platform Slide: - | HM | GL QD | bw | BF IH +GE +VL +VM
Single Leg Reverse Calf Raise: Band | CV |  |  | GA +SO
Single Leg Split Squat: Band | QD | GL HM ~AB |  | VL VM +RF +GM +GE +BF
Single Leg Split Squat: Barbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
Single Leg Split Squat: Dumbbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
Single Leg Split Squat: Smith Machine | QD | GL HM ~AB |  | VL VM +RF +GM +GE +BF
Single Leg Squat (pistol) Male: - | QD GL | HM ~CV ~AB | bw | VL VM +RF GM +GE +BF
Single Leg Squat: Dumbbell | QD GL | HM ~CV ~AB |  | VL VM +RF GM +GE +BF
Sit Up with Arms on Chest: - | AB |  | bw | UA +LA
Sit Up: Assisted | AB |  | bw | UA +LA
Sitted Alternate Leg Raise: Barbell | AB |  |  | LA +UA
Skater Hops: - | | | cardio
Ski Ergometer: - | TR | SH ~FA | bw | TA TL +TM +FD
Ski Step: - | | | cardio
Skier: Barbell | SH | TR ~AB |  | FD +SD +TA +TM
Skin the Cat: - | UB | SH ~AB ~FA | bw | RH +TE +FD
Sledge Hammer: Hammer | AB | SH ~FA |  | UA LA +FD
Speed Squat: Barbell | QD GL | HM AD ~CV ~AB |  | VL VM +RF GM +AM ~BF
Spell Caster: Dumbbell | AB | OB ~LB |  | UA LA
Sphinx: - | LB | GL HM | bw | +GM +BF
Spider Crawl Push Up: - | GL | CH SH ~AB | bw | GM +MC +FD
Spine Twist: - | AB | OB ~LB | bw | UA +LA
Split Squat: Suspension | QD | GL HM ~CV ~AB | bw | VL VM +RF +GM +GE +BF
Sprint Lunge: Smith Machine | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Squat (on Knees): Barbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +BF
Squat Jerk: Barbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +BF
Squat Jump Step Rear Lunge: Barbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
Squat Row (with Rope Attachment): Cable | LT | BI UB SH ~FA ~AB |  | LL +UL +BR +BL +RH +TE +RD
Squat on Bosu Ball: Bosu Ball | QD | GL HM AD ~CV ~AB | bw | VL VM +RF +GM +AM ~BF
Squat to Overhead Reach with Twist: - | QD | GL HM ~AB | bw | VL VM +RF +GM +BF
Squat to Overhead Reach: - | QD | GL HM ~AB | bw | VL VM +RF +GM +BF
Squat: Weighted | QD GL | HM AD ~CV ~AB | bw | VL VM +RF GM +AM ~BF
Squatting Curl: Cable | BI | ~FA ~AB |  | BL BS +BR
Squatting Row: - | UB | BI SH ~FA ~AB | bw | RH +TE +BR +BL +RD
Stalder Press: - | TR | SH ~AB | bw | TA TL +TM +FD +SD
Standing Ab Rollerout: Barbell | AB | SH ~LB |  | UA LA +FD
Standing Alternate Hammer Curl and Press: Dumbbell | BI | SH ~FA |  | BR +BL +FD +SD
Standing Alternate Overhead Press: Dumbbell | SH | TR ~AB |  | FD +SD +TA +TM
Standing Alternate Raise: Dumbbell | SH | TP ~FA |  | SD ~FD +UT
Standing Alternating Tricep Kickback: Dumbbell | TR | SH |  | TL TA +TM +RD
Standing Archer: - | UB | SH BI ~FA | bw | RH +TE +FD +BR +BL
Standing Around World: Dumbbell | SH | TR ~FA |  | FD +SD +TA +TM
Standing Back Wrist Curl: Barbell | FA | BI SH |  | FF +BL +BS +FD
Standing Back Wrist Curl: Cable | FA | BI |  | FF +BL +BS
Standing Back Wrist Curl: Smith Machine | FA | BI TR |  | FF +BS +TA +TM
Standing Behind Head Military Press: Smith Machine | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Standing Behind Neck Press: Barbell | SH | TR UB |  | FD +SD +TA +TM ~RH
Standing Bent Over One Arm Triceps Extension: Dumbbell | TR | SH UB |  | TA TL +TM +FD ~RH
Standing Bent Over Two Arm Triceps Extension: Dumbbell | TR | SH UB |  | TA TL +TM +FD ~RH
Standing Biceps Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Standing Bradford Press: Barbell | SH | TR UB |  | FD +SD +TA +TM ~RH
Standing Calf Raise (on a Staircase): - | CV |  | bw | GA +SO
Standing Calf Raise: Cable | CV |  |  | GA +SO
Standing Calves: - | CV | HM GL | bw | GA ~SO +BF +GM
Standing Chest Press: Machine | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Standing Chin Up: Assisted | LT | BI ~FA | bw | LL +UL +BL +BS
Standing Close Grip Curl: Barbell | BI | ~FA |  | BL BS +BR
Standing Close Grip Military Press: Barbell | SH | TR UB ~AB |  | FD +SD +TA +TL ~RH
Standing Close Grip One Arm Row: - | LT UB | BI TP ~FA | bw | +TE RH LL +UL +MT +BR +BL
Standing Close Grip Row: - | LT UB | BI TP ~FA | bw | +TE RH LL +UL +MT +BR +BL
Standing Concentration Curl: Barbell | BI | ~FA |  | BL BS +BR
Standing Concentration Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Standing Cross Over High Reverse Fly: Cable | SH | TP UB |  | RD ~SD +MT +RH
Standing Crunch (with Rope Attachment): Cable | AB | OB |  | UA +LA
Standing Crunch: Band | AB | OB |  | UA +LA
Standing Crunch: Cable | AB | OB |  | UA +LA
Standing Curl: Weighted | BI | ~FA | bw | BL BS +BR
Standing Fly: Cable | CH | SH TR |  | MC +UC +FD ~TL
Standing French Press: EZ Bar | TR | SH |  | TL +TM +FD +SD
Standing Front Raise Above Head: Dumbbell | SH | TP BI |  | FD ~SD +UT +BR +BL
Standing Front Raise Over Head: Barbell | SH | TR UB ~TP |  | FD ~SD +TA +TM +RH
Standing Hand Squeeze: Weighted | FA | BI TR | bw | FF +BR +BL +TA +TM
Standing Hip Extension: Cable | GL | HM QD |  | GM +BF +VL +VM
Standing Inner Curl: Cable | BI | ~FA |  | BL BS +BR
Standing Kickback: Dumbbell | TR | SH |  | TL TA +TM +RD
"""

private const val MORE_2 = """
Standing Leg Calf Raise: Barbell | CV |  |  | GA +SO
Standing Leg Calf Raise: Smith Machine | CV |  |  | GA +SO
Standing Lift: Cable | AB | OB ~LB |  | UA LA
Standing Military Press: Smith Machine | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Standing One Arm Concentration Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Standing One Arm Curl (over Incline Bench): Dumbbell | BI | ~FA |  | BL +BS
Standing One Arm Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Standing One Arm Palm in Press: Dumbbell | SH | TR ~AB |  | FD +SD +TL +TA +TM
Standing One Arm Reverse Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Standing One Arm Row: - | LT UB | BI TP ~FA | bw | +TE RH LL +UL +MT +BR +BL
Standing One Arm Triceps Extension: Cable | TR | SH |  | TA TL +TM +FD
Standing One Leg Calf Raise: Cable | CV |  |  | GA +SO
Standing Overhead Press: Dumbbell | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Standing Overhead Triceps Extension: Barbell | TR | SH |  | TL +TM +FD
Standing Palms in Press: Dumbbell | SH | TR CH |  | FD +SD +TL +TA +TM +MC
Standing Pelvic Tilt: - | LB | ~AB | bw
Standing Preacher Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Standing Pull Up: Assisted | LT | BI ~FA | bw | UL LL +BR +BL
Standing Pulldown (with Rope): Cable | BI | SH ~FA |  | BR +BL ~RD
Standing Rear Delt Row (with Rope): Cable | SH | TP UB BI |  | RD ~SD +MT +RH +BR +BL
Standing Rear Delt Row: Band | SH | TP UB BI |  | RD ~SD +MT +RH +BR +BL
Standing Reverse Curl: Dumbbell | FA BI |  |  | BO BR +FE +BL
Standing Reverse Grip Curl: Barbell | FA BI |  |  | BO BR +FE +BL
Standing Reverse Grip One Arm Overhead Tricep Extension: Cable | TR | SH |  | TL +TM +FD
Standing Rocking Leg Calf Raise: Barbell | CV |  |  | GA +SO
Standing Row (v Bar): Cable | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Standing Row: - | UB LT TP | BI SH ~FA | bw | RH +TE LL +UL MT +BR +BL +RD
Standing Shoulder External Rotation: Cable | RC | SH TP |  | +RD +MT
Standing Single Leg Curl: - | HM | GL | bw | BF IH +GM +GE
Standing Triceps Extension: Dumbbell | TR | SH |  | TA TL +TM +FD
Standing Twist Row (v Bar): Cable | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Standing Twist: Barbell | AB | OB ~LB |  | UA +LA
Standing Twisting Crunch: Band | AB | OB |  | UA +LA
Standing Up Straight Crossovers: Cable | CH | SH TR |  | MC +LC +FD +TA +TM
Standing Wheel Rollerout: Wheel | AB | SH ~LB | bw | UA LA +FD
Standing Wide Grip Biceps Curl: Barbell | BI | ~FA |  | BL BS +BR
Standing Wide Grip Biceps Curl: EZ Bar | BI | ~FA |  | BL BS +BR
Standing Wide Grip Curl: Barbell | BI | SH ~FA |  | BL BS +BR +FD
Standing Wide Military Press: Barbell | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Standing Zottman Preacher Curl: Dumbbell | BI | ~FA |  | BL BS +BR
Stationary Bike Walk: - | | | cardio
Step Up Lunge: Dumbbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
Step Up Single Leg Balance with Bicep Curl: Dumbbell | BI | QD GL HM ~FA ~AB |  | BL BS +BR +VL +VM +GM +GE +BF +IH
Step Up Split Squat: Dumbbell | QD | GL HM ~CV ~AB |  | VL VM +RF +GM +GE +BF
Step Up: Band | GL | QD HM ~CV ~AB |  | GM +GE +VL +VM +BF
Stiff Leg Deadlift: Band | GL | HM ~LB ~AB |  | GM +BF +IH
Stiff Leg Good Morning: Barbell | GL | HM ~LB ~AB |  | GM +BF +IH
Straddle Maltese: - | AB | SH CH | bw | UA LA +FD +MC
Straddle Planche: - | AB | SH TR CH | bw | UA LA +FD +TL +TA +TM +MC
Straight Arm Pulldown (with Rope): Cable | LT | BI ~FA |  | LL +UL +BR +BL
Straight Arm Pulldown: Cable | LT | SH BI ~FA |  | LL +UL ~RD +BR +BL
Straight Arm Pullover: Dumbbell | CH | LT TR |  | MC +LC +LL +TL
Straight Back Seated Row: Cable | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Straight Back Stiff Leg Deadlift: Band | GL | HM ~LB ~AB |  | GM +BF +IH
Straight Bar Dip: Weighted | CH | TR SH | bw | LC +MC +TL +TA +FD
Straight Leg Deadlift: Barbell | HM | GL LB ~AB |  | BF IH +GM
Straight Leg Deadlift: Dumbbell | GL | HM ~LB ~AB |  | GM +BF +IH
Straight Leg Outer Hip Abductor: - | GL | HM | bw | GE +GM +BF
Sumo High Pull: Kettlebell | TP | SH GL HM |  | UT +SD +GM +BF
Sumo Pull Through: Dumbbell | GL | HM QD ~AB |  | GM +BF +VL +VM
Sumo Squat: Smith Machine | QD GL AD | HM ~CV ~AB |  | VL VM +RF GM AM +SA ~BF
Superman Push Up: - | CH | SH ~AB | bw | MC +UC +LC +FD
Supine Chest Throw: Medicine Ball | TR | CH SH |  | TA TL +TM +MC +FD
Supine Reverse Fly: Cable | SH | TP UB |  | RD ~SD +MT +RH
Supine Triceps Extension: Stability Ball | TR | SH | bw | TA TL +TM +FD
Supported Squat: Dumbbell | QD | GL HM AD ~CV ~AB |  | VL VM +RF +GM +AM ~BF
Svend Press: Weighted | CH | SH TR | bw | MC +FD +TL +TA +TM
Swing 360: - | | | cardio
T Bar Reverse Grip Row: Machine | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BL +BS
Thibaudeau Kayak Row: Cable | LT | BI UB SH TP ~FA |  | LL +UL +BR +BL +RH +TE +MT +RD
Three Bench Dip: - | TR | CH SH | bw | TL TA +TM +LC +FD
Three Bench Dips: Weighted | TR | CH SH | bw | TL TA +TM +LC +FD
Tire Flip: Tire | GL | HM QD ~AB |  | GM +BF +VL +VM
Toe Raise: Smith Machine | CV |  |  | GA ~SO
Tricep Kickback with Stork Stance: Dumbbell | TR | SH |  | TL TA +TM +RD
Triceps Dip (bench Leg): - | TR | CH SH | bw | TL TA +TM +LC +FD
Triceps Dip (between Benches): - | TR | CH SH | bw | TL TA +TM +LC +FD
Triceps Dip (kneeling): Assisted | TR | CH SH | bw | TL TA +TM +LC +FD
Triceps Dip on High Parallel Bars: Weighted | TR | CH SH | bw | TL TA +TM +LC +FD
Triceps Press: - | TR | SH | bw | TA TL +TM +FD +SD
Triceps Pushdown (v Bar) (with Arm Blaster): Cable | TR | ~FA |  | TA +TM
Tuck Crunch: - | AB |  | bw | LA +UA
Tuck Reverse Crunch: Cable | AB |  |  | LA +UA
Turkish Get Up (squat Style): Kettlebell | GL | QD HM ~AB |  | GM +VL +VM +BF
Twin Handle Parallel Grip Lat Pulldown: Cable | LT | BI UB SH ~FA |  | UL LL +BR +BL +TE ~RD
Twist (up Down): Cable | AB | OB ~LB |  | UA +LA
Twist Hip Lift: - | GL | HM ~OB | bw | GM +BF
Twisted Leg Raise: - | AB | OB | bw | LA +UA
Twisting Bench Press: Dumbbell | TR | CH SH |  | TA TL +TM +MC +FD
Twisting Overhead Press: Band | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Twisting Pull: Cable | LT | SH BI ~FA |  | LL +UL +FD +BR +BL
Two Arm Clean: Kettlebell | SH | TP ~FA ~AB |  | FD +SD +UT
Two Arm Curl on Incline Bench: Cable | BI | ~FA |  | BL +BS
Two Arm Military Press: Kettlebell | SH | TR UB ~AB |  | FD +SD +TA +TM ~RH
Two Arm Row: Kettlebell | UB LT TP | BI ~FA |  | RH +TE LL +UL MT +BR +BL
Two Arm Tricep Kickback: Cable | TR | SH |  | TL TA +TM +RD
Underhand Pulldown: Band | LT | BI ~FA |  | LL +UL +BL +BS
Underhand Pulldown: Cable | LT | BI ~FA |  | LL +UL +BL +BS
Unilateral Row: Machine | LT UB | BI TP ~FA |  | RH +TE LL +UL +MT +BR +BL
Upper Chest Crossovers: Cable | CH | SH TR |  | MC +LC +FD +TL +TA +TM
Upper Row: Cable | UB LT TP | BI SH ~FA |  | RH +TE LL +UL MT +BR +BL +RD
Upright Row (back Pov): Dumbbell | SH | TP BI |  | SD +FD +UT +BR +BL
Upright Row: Smith Machine | SH | TP BI |  | SD +FD +UT +BR +BL
Upright Shoulder External Rotation: Dumbbell | RC | SH TP |  | +RD +MT
Upward Facing Dog: - |  |  | bw
V Sit on Floor: - | AB |  | bw | UA LA
V Up: Band | AB |  |  | UA LA
Vertical Leg Raise (on Parallel Bars): - | AB | HF | bw | LA +UA
Vertical Pallof Press: Band | AB | OB GL |  | UA LA +GM
W Press: Dumbbell | SH | TR CH |  | FD +SD +TL +TA +TM +MC
Waiter Biceps Curl: Dumbbell | BI | SH ~FA |  | BL BS +BR +FD
Walk Elliptical Cross Trainer: - | | | cardio
Walking High Knees Lunge: - | | | cardio
Walking on Incline Treadmill: - | | | cardio
Walking on Stepmill: - | | | cardio
Wheel Rollerout: Wheel | AB | ~LB | bw | UA LA
Wheel Run: - | | | cardio
Wide Bench Press: Barbell | CH | SH TR |  | MC +UC +LC +FD +TL +TA +TM
Wide Grip Bench Press: Smith Machine | CH | TR SH |  | MC +UC +LC +TL +TA +TM +FD
Wide Grip Chest Dip (kneeling): Assisted | CH | TR SH | bw | LC +MC +TL +TA +FD
Wide Grip Chest Dip on High Parallel Bars: - | CH | TR SH | bw | LC +MC +TL +TA +FD
Wide Grip Decline Bench Press: Smith Machine | CH | TR SH |  | LC +MC +TL +TA +TM ~FD
Wide Grip Pull Up: - | LT | BI ~FA | bw | UL +LL +BR +BL
Wide Grip Rear Pull Up: - | LT | BI ~FA | bw | UL +LL +BR +BL
Wide Grip Rear Pulldown Behind Neck: Cable | LT | BI UB SH ~FA |  | UL +LL +BR +BL +TE ~RD
Wide Grip Upright Row: Barbell | SH | TP BI |  | SD +FD +UT +BR +BL
Wide Hand Push Up: - | CH | TR SH ~AB | bw | MC +UC +LC +TL +TA +TM +FD
Wide Reverse Grip Bench Press: Barbell | CH | TR SH |  | UC +MC +TL +TA +TM +FD
Wide Squat: Barbell | QD AD | GL HM ~CV ~AB |  | VL VM +RF +GM AM +SA ~BF
Wind Sprints: - | AB | QD HM ~CV | bw | UA LA +VL +VM +BF
Windmill: Kettlebell | AB | OB SH |  | UA LA +FD
Wrist Circles: - |  |  | bw
Wrist Curl: Band | FA | BI TR |  | FF +BL +BS +TA +TM
Wrist Rollerer: Weighted | FA | BI TR | bw | FF FE +BR +BL +TA +TM
Y Raise: Band | SH | TP UB |  | SD +RD +LW +RH
Zottman Preacher Curl: Dumbbell | BI | ~FA |  | BL BS +BR
"""

internal val MORE_TABLE: String get() = MORE_0 + MORE_1 + MORE_2
