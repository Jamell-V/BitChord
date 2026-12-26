#!/usr/bin/env bash
# Audiomix: batters the app on the CI emulator and fails the check if it ever crashes.
set -uo pipefail
PKG=com.audiomix.app.dev
SIZE=$(adb shell wm size | tail -n1 | sed 's/.*: //' | tr -d '\r')
W=${SIZE%x*}; H=${SIZE#*x}
at() { echo "$(( W * $1 / 100 )) $(( H * $2 / 100 ))"; }
tapat() { adb shell input tap $(at $1 $2) </dev/null; sleep 2; }
hold() { p=$(at $1 $2); adb shell input swipe $p $p 1300 </dev/null; sleep 3; }
swipe() { adb shell input swipe $(at $1 $2) $(at $3 $4) ${5:-300} </dev/null; sleep 1; }
back() { adb shell input keyevent 4 </dev/null; sleep 2; }
open() {
  adb shell am force-stop "$PKG" </dev/null
  adb shell am start -W -n "$PKG/com.music.bitchord.MainActivity" --es amx_shot home </dev/null >/dev/null
  sleep 25
}
crashed() {
  adb logcat -d -b crash </dev/null | grep -A40 "Process: $PKG" | head -80 > crash.txt
  [ -s crash.txt ]
}
check() {
  if crashed; then echo "::error::Audiomix crashed during: $1"; cat crash.txt; exit 1; fi
  echo "  ok: $1"
}
adb logcat -c </dev/null || true
open; check "opening"
for i in 1 2 3 4 5 6; do swipe 50 80 50 20; done; check "scrolling Home down"
for i in 1 2 3 4 5 6; do swipe 50 30 50 85 150; done; check "scrolling Home up"
hold 25 16; check "long press on a tile"; back
hold 30 45; swipe 50 70 50 30; back; check "long press on a card"
open
# The bottom bar, tab by tab, with a scroll and a long press on each.
for x in 12 37 62 87; do
  tapat $x 95; sleep 4; swipe 50 70 50 30; swipe 50 70 50 30; hold 40 50; back; swipe 50 30 50 75; check "tab at $x%"
done
open
# Play something, open the player and its menus.
tapat 75 16; sleep 8; check "playing"
tapat 40 88; sleep 3; check "opening the player"
tapat 92 7; sleep 2; back; tapat 92 62; sleep 2; back; swipe 50 40 50 90; check "player menus"
# Random taps and swipes, three different runs.
for seed in 11 222 3333; do
  open
  adb shell monkey -p "$PKG" -s $seed --throttle 120 --pct-syskeys 0 --pct-appswitch 3 --pct-anyevent 0 --pct-touch 55 --pct-motion 30 --pct-trackball 0 --pct-nav 0 --pct-majornav 6 1500 </dev/null > monkey.txt 2>&1
  grep -A30 "// CRASH: $PKG" monkey.txt | head -60
  check "random taps (run $seed)"
done
echo "No crashes."
