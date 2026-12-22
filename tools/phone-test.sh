#!/bin/bash
# Installs the app on the emulator, runs the tests and collects screenshots in out/.
mkdir -p out
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb logcat -c
# The emulator's own home screen sometimes hangs and covers the screenshots.
adb shell settings put global hide_error_dialogs 1
timeout 900 adb shell am instrument -w com.asuralabs.pdf.test/androidx.test.runner.AndroidJUnitRunner | tee out/tests.txt
adb pull /sdcard/Android/data/com.asuralabs.pdf/files/shots out/ || true
adb logcat -d -v brief | grep -E "Paperklar|AndroidRuntime|FATAL" | tail -300 > out/logcat.txt
grep -q "^OK (" out/tests.txt && grep -q "release ok" out/speed.txt
