#!/usr/bin/env bash
# Takes real screenshots of the app on the CI emulator, for the update pop-up.
# Which screens: .github/shots.txt, one per line, changed to match each update.
set -euo pipefail
PKG=com.audiomix.app.dev
APK=$(ls app/build/outputs/apk/dev/debug/*x86_64*.apk | head -n1)
mkdir -p shots
adb install -r "$APK"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
i=0
for shot in $(grep -vE '^[[:space:]]*(#|$)' .github/shots.txt); do
  i=$((i + 1))
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/com.music.bitchord.MainActivity" --es amx_shot "$shot"
  sleep 25
  adb exec-out screencap -p > shots/raw.png
  if command -v convert >/dev/null; then
    convert shots/raw.png -resize 540x -quality 86 "shots/shot-$i.jpg"
  elif command -v ffmpeg >/dev/null; then
    ffmpeg -loglevel error -y -i shots/raw.png -vf scale=540:-2 -q:v 4 "shots/shot-$i.jpg"
  else
    python3 -c 'import sys;from PIL import Image;im=Image.open(sys.argv[1]).convert("RGB");im.thumbnail((540,9999));im.save(sys.argv[2],quality=86)' shots/raw.png "shots/shot-$i.jpg"
  fi
done
rm -f shots/raw.png
ls -la shots
