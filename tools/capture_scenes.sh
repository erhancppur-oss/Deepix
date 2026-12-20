#!/bin/bash
# Debug build only: opens each built-in scene in the editor and screenshots it (store art helper).
ADB=/c/Users/erhan/AppData/Local/Android/Sdk/platform-tools/adb
OUT="$1"; mkdir -p "$OUT"
i=0
for id in alpine space neon forest ocean dunes; do
  $ADB shell am force-stop com.maximasoft.deepix
  $ADB shell am start -n com.maximasoft.deepix/.ui.MainActivity --activity-single-top --es open scene_$id >/dev/null; sleep "${DELAY:-7}"
  MSYS_NO_PATHCONV=1 $ADB exec-out screencap -p > "$OUT/ed_$i.png"; echo "ok $id"
  i=$((i+1))
done
