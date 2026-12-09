#!/usr/bin/env bash
# The whole test suite in one Gradle launch: the app's Robolectric tests (`-Psuite`: a fresh test JVM per class, two side by side,
# a failed test tried once more), then core's tests. Prints one line per class, each failed test, and each test that passed only on
# its second try (a Robolectric launch can time out under load; such a test is named, not hidden).
#
#   tools/test/suite.sh                    every class
#   tools/test/suite.sh Round56Test Round37Test     only these classes (the ones a change touches, while building)
#   FORKS=1 tools/test/suite.sh            one test JVM at a time (less memory, for when the emulator is running short)
#
# Before 2026-12-05 the suite was one Gradle launch per class, about 25 minutes for 36 classes.
set -u
cd "$(dirname "$0")/../.."
export JAVA_HOME="${JAVA_HOME:-/c/Program Files/Android/Android Studio/jbr}"
export ANDROID_HOME="${ANDROID_HOME:-C:/Users/Rohan/AppData/Local/Android/Sdk}"
RESULTS=app/build/test-results/testDebugUnitTest
FILTERS=()
for c in "$@"; do FILTERS+=(--tests "clean.app.$c"); done
mkdir -p build
start=$(date +%s)
./gradlew -q :app:testDebugUnitTest -Psuite -PtestForks="${FORKS:-2}" --continue "${FILTERS[@]}" > build/suite-gradle.txt 2>&1
app=$?
mid=$(date +%s)
node - "$RESULTS" <<'EOF'
const fs = require('fs'), path = require('path');
const dir = process.argv[2];
let files = [];
try { files = fs.readdirSync(dir).filter(f => f.startsWith('TEST-') && f.endsWith('.xml')).sort(); } catch (e) {}
if (!files.length) { console.log('no results: see build/suite-gradle.txt'); process.exit(); }
let total = 0, failed = 0;
const retried = [];
for (const f of files) {
  const xml = fs.readFileSync(path.join(dir, f), 'utf8');
  const cls = f.slice(5, -4).replace(/^clean\.app\./, '');
  // A test tried twice is in the file twice; it failed only if no try passed.
  const runs = new Map();
  for (const m of xml.matchAll(/<testcase name="([^"]*)"[^>]*?(\/>|>([\s\S]*?)<\/testcase>)/g)) {
    const ok = !(m[3] || '').includes('<failure') && !(m[3] || '').includes('<error');
    const skip = (m[3] || '').includes('<skipped');
    const r = runs.get(m[1]) || { ok: false, bad: false, skip: false };
    if (skip) r.skip = true; else if (ok) r.ok = true; else r.bad = true;
    runs.set(m[1], r);
  }
  const bad = [...runs].filter(([, r]) => !r.ok && !r.skip).map(([n]) => n);
  for (const [n, r] of runs) if (r.ok && r.bad) retried.push(`${cls}.${n}`);
  total += runs.size; failed += bad.length;
  console.log(`${cls}: ${runs.size} tests${bad.length ? `, ${bad.length} FAILED` : ''}`);
  for (const n of bad) console.log(`   FAILED ${n}`);
}
console.log(`app: ${total} tests in ${files.length} classes, ${failed} failed`);
for (const n of retried) console.log(`   passed on the second try: ${n}`);
EOF
echo "app gradle exit $app, $(( (mid - start) / 60 )) min $(( (mid - start) % 60 )) s"
if [ $# -eq 0 ]; then
  ./gradlew -q :core:jvmTest > build/suite-core.txt 2>&1
  echo "core exit $?, $(( ($(date +%s) - mid) / 60 )) min $(( ($(date +%s) - mid) % 60 )) s"
fi
