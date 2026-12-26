#!/usr/bin/env bash
# Takes real screenshots of the app on the CI emulator: for the update pop-up
# (.github/shots.txt) and for checking holds and taps work (.github/holdtests.txt).
#
# One line per run of the app. The first word is the screen to open (see ShotMode);
# after it, steps separated by ';':
#   wait N            seconds
#   tap X Y           X and Y in percent of the screen
#   hold X Y          a long press there
#   taptext TEXT      tap the first thing on screen showing TEXT
#   holdtext TEXT     long-press it
#   seek TEXT         scroll down until TEXT shows, then tap it
#   back              the back button
#   pull              pull down from the top, to refresh
#   scroll            move the page up by half a screen
#   shot              take a picture now (one is always taken at the end)
set -uo pipefail
LIST=${1:-.github/shots.txt}
PKG=com.audiomix.app.dev
APK=$(ls app/build/outputs/apk/dev/debug/*x86_64*.apk | head -n1)
mkdir -p shots
adb install -r "$APK"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
# The emulator's launcher often stalls on first boot and its "isn't responding" box covers the app.
adb shell settings put global hide_error_dialogs 1 </dev/null || true
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher </dev/null >/dev/null 2>&1 || true
dismiss() {
  xy=$(find_text "Wait")
  [ -n "$xy" ] && adb shell input tap $xy </dev/null
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS </dev/null >/dev/null 2>&1 || true
}
SIZE=$(adb shell wm size | tail -n1 | sed 's/.*: //' | tr -d '\r')
W=${SIZE%x*}; H=${SIZE#*x}
n=0
snap() {
  n=$((n + 1))
  adb exec-out screencap -p > shots/raw.png
  if command -v convert >/dev/null; then
    convert shots/raw.png -resize 540x -quality 86 "shots/shot-$n.jpg"
  elif command -v ffmpeg >/dev/null; then
    ffmpeg -loglevel error -y -i shots/raw.png -vf scale=540:-2 -q:v 4 "shots/shot-$n.jpg"
  else
    cp shots/raw.png "shots/shot-$n.png"
  fi
  echo "  picture $n: $1"
}
find_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml shots/ui.xml >/dev/null 2>&1
  python3 - "$1" <<'PY'
import re, sys
t = sys.argv[1].lower()
xml = open('shots/ui.xml', encoding='utf-8').read()
for m in re.finditer(r'<node [^>]*>', xml):
    node = m.group(0)
    text = (re.search(r' text="([^"]*)"', node) or [None, ''])[1] + ' ' + (re.search(r'content-desc="([^"]*)"', node) or [None, ''])[1]
    # "=word" wants the whole label, not a part of one.
    if (text.strip().lower() == t[1:]) if t.startswith('=') else (t in text.lower()):
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node)
        if b:
            x1, y1, x2, y2 = map(int, b.groups())
            print((x1 + x2) // 2, (y1 + y2) // 2)
            break
PY
}
while IFS= read -r -u 3 line; do
  case "$line" in ''|\#*) continue ;; esac
  shot="${line%%;*}"; shot="${shot%% *}"
  echo "== $line"
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/com.music.bitchord.MainActivity" --es amx_shot "$shot" >/dev/null
  sleep 22
  dismiss
  steps="${line#*;}"; [ "$steps" = "$line" ] && steps=""
  IFS=';' read -ra parts <<< "$steps"
  for step in "${parts[@]}"; do
    step="$(echo "$step" | sed 's/^ *//;s/ *$//')"
    [ -z "$step" ] && continue
    cmd="${step%% *}"; arg="${step#* }"
    case "$cmd" in
      wait) sleep "$arg" ;;
      tap|hold)
        x=$(( W * ${arg%% *} / 100 )); y=$(( H * ${arg##* } / 100 ))
        if [ "$cmd" = tap ]; then adb shell input tap "$x" "$y"; else adb shell input swipe "$x" "$y" "$x" "$y" 1300; fi
        sleep 2 ;;
      taptext|holdtext)
        xy=$(find_text "$arg")
        if [ -z "$xy" ]; then echo "  could not find '$arg' on screen"; snap "missing $arg"; continue; fi
        if [ "$cmd" = taptext ]; then adb shell input tap $xy; else adb shell input swipe $xy $xy 1300; fi
        sleep 2 ;;
      seek)
        # Scroll down until the text is on screen, then tap it.
        xy=""
        for i in $(seq 1 18); do
          xy=$(find_text "$arg"); [ -n "$xy" ] && break
          adb shell input swipe $(( W / 2 )) $(( H * 70 / 100 )) $(( W / 2 )) $(( H * 35 / 100 )) 700 </dev/null; sleep 2
        done
        if [ -z "$xy" ]; then echo "  could not find '$arg'"; snap "missing $arg"; continue; fi
        snap "found $arg"; adb shell input tap $xy </dev/null; sleep 2 ;;
      back) adb shell input keyevent 4; sleep 2 ;;
      pull) adb shell input swipe $(( W / 2 )) $(( H * 25 / 100 )) $(( W / 2 )) $(( H * 80 / 100 )) 500; sleep 3 ;;
      scroll) adb shell input swipe $(( W / 2 )) $(( H * 74 / 100 )) $(( W / 2 )) $(( H * 24 / 100 )) 1200; sleep 3 ;;
      shot) snap "$line" ;;
      log)
        # What the player is doing, kept beside the pictures.
        n=$((n + 1))
        {
          echo "== $line"
          adb shell dumpsys media_session </dev/null | grep -A14 "$PKG" | head -40
          echo "-- logcat"
          adb logcat -d -v time </dev/null | grep -iE "AMX|MediaCodec|MediaPlayer|BitChord|ExoPlayer|ExoPlaybackException|PlaybackException|Playback error|AndroidRuntime|$PKG" | tail -n 150
        } > "shots/shot-$n-log.txt"
        adb logcat -c </dev/null || true ;;
    esac
  done
  snap "$line (end)"
done 3< "$LIST"
echo "== crashes"; adb logcat -d -b crash </dev/null | tail -n 60
rm -f shots/raw.png shots/ui.xml
ls -la shots
# Audiomix: a check also has to survive being battered.
if [ "$LIST" = ".github/holdtests.txt" ]; then bash .github/scripts/stress.sh || exit 1; fi
