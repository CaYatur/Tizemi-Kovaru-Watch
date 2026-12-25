#!/usr/bin/env bash
# Installs the APK on the running emulator and checks the app end to end.
# Usage: smoke-test.sh <apk> <phone|watch>
set -u
APK=$1
KIND=$2
PKG=com.cayadev.tizemikovaru
SVC=$PKG/$PKG.PetAccessibilityService
OUT=smoke
FAILED=0
mkdir -p "$OUT"
export PATH="$ANDROID_HOME/platform-tools:$PATH"

# no single adb call may hang the whole check
adb() { timeout 60 "$ANDROID_HOME/platform-tools/adb" "$@"; }

pass() { echo "::notice title=$KIND::OK   $1"; }
fail() { echo "::error title=$KIND::FAIL $1"; FAILED=1; }
check() { if [ "$2" = "$3" ]; then pass "$1 ($3)"; else fail "$1: expected $2, got $3"; diag; fi; }
# what the app and the system think, printed next to a failed check
diag() {
  echo "::group::state after the failure"
  adb shell settings get secure enabled_accessibility_services
  adb shell run-as $PKG sh -c "'grep -E \"pet_enabled|character|seq|cmd_\" shared_prefs/*.xml'"
  adb shell dumpsys window windows | grep -E "Window #.*(TizemiKovaru overlay|cayadev)|mCurrentFocus|mFocusedApp" | head -12
  adb shell dumpsys window | grep -E "mCurrentFocus|mFocusedApp" | head -4
  adb shell dumpsys power | grep -E "mWakefulness=" | head -2
  adb logcat -d -v time | grep -E "TizemiKovaru|PetSwitch|AndroidRuntime|cayadev" | tail -25 | cut -c1-230
  echo "::endgroup::"
}
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }

boot() {
  for _ in $(seq 1 10); do adb wait-for-device && break; done
  for _ in $(seq 1 150); do
    [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break
    sleep 3
  done
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] || { fail "emulator did not boot"; exit 1; }
  sleep 25
  adb shell svc power stayon true
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard
  sleep 2
}

# number of overlay windows the window manager knows about
windows() { adb shell dumpsys window windows | grep -c "Window #.*TizemiKovaru overlay" ; }
# number of overlay windows that are actually on screen
shown() { adb shell dumpsys window windows | awk '/Window #/{m=/TizemiKovaru overlay/} m&&/isOnScreen=true/{a=1} m&&/isVisible=true/{n++} END{print n+0}'; }
sensors() { adb shell dumpsys sensorservice | sed -n '/active connections/,$p' | grep -c "$PKG" ; }
# prints the texts on screen with their position, so a clipped or missing label shows up in the log
texts() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/ui.xml > "$OUT/$1.xml"
  echo "--- texts: $1"
  grep -o 'text="[^"]\+"[^>]*' "$OUT/$1.xml" | sed -E 's/text="([^"]*)".*bounds="([^"]*)".*/\2 \1/'
}
# is this one window (pet, partner, clock, effects, ...) on screen?
visible() { adb shell dumpsys window windows | awk -v n="TizemiKovaru overlay $1" '/Window #/{m=index($0,n)>0} m&&/isVisible=true/{f=1} END{print f?"yes":"no"}'; }
# taps the first element with exactly this text
tap() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local b
  b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -m1 "text=\"$1" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
  [ -z "$b" ] && { fail "no element called $1 on screen"; return; }
  set -- $b
  adb shell input tap $((($1 + $3) / 2)) $((($2 + $4) / 2))
}
# scrolls down until the text is on screen, then taps it
find_tap() {
  local i
  for i in $(seq 1 22); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    if adb shell cat /sdcard/ui.xml | grep -q "text=\"$1"; then sleep 1; tap "$1"; return; fi
    adb shell input swipe $((W / 2)) $((H * 7 / 10)) $((W / 2)) $((H * 40 / 100)) 500; sleep 1
  done
  fail "no element called $1 after scrolling"
}
# taps the element with this description (buttons without words)
tap_desc() {
  local i b name=$1
  for i in 1 2 3 4 5 6 7 8; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -m1 "content-desc=\"$name\"" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
    if [ -n "$b" ]; then
      set -- $b
      # on a round screen keep away from the edge first
      if [ $((($2 + $4) / 2)) -lt $((H * 80 / 100)) ]; then adb shell input tap $((($1 + $3) / 2)) $((($2 + $4) / 2)); sleep 1; return; fi
      adb shell input swipe $((W / 2)) $((H * 6 / 10)) $((W / 2)) $((H * 4 / 10)) 500; sleep 2; continue
    fi
    adb shell input swipe $((W / 2)) $((H * 7 / 10)) $((W / 2)) $((H * 45 / 100)) 500; sleep 2
  done
  fail "no button called $name"
}
# left, top, right and bottom of one of our windows
frame() { adb shell dumpsys window windows | awk -v n="TizemiKovaru overlay $1}" '/Window #/{m=index($0,n)>0} m' | grep -oE "[^a-z]frame=\[-?[0-9]+,-?[0-9]+\]\[-?[0-9]+,-?[0-9]+\]" | head -1 | grep -oE -- "-?[0-9]+" | tr '\n' ' '; }
pref() { adb shell run-as $PKG cat shared_prefs/stage_prefs.xml | grep -o "name=\"$1\" value=\"[^\"]*\"" | sed -E 's/.*value="([^"]*)"/\1/'; }
# the emulators are slow: gives a window up to 20 s to appear
wait_visible() { local i; for i in 1 2 3 4 5 6 7 8 9 10; do [ "$(visible "$1")" = yes ] && break; sleep 2; done; sleep 1; }
alive() { adb shell pidof $PKG >/dev/null && echo yes || echo no; }
# switches like a shortcut does and waits until the app has counted the switch; the emulators can be slow
toggle() {
  local before i; before=$(pref pet_enabled_seq)
  adb shell am start -n $PKG/.ToggleActivity -a "$PKG.action.$1" >/dev/null
  for i in 1 2 3 4 5 6 7 8; do sleep 2; [ "$(pref pet_enabled_seq)" != "$before" ] && break; done
  sleep 3
}
# opens the settings and waits until they are really on screen
settings() {
  local i
  adb shell am start -n $PKG/.MainActivity >/dev/null
  for i in 1 2 3 4 5 6 7 8; do
    sleep 2; adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb shell cat /sdcard/ui.xml | grep -q "text=\"Tizemi &amp; Kovaru" && return
  done
}
# HOME on a watch jumps between the watch face and the app list, so make sure to end on the watch face
home() {
  adb shell input keyevent KEYCODE_HOME; sleep 4
  [ "$KIND" = watch ] || return
  adb shell uiautomator dump /sdcard/home.xml >/dev/null 2>&1
  if adb shell cat /sdcard/home.xml | grep -q 'text="Apps"'; then adb shell input keyevent KEYCODE_HOME; sleep 4; fi
}
bool() { [ "$1" -gt 0 ] && echo yes || echo no; }

