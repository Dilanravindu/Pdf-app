#!/bin/bash
# Checks the optimised app, the one people install: start time, opening a 12 page PDF, reading, dark look.
mkdir -p out/shots
P=com.asuralabs.pdf
start() { # name
  for i in 1 2 3 4 5; do adb shell am force-stop $P; sleep 2; adb shell am start -W -n $P/.HomeActivity | grep TotalTime | tr -dc '0-9\n'; done | sort -n | sed -n 3p | sed "s/^/start $1 ms: /" | tee -a out/speed.txt
}
open_pdf() { # name
  adb logcat -c
  adb shell am start -a android.intent.action.VIEW -t application/pdf -d content://media/external/file/$ID -n $P/.HomeActivity --grant-read-uri-permission >/dev/null
  for i in $(seq 1 90); do sleep 1; adb logcat -d -s Paperklar | grep -q "read first pages" && break; done
  adb logcat -d -s Paperklar | grep -E "opened|read first|page with" | sed "s/.*: /$1: /" | tee -a out/speed.txt
}
adb shell settings put global hide_error_dialogs 1
# Right after the start the storage is not ready yet.
for i in $(seq 1 30); do adb push tools/test-letter.pdf /sdcard/Download/test-letter.pdf && break; sleep 3; done
adb shell content call --method scan_file --uri content://media --arg /sdcard/Download/test-letter.pdf
ID=$(adb shell "content query --uri content://media/external/file --projection _id --where \"_display_name='test-letter.pdf'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
echo "media id $ID"
adb install -r -g app/build/outputs/apk/debug/app-debug.apk; start before; open_pdf before
adb uninstall $P
adb install -r -g app/build/outputs/apk/release/app-release.apk; start after; open_pdf after
sleep 3
adb shell cmd uimode night yes; sleep 4
adb exec-out screencap -p > out/shots/release-dark.png
adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb shell cat /sdcard/ui.xml > out/ui.xml
adb shell cmd uimode night no
adb logcat -d | grep "FATAL EXCEPTION" > out/release-crash.txt
adb uninstall $P
ls -l app/build/outputs/apk/*/*.apk | tee -a out/speed.txt
grep -q "84.20" out/ui.xml && [ ! -s out/release-crash.txt ] && echo "release ok" | tee -a out/speed.txt
