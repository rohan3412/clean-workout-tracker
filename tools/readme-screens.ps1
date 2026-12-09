# Retakes the pictures in the README: runs ReadmeShotsTest (the real app over a made-up log of an invented person, never real history)
# and copies its pictures into docs/screenshots/. Run it from anywhere, and again for each release so the README stays current.
#
#   powershell -ExecutionPolicy Bypass -File tools\readme-screens.ps1
#
# Needs a JDK 21 or newer (Android Studio's bundled one is used when JAVA_HOME is not set). It is a Robolectric test like the other screen tests: where
# Robolectric cannot load its Android jar (a path with a space), set ROBOLECTRIC_DEPS as README.md ("On-device tests") describes.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not $env:JAVA_HOME) {
    $jbr = 'C:\Program Files\Android\Android Studio\jbr'
    if (Test-Path $jbr) { $env:JAVA_HOME = $jbr } else { throw 'Set JAVA_HOME to a JDK 21 or newer.' }
}

& .\gradlew.bat :app:testDebugUnitTest --tests 'clean.app.ReadmeShotsTest'
if ($LASTEXITCODE -ne 0) { throw 'ReadmeShotsTest failed.' }

$from = Join-Path $root 'app\build\screens\readme'
$to = Join-Path $root 'docs\screenshots'
New-Item -ItemType Directory -Force $to | Out-Null
$pictures = Get-ChildItem $from -Filter *.png
if (-not $pictures) { throw "No pictures in $from: the test took no pictures (see the note at the top about ROBOLECTRIC_DEPS)." }
$pictures | Copy-Item -Destination $to -Force
"Copied $($pictures.Count) pictures to docs\screenshots"