boot
read -r W H < <(adb shell wm size | tail -1 | grep -o '[0-9]*x[0-9]*' | tr 'x' ' ')
adb logcat -c
adb install -r -g "$APK" || { fail "install"; exit 1; }
adb shell am start -n $PKG/.SheetActivity
for i in $(seq 1 60); do sleep 5; r=$(adb shell run-as $PKG cat files/sheets.txt 2>/dev/null); [ -n "$r" ] && break; done
echo "sheets: $r"
for f in $(adb shell run-as $PKG ls files | tr -d '\r' | grep png); do adb exec-out run-as $PKG cat files/$f > $OUT/$f; done
adb logcat -d | grep -E "SHEET|TizemiKovaru|AndroidRuntime" | cut -c1-300 | tail -40
scene() {
  local name=$1; shift
  { echo "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>"
    for kv in "$@"; do case "$kv" in int:*) kv=${kv#int:}; echo "<int name=\"${kv%%=*}\" value=\"${kv#*=}\" />"; continue;; esac; echo "<string name=\"${kv%%=*}\">${kv#*=}</string>"; done
    echo '<boolean name="speech_bubbles_enabled" value="true" /></map>'; } > scene.xml
  adb shell am force-stop $PKG
  adb push scene.xml /data/local/tmp/scene.xml >/dev/null
  adb shell chmod 644 /data/local/tmp/scene.xml
  adb shell run-as $PKG cp /data/local/tmp/scene.xml shared_prefs/stage_prefs.xml
  adb shell settings put secure enabled_accessibility_services $SVC
  adb shell settings put secure accessibility_enabled 1
  sleep 4
  home
  shot "scene-$name-1"; sleep 4; shot "scene-$name-2"
}
measure() {
  adb shell dumpsys gfxinfo $PKG reset >/dev/null; sleep 10
  { echo "== $1"; adb shell dumpsys gfxinfo $PKG | grep -E "Total frames|Janky frames:|percentile" | head -5
  adb shell dumpsys meminfo $PKG | grep -E "TOTAL PSS|Graphics:|Native Heap:|Java Heap:"
  adb shell top -b -n 1 -d 5 | grep "$PKG" | head -2; } | tee -a "$OUT/measure.txt"
}
if [ "$KIND" = phone ]; then BIG=130; else BIG=75; fi
scene 2d character=duo; measure 2d
scene mini character=duo body=3d_mini; measure mini
scene model character=duo body=3d_model outfit=gece; measure model
scene big-mini character=tizemi body=3d_mini int:pet_percent=$BIG effect_mode=accessory; measure big-mini
scene big-model character=kovaru body=3d_model int:pet_percent=$BIG effect_mode=crown outfit=altin; measure big-model
settings; for i in 1 2 3; do adb shell input swipe $((W / 2)) $((H * 75 / 100)) $((W / 2)) $((H * 45 / 100)) 700; sleep 2; shot settings-$i; done
find_tap "Drawing Style"; sleep 2; shot body-names; find_tap "2D drawing"; sleep 2; home; shot back-to-2d
adb logcat -d > "$OUT/logcat.txt"
grep -E "TizemiKovaru|SHEET|AndroidRuntime" "$OUT/logcat.txt" | cut -c1-260 | tail -60
if grep -A3 "FATAL EXCEPTION" "$OUT/logcat.txt" | grep -q "$PKG"; then fail crash; fi
exit $FAILED
