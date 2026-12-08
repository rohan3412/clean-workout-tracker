# Makes the release signing key for Clean (docs/distribution.md, step 1). Run it yourself, once, and back the result up before anything is signed with it:
# losing this file or its passwords means the app can never be updated again, on any store.
#
#   powershell -ExecutionPolicy Bypass -File tools\make-release-key.ps1
#
# The key is written OUTSIDE the project folder (default %USERPROFILE%\clean-release-key\clean-release.jks), never into git. keytool asks you for the
# passwords: use a long one and keep it in your password manager. Nothing here touches the phone or the app.
param([string]$Folder = (Join-Path $env:USERPROFILE 'clean-release-key'))
$ErrorActionPreference = 'Stop'

$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\keytool.exe' } else { 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe' }
if (-not (Test-Path $keytool)) { throw "keytool not found at $keytool. Set JAVA_HOME to a JDK." }
$root = Split-Path -Parent $PSScriptRoot
if ((Resolve-Path -LiteralPath (New-Item -ItemType Directory -Force $Folder)).Path.StartsWith($root, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Choose a folder outside the project ($root): a key inside it could end up in git."
}
$jks = Join-Path $Folder 'clean-release.jks'
if (Test-Path $jks) { throw "$jks already exists. It is not overwritten; move it away first only if you are sure it was never used to sign anything." }

# RSA 4096, valid for about 27 years (Play wants the key to outlive 2033). The alias is the name the build asks for.
& $keytool -genkeypair -v -keystore $jks -alias clean -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Clean'
if ($LASTEXITCODE -ne 0) { throw 'keytool failed; no key was made.' }

''
'The key is at: ' + $jks
'Its fingerprint (write it down; stores and Obtainium can show it so you can check an APK):'
& $keytool -list -v -keystore $jks -alias clean | Select-String 'SHA256:'
''
'Next, in this order:'
'  1. Copy the folder to two places that are not this PC (a USB stick, your password manager''s file storage). Write the passwords down with it.'
'  2. To sign on this PC, set these in the shell that runs the build (they are read by app/build.gradle.kts):'
'       $env:CLEAN_RELEASE_KEYSTORE = ''' + $jks + ''''
'       $env:CLEAN_RELEASE_STORE_PASSWORD = ''...'';  $env:CLEAN_RELEASE_KEY_ALIAS = ''clean'';  $env:CLEAN_RELEASE_KEY_PASSWORD = ''...'''
'  3. To sign on GitHub, add these secrets (Settings, Secrets and variables, Actions): CLEAN_RELEASE_KEYSTORE_BASE64 ='
'       [Convert]::ToBase64String([IO.File]::ReadAllBytes(''' + $jks + '''))'
'     plus CLEAN_RELEASE_STORE_PASSWORD, CLEAN_RELEASE_KEY_ALIAS (clean) and CLEAN_RELEASE_KEY_PASSWORD.'
'  4. An APK signed with this key will not install over the one on your phone (that one has the debug key): back up in the app, uninstall, install, restore.'
