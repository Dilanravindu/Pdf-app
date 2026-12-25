#!/bin/bash
# Installs the app on the emulator, runs the tests and collects screenshots in out/.
mkdir -p out
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb logcat -c
# The emulator's own home screen sometimes hangs and covers the screenshots.
adb shell settings put global hide_error_dialogs 1
# A clean status bar for the pictures.
adb shell settings put global sysui_demo_allowed 1
D="adb shell am broadcast -a com.android.systemui.demo -e command"
$D enter; $D clock -e hhmm 0930; $D notifications -e visible false; $D battery -e level 100 -e plugged false; $D network -e wifi show -e level 4 -e mobile hide
# ONLY: names of tests, to try one thing quickly.
timeout 900 adb shell am instrument -w ${ONLY:+-e class $ONLY} com.asuralabs.pdf.test/androidx.test.runner.AndroidJUnitRunner | tee out/tests.txt
adb pull /sdcard/Android/data/com.asuralabs.pdf/files/shots out/ || true
adb logcat -d -v brief | grep -E "Paperklar|AndroidRuntime|FATAL" | tail -300 > out/logcat.txt
grep -q "^OK (" out/tests.txt && grep -q "release ok" out/speed.txt
