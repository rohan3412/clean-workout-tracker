#!/bin/sh
# Records the start-up profile (app/src/main/baseline-prof.txt) on the running emulator: what start-up and the speed check's pages run,
# as Android's own profile of the app, so the release build has all of it (the Compose library's code included) compiled ahead of time.
# Round 54. Re-run it each round that changes what start-up or the main pages do, then tools/speed/benchmark.sh profile (Round 55).
#
# Before: the emulator (1080 x 2400, Medium_Phone_API_35) is running with the app's data in it (an invented Strong file imported) and a
# workout running (the speed check's first step opens it). JAVA_HOME and ANDROID_HOME set as in README.md.
# It installs the debug build over the app (same key, so the data stays): its names are the source's, which is what the release build's
# shrinker expects in the profile. It ends with the debug build installed; install the release build again afterwards.
# The taps are this emulator's screen positions; on another screen size they need changing.
set -e
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
A="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}/platform-tools/adb"
OUT=app/src/main/baseline-prof.txt
./gradlew :app:assembleDebug -q
$A install -r app/build/outputs/apk/debug/app-x86_64-debug.apk > /dev/null
$A shell pm art clear-app-profiles clean.app > /dev/null
$A shell am force-stop clean.app
$A shell input keyevent KEYCODE_WAKEUP
# The debug build is slow to start; taps sent while it is still busy end in Android's "isn't responding" dialog, which then swallows
# the rest of the taps. So: a long wait after start-up and between taps, and that dialog hidden while recording (restored at the end).
HIDE=$($A shell settings get global hide_error_dialogs | tr -d '\r')
$A shell settings put global hide_error_dialogs 1
$A shell am start -W -n clean.app/.MainActivity > /dev/null
sleep 25
tap() { $A shell input tap "$1" "$2"; sleep "${3:-4}"; }
# Home, scrolled; the running workout from the dock's pill, and back.
$A shell input swipe 540 1800 540 500 400; sleep 4
$A shell input swipe 540 600 540 1900 400; sleep 4
tap 875 2232 8; $A shell input keyevent KEYCODE_BACK; sleep 6
# The speed check (Profile, Settings, About and help, Speed, Run): it opens the workout, an exercise, a muscle, this week, Personal bests,
# Year in review, Trends and Progress, and flings the Library and History, three times each. Slower in the debug build: wait it out.
tap 600 2232; tap 993 188; tap 540 1732; tap 922 298; tap 540 1719 2
sleep 300
tap 647 2161
# Android saves the profile on a signal; then it is written out as text.
PID=$($A shell pidof clean.app | tr -d '\r')
$A shell run-as clean.app kill -s SIGUSR1 "$PID"
sleep 5
[ "$HIDE" = null ] && $A shell settings delete global hide_error_dialogs > /dev/null || $A shell settings put global hide_error_dialogs "$HIDE"
$A shell pm dump-profiles --dump-classes-and-methods clean.app > /dev/null
$A shell cat /data/misc/profman/clean.app-primary.prof.txt | tr -d '\r' | grep -v '^$' | sort -u > build/recorded-profile.txt
{
  echo "# The start-up profile: the code Android compiles ahead of time once the phone has installed it (the profile installer in the APK"
  echo "# does that, on a sideloaded install too; Android compiles it when the phone is idle and charging, or at once with"
  echo "# \`adb shell cmd package compile -m speed-profile -f clean.app\`). Without it the code is interpreted, and compiled anew after every update."
  echo "# First the hand-written wildcards (before Round 54 the whole profile), then the lines recorded on the emulator by"
  echo "# tools/speed/record-profile.sh (start-up, Home, the running workout and the speed check's pages). Change the wildcards in that script."
  echo "# Round 55: then tools/speed/benchmark.sh profile adds the lines Android's own profile recorder saw (start-up, Home, the Library, Progress,"
  echo "# Profile). Run them in that order: record-profile.sh writes the recorded part afresh, benchmark.sh profile only adds to it."
  cat <<'RULES'
HSPLclean/app/**->**(**)**
HSPLclean/core/**->**(**)**
Lclean/app/**;
Lclean/core/**;
# Compose libraries ship their own rules; Material 3's are few, and every screen here is built from it.
HSPLandroidx/compose/material3/**->**(**)**
Landroidx/compose/material3/**;
# The database and the flows every screen reads.
HSPLandroidx/room/**->**(**)**
Landroidx/room/**;
# Haze draws the dock's and the rest panel's blur on every frame they are in view; the lifecycle and activity classes run before the first frame.
HSPLdev/chrisbanes/haze/**->**(**)**
Ldev/chrisbanes/haze/**;
HSPLandroidx/lifecycle/**->**(**)**
Landroidx/lifecycle/**;
HSPLkotlinx/coroutines/flow/**->**(**)**
# Recorded.
RULES
  cat build/recorded-profile.txt
} > "$OUT"
echo "$(wc -l < build/recorded-profile.txt) lines recorded into $OUT"
