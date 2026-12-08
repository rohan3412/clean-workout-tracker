#!/bin/sh
# Round 55: Android's own Macrobenchmark on a phone or the emulator (the benchmark/ module).
#
#   tools/speed/benchmark.sh measure   cold start-up (with the start-up profile and with nothing compiled), then the frames of flinging Home,
#                                      opening and flinging the Library and switching to Progress; prints the middle figures.
#   tools/speed/benchmark.sh profile   records the start-up profile on the unshrunk "profiling" build and adds its lines to the recorded part of
#                                      app/src/main/baseline-prof.txt (the lines record-profile.sh recorded stay; nothing is listed twice).
#
# Both install the benchmark builds, whose app id is clean.app.benchmark, fill them with invented workouts (BenchmarkSeed) and remove them
# again at the end, also after an interruption (a cable pulled, Ctrl+C). clean.app and its data on the phone are never touched.
# Needs JAVA_HOME and ANDROID_HOME as in README.md. With one device connected it uses that one; with more (a phone and the emulator), it
# uses the phone, or ANDROID_SERIAL if set. "profile" needs Android 13 or later. Keep the phone unlocked with the screen on: the tests tap
# through the app themselves. Each part's results are kept in build/benchmark-results as soon as it ends, so an interrupted run loses
# only the part it was in. On an emulator the figures are rough: Macrobenchmark says so, and this script lets it run anyway.
set -e
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
A="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}/platform-tools/adb"
MODE="${1:-measure}"
if [ -z "$ANDROID_SERIAL" ]; then
  DEVICES=$($A devices | awk 'NR > 1 && $2 == "device" { print $1 }')
  PHONES=$(echo "$DEVICES" | grep -v '^emulator-' || true)
  if [ "$(echo "$DEVICES" | grep -c .)" = 1 ]; then ANDROID_SERIAL="$DEVICES"
  elif [ "$(echo "$PHONES" | grep -c .)" = 1 ]; then ANDROID_SERIAL="$PHONES"
  else echo "Connect one phone (with USB debugging allowed), or set ANDROID_SERIAL to one of:"; $A devices; exit 1; fi
fi
# Gradle's test run and adb both read ANDROID_SERIAL, so neither touches another device.
export ANDROID_SERIAL
echo "Device: $ANDROID_SERIAL ($($A shell getprop ro.product.model | tr -d '\r'), Android $($A shell getprop ro.build.version.release | tr -d '\r'))"
cleanup() { $A uninstall clean.app.benchmark > /dev/null 2>&1 || true; $A uninstall clean.benchmark > /dev/null 2>&1 || true; }
trap cleanup EXIT INT TERM
ARGS=-Pandroid.testInstrumentationRunnerArguments
EMU=""
[ "$($A shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ] && EMU="$ARGS.androidx.benchmark.suppressErrors=EMULATOR,LOW-BATTERY,UNLOCKED"
OUTDIR=benchmark/build/outputs/connected_android_test_additional_output
KEEP="build/benchmark-results/$ANDROID_SERIAL-$MODE-$(date +%Y%m%d-%H%M)"
mkdir -p "$KEEP"
# Runs one test class and keeps what it wrote; a failed part is said and the next one still runs.
part() {
  rm -rf "$OUTDIR"
  if ./gradlew :benchmark:"$1" -q "$ARGS.class=$2" $EMU; then echo "$2: done"; else echo "$2: FAILED (see benchmark/build/reports/androidTests)"; fi
  # Each part in a folder of its own: every part writes a file of the same name, and the start-up figures were once overwritten by the
  # scrolling ones (2026-12-05).
  mkdir -p "$KEEP/${2##*.}"
  [ -d "$OUTDIR" ] && find "$OUTDIR" -type f \( -name '*.json' -o -name '*-prof.txt' \) -exec cp {} "$KEEP/${2##*.}/" \; || true
}
case "$MODE" in
measure)
  part connectedBenchmarkAndroidTest clean.benchmark.StartupBenchmark
  part connectedBenchmarkAndroidTest clean.benchmark.ScrollBenchmark
  echo "Results kept in $KEEP"
  if command -v node > /dev/null; then
    for JSON in "$KEEP"/*/*.json; do
      [ -f "$JSON" ] || continue
      node -e '
        const r = JSON.parse(require("fs").readFileSync(process.argv[1], "utf8"));
        const n = x => Math.round(x * 10) / 10;
        for (const b of r.benchmarks) for (const [k, m] of Object.entries(b.metrics || {})) console.log(`${b.name}: ${k} median ${n(m.median)} (${n(m.minimum)} to ${n(m.maximum)})`);
        for (const b of r.benchmarks) for (const [k, m] of Object.entries(b.sampledMetrics || {})) console.log(`${b.name}: ${k} P50 ${n(m.P50)}, P90 ${n(m.P90)}, P99 ${n(m.P99)}`);
      ' "$JSON"
    done
  fi
  ;;
profile)
  part connectedProfilingAndroidTest clean.benchmark.StartupProfileGenerator
  # Saved as ...-startup-prof.txt (and a copy with the date in its name); the lines are a baseline profile's.
  GOT=$(find "$KEEP" -name '*-prof.txt' | grep -v -- '-prof-20[0-9][0-9]-' | head -n 1)
  [ -n "$GOT" ] || { echo "No profile came back; see benchmark/build/reports/androidTests."; exit 1; }
  OUT=app/src/main/baseline-prof.txt
  # Everything up to "# Recorded." is hand-written; the recorded lines below it gain the new ones.
  sed '/^# Recorded\.$/q' "$OUT" > build/profile-head.txt
  { sed '1,/^# Recorded\.$/d' "$OUT"; tr -d '\r' < "$GOT"; } | grep -v '^$' | sort -u > build/profile-lines.txt
  BEFORE=$(sed '1,/^# Recorded\.$/d' "$OUT" | wc -l)
  cat build/profile-head.txt build/profile-lines.txt > "$OUT"
  echo "$(wc -l < "$GOT") lines recorded; $OUT now lists $(wc -l < build/profile-lines.txt) (was $BEFORE)."
  ;;
*) echo "usage: $0 measure|profile"; exit 2 ;;
esac
