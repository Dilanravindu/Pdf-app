#!/bin/bash
# Presses thousands of random places in the app people install and keeps the trace of every crash.
mkdir -p out
P=com.asuralabs.pdf
adb install -r -g app/build/outputs/apk/release/app-release.apk
for i in $(seq 1 30); do adb push tools/test-letter.pdf /sdcard/Download/test-letter.pdf && break; sleep 3; done
adb shell content call --method scan_file --uri content://media --arg /sdcard/Download/test-letter.pdf
ID=$(adb shell "content query --uri content://media/external/file --projection _id --where \"_display_name='test-letter.pdf'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
adb shell settings put system accelerometer_rotation 0
adb logcat -G 8M; adb logcat -c
: > out/crashes.txt
for seed in 11 22 33 44; do
  # A document first, so the random touches also reach the page, sign, hide and send screens.
  adb shell cmd statusbar collapse
  adb shell am start -a android.intent.action.VIEW -t application/pdf -d content://media/external/file/$ID -n $P/.HomeActivity --grant-read-uri-permission >/dev/null
  sleep 9
  timeout 150 adb shell monkey -p $P -s $seed --throttle 25 --pct-touch 58 --pct-motion 14 --pct-pinchzoom 12 --pct-rotation 2 --pct-nav 0 --pct-majornav 6 --pct-syskeys 0 --pct-trackball 0 --pct-appswitch 3 --pct-anyevent 5 \
    --ignore-crashes --ignore-timeouts --ignore-security-exceptions 3500 2>&1 | tail -4 >> out/monkey-log.txt
  adb shell am force-stop $P
done
adb logcat -d -b crash -v brief | cut -c1-260 > out/crashes.txt
# Which screens were reached, so an empty list of crashes means something.
adb logcat -d -b events -v brief | grep -oE "wm_(set_)?resumed?_activity.*pdf/[A-Za-z.]+" | grep -oE '[A-Za-z]+Activity$' | sort | uniq -c > out/monkey-screens.txt
adb logcat -d -b events -v brief | grep -E "am_anr" | cut -c1-260 >> out/crashes.txt
echo "crashes: $(grep -c 'FATAL EXCEPTION\|Fatal signal' out/crashes.txt), hangs: $(grep -c am_anr out/crashes.txt)" | tee out/monkey.txt
adb uninstall $P
