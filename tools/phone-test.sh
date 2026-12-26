#!/bin/bash
# Installs the app on the emulator, runs the tests and collects screenshots in out/.
mkdir -p out
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb logcat -c
# Another phone: SIZE=720x1280 DENSITY=320 FONT=1.5
[ -n "$SIZE" ] && adb shell wm size $SIZE && adb shell wm density $DENSITY && sleep 5
[ -n "$FONT" ] && adb shell settings put system font_scale $FONT && sleep 3
# The emulator's own home screen sometimes hangs and covers the screenshots.
adb shell settings put global hide_error_dialogs 1
# One that came up earlier stays until its app is gone.
for i in 1 2 3 4 5 6; do
  adb shell am force-stop com.google.android.apps.nexuslauncher; adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null; sleep 4
  adb shell dumpsys window windows | grep -q "Application Not Responding" || break
done
# A clean status bar for the pictures.
adb shell settings put global sysui_demo_allowed 1
D="adb shell am broadcast -a com.android.systemui.demo -e command"
$D enter; $D clock -e hhmm 0930; $D notifications -e visible false; $D battery -e level 100 -e plugged false; $D network -e wifi show -e level 4 -e mobile hide
# ONLY: names of tests, to try one thing quickly.
timeout 900 adb shell am instrument -w ${ONLY:+-e class $ONLY} com.asuralabs.pdf.test/androidx.test.runner.AndroidJUnitRunner | tee out/tests.txt
adb pull /sdcard/Android/data/com.asuralabs.pdf/files/shots out/ || true
adb logcat -d -v brief | grep -E "Paperklar|AndroidRuntime|FATAL" | tail -300 > out/logcat.txt
grep -q "^OK (" out/tests.txt && grep -q "release ok" out/speed.txt
