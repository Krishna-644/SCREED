#!/usr/bin/env bash
# Runs on a booted emulator: installs, makes Screed home, pokes at it, and fails on any crash.
set -x
O=$1; rm -rf "$O"; mkdir -p "$O"; A=com.kcs.screed; N=10
shot() { sleep "${2:-1.5}"; N=$((N+1)); adb exec-out screencap -p > "$O/$N-$1.png"; }
dump() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
tapd() { B=$(dump | grep -F "\"$1" | head -1 | grep -oE '\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]' | tr -c '0-9' ' '); [ -z "$B" ] && { echo "MISSING $1" | tee -a "$O/missing.txt"; return; }; set -- $B; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 1.2; }
top() { adb shell dumpsys activity activities | grep -m1 -E 'ResumedActivity' | sed "s/^/$1 /" >> "$O/opened.txt"; }
back() { adb shell input keyevent BACK; sleep 1; }
home() { adb shell input keyevent HOME; sleep 1.5; }
adb install -r dist/screed.apk || exit 1
adb shell cmd overlay enable com.android.internal.display.cutout.emulation.hole; sleep 4
adb logcat -c
adb shell cmd package set-home-activity $A/.Main
adb shell input keyevent HOME; shot home 6
read -r W H < <(adb shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tr x ' ')
D=$(adb shell wm density | tail -1 | grep -oE '[0-9]+'); X=$((W - 30*D/160))
hold() { adb shell input swipe $((W/5)) $((H*28/100)) $((W/5)) $((H*28/100)) 900; sleep 1.5; }
adb shell input swipe $X $((H*44/100)) $X $((H*56/100)) 4000 & shot rail 2; wait; home
adb shell screenrecord --time-limit 14 /sdcard/r.mp4 & sleep 2; adb shell input swipe $X $((H*52/100)) $X $((H*70/100)) 7000; wait; adb pull /sdcard/r.mp4 "$O/rail.mp4"; home
adb shell dumpsys battery set ac 0; adb shell dumpsys battery set level 15; sleep 2; shot low; adb shell dumpsys battery set ac 1; shot charging 0.6; adb shell dumpsys battery set level 64; adb shell dumpsys battery set ac 0
hold; tapd 'Battery'; shot battery; tapd 'Clean'; home; shot clean; hold; tapd 'Battery'; adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*40/100)) 400; sleep 1; shot battery2; tapd 'Position, By date'; home; shot beside; hold; tapd 'Battery'; adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*40/100)) 400; sleep 1; tapd 'Position, Corner'; home; shot corner; hold; tapd 'Battery'; tapd 'Text only'; home; shot text; hold; tapd 'Battery'; tapd 'Sprout'; adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*40/100)) 400; sleep 1; tapd 'Position, Below date'; home; shot sprout
hold; tapd 'Camera cutout'; shot lens; tapd 'Octopus'; home; shot lensocto; hold; tapd 'Camera cutout'; shot lens2; tapd 'Gears'; adb shell input swipe $((W/2)) $((H*85/100)) $((W/2)) $((H*25/100)) 400; sleep 1; tapd 'Up and down, more'; tapd 'Up and down, more'; shot nudged; tapd 'Reset Line'; shot unnudged; home; shot lensgears
adb shell dumpsys gfxinfo $A reset >/dev/null; adb shell input tap $((W/5)) $((H*28/100)); sleep 6; adb shell dumpsys gfxinfo $A | grep 'Total frames' | sed 's/^/6s of playing: /' >> "$O/opened.txt"
adb shell input tap $((W*15/100)) $((H*125/1000)); sleep 3; top clock; home
dump > "$O/home.xml"; tapd 'Fri'; [ -f "$O/missing.txt" ] && { rm "$O/missing.txt"; tapd "$(date -u +%a)"; }; sleep 2; top date; home
tapd 'Search Google'; sleep 4; for c in c o n c r e t e; do adb shell input text $c; sleep .3; done; adb shell input keyevent SPACE; adb shell input text lamp; sleep 3; shot google; adb shell input keyevent ENTER; sleep 5; top search; shot results; home; tapd 'Search Google'; shot recent; home
adb shell input swipe $((W*75/100)) $((H*30/100)) $((W*20/100)) $((H*30/100)) 250; shot used 2; adb shell input swipe $((W*20/100)) $((H*70/100)) $((W*75/100)) $((H*70/100)) 250; shot used-back 2
adb shell input swipe $((W*30/100)) $((H - 4*D/160 - 52*D/160)) $((W*75/100)) $((H - 4*D/160 - 52*D/160)) 250; sleep 3; top bottomswipe; home
adb shell appops set $A GET_USAGE_STATS allow; adb shell am start -n com.android.settings/.Settings >/dev/null; sleep 3; home; adb shell input swipe $((W*75/100)) $((H*30/100)) $((W*20/100)) $((H*30/100)) 250; shot used-all 2; home
hold; adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*45/100)) 400; sleep 1.5; shot scroll-before; tapd 'Recent apps'; shot recent-page; back; shot scroll-after; home
hold; shot settings
tapd 'Home apps'; shot homeapps; tapd 'Remove Phone'; shot homeapps-removed
R=$(dump | grep -F '"Move Clock' | head -1 | grep -oE '\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]' | tr -c '0-9' ' '); set -- $R; adb shell input draganddrop $((($1+$3)/2)) $((($2+$4)/2)) $((($1+$3)/2)) $((($2+$4)/2-140*D/160)) 1500; shot homeapps-moved
back; tapd 'Themes'; shot themes; tapd 'Monsoon'; home; shot monsoon; hold; tapd 'Themes'; tapd 'Sankranti'; home; shot sankranti
hold; tapd 'Colours'; shot colours; adb shell input swipe $((W*40/100)) $((H*92/100)) $((W*40/100)) $((H*60/100)) 300; shot colours-mix; tapd 'Colour 1'; home; shot wallcolour
hold; tapd 'Background'; tapd 'Phone wallpaper'; shot background; home; shot phonewall
adb push test-photo.jpg /sdcard/Pictures/pic.jpg; adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/pic.jpg; adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null 2>&1; sleep 2
hold; tapd 'Background'; tapd 'Choose a photo'; shot picker 3; dump > "$O/picker.xml"
if grep -q 'Photo taken' "$O/picker.xml"; then tapd 'Photo taken'; else adb shell input tap $((W/4)) $((H*35/100)); fi; sleep 4; shot picked; home; shot photo; hold; tapd 'Colours'; shot photo-colours; home
hold; tapd 'Animation'; shot animation; tapd 'Cat and firefly'; home; shot cat
hold; tapd 'Icons and layout'; shot layout; tapd 'Drawings, App logos'; tapd 'Icon shape, Circle'; adb shell input tap $((W*80/100)) $(($(dump | grep -F '"Space between' | head -1 | grep -oE '\]\[[0-9]+,[0-9]+' | grep -oE '[0-9]+$' | head -1) + 40*D/160)); sleep 2; shot slider; tapd 'Reset Space'; shot slider-reset; tapd 'Home apps sit at the, Middle'; back; adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*45/100)) 400; sleep 1; tapd 'Clock and status bar'; shot clock; tapd 'Style, Stacked'; home; shot stacked
adb shell input swipe $((W/5)) $((H*60/100)) $((W*7/10)) $((H*60/100)) 250; shot app; back
adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*40/100)) 250; sleep 2; adb shell input text c; shot search; back; back; home
adb shell dumpsys gfxinfo $A reset >/dev/null; sleep 14; adb shell dumpsys gfxinfo $A | grep 'Total frames' | sed 's/^/after 14s at rest: /' >> "$O/opened.txt"; adb shell dumpsys gfxinfo $A reset >/dev/null; sleep 5; adb shell dumpsys gfxinfo $A | grep 'Total frames' | sed 's/^/next 5s: /' >> "$O/opened.txt"
adb shell am force-stop $A; adb shell input keyevent HOME; shot cold 5
adb shell dumpsys gfxinfo $A | grep -E "Total frames|Janky|percentile" | head -8 > "$O/frames.txt"
adb logcat -d | grep -E "ActivityTaskManager.*Displayed.*screed" > "$O/start-times.txt"
adb logcat -d -b crash > "$O/crash.txt"; adb logcat -d | grep -A25 "FATAL EXCEPTION" >> "$O/crash.txt"
! grep -q "$A" "$O/crash.txt"
