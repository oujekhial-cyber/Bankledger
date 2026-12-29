#!/usr/bin/env bash
set -euo pipefail
trap 'echo "::error::API31 check failed at line $LINENO; inspect android12-device.log"' ERR

# Bound adb calls so a wedged encoder/device fails with a phase instead of consuming the entire job.
ADB_BIN="$(command -v adb)"
adb() { timeout 90s "$ADB_BIN" "$@"; }
echo 'API31_PHASE=instrumentation'
timeout 10m gradle :launcher:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true --stacktrace
echo 'API31_PHASE=instrumentation-success'
mkdir -p android12-evidence
# Instrumentation exports diagnostic PNGs outside app-specific storage before UTP cleanup.
adb pull /sdcard/Download/launcher-evidence/ android12-evidence/
# UTP may uninstall the tested application after the suite. Install and seed an explicit,
# emulator-only fixture before checking reinstall preservation and capturing the actual app.
adb install -r -t launcher/build/outputs/apk/debug/launcher-debug.apk
adb shell am force-stop com.rahim.paperlauncher
adb shell cmd package query-activities --brief --components -a android.intent.action.MAIN -c android.intent.category.LAUNCHER > android12-components.txt
python3 - <<'PY'
import json, pathlib, re, xml.etree.ElementTree as ET
lines=pathlib.Path('android12-components.txt').read_text().splitlines()
pins=[]
for line in lines:
    component=line.strip()
    if not re.fullmatch(r'[a-zA-Z0-9_.$]+/[a-zA-Z0-9_.$]+',component):
        continue
    package,activity=component.split('/',1)
    if package.startswith('com.rahim.paperlauncher'):
        continue
    if activity.startswith('.'):
        activity=package+activity
    pins.append(package+'/'+activity)
pins=list(dict.fromkeys(pins))
assert len(pins)>=4, 'Not enough real installed apps found for a populated capture'
settings={'version':1,'pinned':pins[:12],'rainEnabled':True,'intensity':.75,'showClock':False}
root=ET.Element('map');ET.SubElement(root,'string',name='json').text=json.dumps(settings)
ET.ElementTree(root).write('android12-settings-before.xml',encoding='utf-8',xml_declaration=True)
PY
adb shell run-as com.rahim.paperlauncher mkdir -p shared_prefs
adb shell 'run-as com.rahim.paperlauncher sh -c "cat > shared_prefs/launcher_settings.xml"' < android12-settings-before.xml
echo 'API31_PHASE=reinstall'
echo 'Checking same-key in-place reinstall.'
adb install -r -t launcher/build/outputs/apk/debug/launcher-debug.apk
adb exec-out run-as com.rahim.paperlauncher cat shared_prefs/launcher_settings.xml > android12-settings-after.xml
cmp android12-settings-before.xml android12-settings-after.xml
echo 'Reinstall preserved launcher settings.'
adb shell am start -W -n com.rahim.paperlauncher/.MainActivity
adb shell pidof com.rahim.paperlauncher
adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity).*com.rahim.paperlauncher'
echo 'API31_PHASE=capture-rain'
adb shell screenrecord --time-limit 18 /sdcard/launcher-android12.mp4
adb shell screencap -p /sdcard/launcher-android12.png
adb pull /sdcard/launcher-android12.mp4 android12-evidence/
adb pull /sdcard/launcher-android12.png android12-evidence/
# Record every additional weather material in the actual populated launcher.
# This is emulator-only fixture setup, not composited footage or a screenshot overlay.
for mode in snow sunny lightning storm fog; do
  echo "API31_PHASE=capture-$mode"
  adb shell am force-stop com.rahim.paperlauncher
  python3 - "$mode" <<'PYWEATHER'
import json, pathlib, sys, xml.etree.ElementTree as ET
root=ET.parse('android12-settings-before.xml').getroot()
entry=root.find("string[@name='json']")
s=json.loads(entry.text)
s.update(weather=sys.argv[1],visualStyle='reference',weatherAmount=.75,gentleLightning=True)
entry.text=json.dumps(s)
ET.ElementTree(root).write('android12-weather-settings.xml',encoding='utf-8',xml_declaration=True)
PYWEATHER
  adb shell 'run-as com.rahim.paperlauncher sh -c "cat > shared_prefs/launcher_settings.xml"' < android12-weather-settings.xml
  adb shell am start -W -n com.rahim.paperlauncher/.MainActivity
  adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity).*com.rahim.paperlauncher'
  length=7
  if [[ "$mode" == lightning || "$mode" == storm ]]; then length=18; fi
  adb shell screenrecord --time-limit "$length" "/sdcard/weather-$mode.mp4"
  adb shell screencap -p "/sdcard/weather-$mode.png"
  adb pull "/sdcard/weather-$mode.mp4" android12-evidence/
  adb pull "/sdcard/weather-$mode.png" android12-evidence/
done

echo 'API31_PHASE=all-complete'
