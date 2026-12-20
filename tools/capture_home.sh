#!/bin/bash
# Debug build only, Deepix set as live wallpaper: shows each scene on the launcher and screenshots it.
ADB=/c/Users/erhan/AppData/Local/Android/Sdk/platform-tools/adb
OUT="$1"; mkdir -p "$OUT"
for id in alpine space neon forest ocean dunes; do
  $ADB shell am start -n com.maximasoft.deepix/.ui.MainActivity --activity-single-top --es activate scene_$id >/dev/null 2>&1; sleep 8
  $ADB shell input keyevent KEYCODE_HOME; sleep "${DELAY:-6}"
  MSYS_NO_PATHCONV=1 $ADB exec-out screencap -p > "$OUT/home_$id.png"; echo "ok $id"
done
