#!/usr/bin/env bash
set -euo pipefail
trap 'echo "::error::API31 check failed at line $LINENO; inspect android12-device.log"' ERR

gradle :launcher:connectedDebugAndroidTest --stacktrace
mkdir -p android12-evidence
adb pull /sdcard/Android/data/com.rahim.paperlauncher/files/ android12-evidence/ || true
echo 'API31 tests passed. Checking same-key in-place reinstall.'
adb install -r -t launcher/build/outputs/apk/debug/launcher-debug.apk
adb shell run-as com.rahim.paperlauncher sh -c '"test -f shared_prefs/launcher_settings.xml"'
echo 'Reinstall preserved launcher settings.'
adb shell am force-stop com.rahim.paperlauncher
adb shell am start -n com.rahim.paperlauncher/.MainActivity
adb shell screenrecord --time-limit 18 /sdcard/launcher-android12.mp4
adb shell screencap -p /sdcard/launcher-android12.png
adb pull /sdcard/launcher-android12.mp4 android12-evidence/
adb pull /sdcard/launcher-android12.png android12-evidence/
