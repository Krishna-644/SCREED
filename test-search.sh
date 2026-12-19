#!/usr/bin/env bash
# On an emulator image with Chrome: do results open as a sheet over home?  Uses the Google image, because AOSP has no Chrome.
set -x
O=$1; mkdir -p "$O"; A=com.kcs.screed
shot() { sleep "${2:-2}"; adb exec-out screencap -p > "$O/$1.png"; }
adb install -r dist/screed.apk || exit 1
adb shell pm list packages | grep -E "chrome|quicksearch" > "$O/packages.txt"
adb shell "echo '_ --disable-fre --no-default-browser-check --no-first-run' > /data/local/tmp/chrome-command-line"; adb shell am set-debug-app --persistent com.android.chrome
adb shell cmd package set-home-activity $A/.Main; adb shell input keyevent HOME; sleep 8
tapd() { B=$(adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -F "\"$1" | head -1 | grep -oE '\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]' | tr -c '0-9' ' '); [ -z "$B" ] && { echo "MISSING $1" >> "$O/missing.txt"; return; }; set -- $B; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 1.5; }
tapd 'Search Google'; sleep 6; for c in c o n c r e t e SPACE l a m p; do if [ $c = SPACE ]; then adb shell input keyevent SPACE; else adb shell input text $c; fi; sleep .4; done; shot a-typing 4
adb logcat -d | grep -iE "stale|Dropp.*event|not responding" | head -5 > "$O/dropped.txt"
adb shell input keyevent ENTER; shot b-results 10
adb shell dumpsys activity activities | grep -E "ResumedActivity|\* Hist" | head -12 > "$O/stack.txt"
shot c-results 10
adb shell input keyevent BACK; shot d-back 4
adb logcat -d -b crash > "$O/crash.txt"
