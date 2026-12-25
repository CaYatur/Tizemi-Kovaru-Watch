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
adb shell settings put secure enabled_accessibility_services $SVC
adb shell settings put secure accessibility_enabled 1
sleep 6
home
wait_visible pet
shot 01-on
check "both characters are on screen" "yes yes" "$(visible pet) $(visible partner)"
check "the characters show after the service is enabled" yes "$(bool "$(shown)")"

toggle HIDE
home
shot 02-off
check "no overlay window is left while off" 0 "$(windows)"
check "no sensor is in use while off" 0 "$(sensors)"
check "service stays alive while off" yes "$(alive)"
adb shell dumpsys accessibility | grep -i -A12 "tizemikovaru" > "$OUT/accessibility-off.txt"

adb shell input keyevent KEYCODE_SLEEP; sleep 3
adb shell input keyevent KEYCODE_WAKEUP; sleep 4
adb shell wm dismiss-keyguard; sleep 3
check "still off after the screen wakes" 0 "$(windows)"

# like the system does when memory runs low; Android then starts the service again by itself
adb shell run-as $PKG kill -9 "$(adb shell pidof $PKG | tr -d '\r')"
sleep 12
home
check "service comes back after the app was killed" yes "$(alive)"
check "still off after the app was killed" 0 "$(windows)"

toggle SHOW
home
shot 03-on-again
check "the characters are back without visiting the settings" yes "$(bool "$(shown)")"

for _ in 1 2 3 4 5 6; do toggle TOGGLE; done
home
check "six quick toggles end where they started" yes "$(bool "$(shown)")"

settings
shot 04-settings
texts settings-top
adb shell cmd locale set-app-locales $PKG --locales tr-TR 2>/dev/null; sleep 4
texts settings-turkish
adb shell cmd locale set-app-locales $PKG --locales en-US 2>/dev/null; sleep 3
adb shell input keyevent KEYCODE_BACK; sleep 2

if [ "$KIND" = watch ]; then
  adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER > "$OUT/launchers.txt"
  check "app list has the on/off entry" yes "$(bool "$(grep -c "$PKG/.ToggleLauncher" "$OUT/launchers.txt")")"
  adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE --es operation add-tile \
    --ecn component $PKG/.PetTileService > "$OUT/tile.txt"
  sleep 5
  adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SYSUI --es operation show-tile --ei index 0 >> "$OUT/tile.txt"
  sleep 8
  shot 05-tile
  texts tile
  cat "$OUT/tile.txt"
else
  adb shell cmd statusbar add-tile $PKG/.PetQuickSettingsTile; sleep 3
  adb shell cmd statusbar click-tile $PKG/.PetQuickSettingsTile; sleep 5
  check "Quick Settings tile switches the characters off" 0 "$(windows)"
  adb shell cmd statusbar expand-settings; sleep 4
  shot 05-quick-settings
  texts quick-settings | grep -i tizemi
  adb shell cmd statusbar collapse; sleep 2
  adb shell cmd statusbar click-tile $PKG/.PetQuickSettingsTile; sleep 5
  check "Quick Settings tile switches the characters on" yes "$(bool "$(windows)")"
fi

# play from the settings screen like a user does
for game in "Toy Rain" "Hide and Seek" "Hoop Throw" "Tap to the Beat"; do
  settings
  find_tap "Games"; sleep 2
  find_tap "$game"
  # the settings close by themselves; HOME would open the app list on a watch and end the game
  wait_visible effects
  check "$game is on screen" yes "$(visible effects)"
  shot "game-$(echo "$game" | tr ' ' '-')"
done
settings
adb shell input keyevent KEYCODE_BACK; sleep 2

# choose characters and an outfit like a user does; the clock and the screen take over their colours
for who in Kovaru Tizemi Both; do
  settings
  find_tap "$who\""; sleep 3 # the quote ends the match: the title starts with a name too
  shot "settings-$who"
  home
  if [ "$who" = Both ]; then want=yes; else want=no; fi
  check "partner window with $who" $want "$(visible partner)"
  shot "home-$who"
done

# scenes: write the settings directly (debug build), then look
scene() {
  local name=$1; shift
  { echo "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>"
    for kv in "$@"; do case "$kv" in bool:*) kv=${kv#bool:}; echo "<boolean name=\"${kv%%=*}\" value=\"${kv#*=}\" />"; continue;; int:*) kv=${kv#int:}; echo "<int name=\"${kv%%=*}\" value=\"${kv#*=}\" />"; continue;; esac; echo "<string name=\"${kv%%=*}\">${kv#*=}</string>"; done
    echo '<boolean name="speech_bubbles_enabled" value="true" /></map>'; } > scene.xml
  # off first: the system would restart the service with the old settings before the new ones are there
  adb shell settings delete secure enabled_accessibility_services >/dev/null; sleep 1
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
scene kovaru-pass character=kovaru clock_design=stage_pass effect_mode=accessory
scene tizemi-neon character=tizemi clock_design=neon_glow effect_mode=crown outfit=neon
scene duo-night character=duo lead_character=tizemi clock_design=sticker outfit=gece effect_mode=stars
scene duo-gold character=duo lead_character=kovaru clock_design=retro_lcd outfit=altin effect_mode=confetti
for i in 1 2 3 4 5 6; do
  [ $i = 1 ] && settings
  shot settings-kovaru-scroll$i
  adb shell input swipe $((W / 2)) $((H * 75 / 100)) $((W / 2)) $((H * 25 / 100)) 700; sleep 2
done
adb shell input keyevent KEYCODE_BACK; sleep 2

# ---- as big as possible
if [ "$KIND" = phone ]; then SOLO=150; DUO=100; else SOLO=75; DUO=55; fi
short=$((W < H ? W : H))
wide() { set -- $(frame "$1"); echo $(( ${3:-0} - ${1:-0} )); }
scene big-solo character=kovaru int:pet_percent=$SOLO effect_mode=accessory
size=$(wide pet); echo "pet window $size of $short, touch window $(frame 'pet touch')"
check "one character at $SOLO%" yes "$(bool $((size > short * SOLO * 115 / 10000 ? 1 : 0)))"
check "touches are blocked only over the figure" yes "$(bool $(( $(wide 'pet touch') > 0 && $(wide 'pet touch') < size * 3 / 4 ? 1 : 0)))"
check "the clock is on screen in front" yes "$(visible clock)"
set -- $(frame 'pet touch'); x=$((($1 + $3) / 2)); y=$(($2 + ($4 - $2) / 4))
before=$(frame pet)
adb shell input tap $x $y; sleep 1; shot big-tapped; sleep 2
adb shell input swipe $x $y $((W * 3 / 10)) $((H * 35 / 100)) 900; sleep 1; shot big-dragged
echo "dragged from $before to $(frame pet)"
adb shell input swipe $((W / 2)) $((H / 2)) $((W / 10)) $((H / 5)) 120; sleep 1; shot big-thrown; sleep 3
settings; shot big-settings
find_tap "Size"; sleep 2; shot size-names; texts size-names
find_tap "Huge"; sleep 2; shot size-huge
check "a named size replaces the slider" 0 "$(pref pet_percent)"
tap_desc Bigger; bigger=$(pref pet_percent)
tap_desc Smaller; tap_desc Smaller; smaller=$(pref pet_percent)
shot size-slider
check "the buttons change the size ($bigger, $smaller)" yes "$(bool $((bigger > smaller && smaller > 20 ? 1 : 0)))"
home
scene big-duo character=duo lead_character=tizemi int:pet_percent=$DUO clock_design=neon_glow
check "both at $DUO%" "yes yes" "$(visible pet) $(visible partner)"
echo "pet $(frame pet) partner $(frame partner)"
adb shell dumpsys gfxinfo $PKG reset >/dev/null; sleep 10
adb shell dumpsys gfxinfo $PKG | grep -E "Total frames|Janky frames:|percentile" | head -6 | tee "$OUT/frames.txt"
adb shell dumpsys meminfo $PKG | grep -E "TOTAL PSS|Graphics:|Native Heap:|Java Heap:" | tee "$OUT/memory.txt"
adb shell top -b -n 1 -d 5 | grep "$PKG" | head -2
settings; find_tap "Games"; sleep 2; find_tap "Toy Rain"; wait_visible effects; sleep 3; shot big-game
check "a game makes them smaller" yes "$(bool $(( $(wide pet) < short * 65 / 100 ? 1 : 0)))"
settings
adb shell input keyevent KEYCODE_BACK; sleep 2
if [ "$KIND" = phone ]; then
  scene big-turned character=duo int:pet_percent=$DUO
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation 1; sleep 6; shot big-landscape
  adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 5; shot big-landscape-app
  echo "landscape pet $(frame pet) partner $(frame partner)"
  adb shell settings put system user_rotation 0; sleep 6; home; shot big-upright-again
  check "still there after turning the phone" "yes yes" "$(visible pet) $(visible partner)"
fi
# ---- 3D: live on a phone, filmed once on a watch and then played from its cache
adb logcat -c
drawn3d() { local i; for i in $(seq 1 30); do adb logcat -d | grep -qE "TizemiKovaru: 3D( film of|:)" && break; sleep 3; done
  [ -z "$(adb logcat -d | grep 'TizemiKovaru: 3D is off')" ] && adb logcat -d | grep -qE "TizemiKovaru: 3D( film of|:)" && echo yes || echo no; }
scene 3d-mini character=duo body=3d_mini
check "3D with small bodies" yes "$(drawn3d)"
sleep 8; home; shot scene-3d-mini-3
settings
find_tap "Drawing Style"; sleep 2; shot body-names; texts body-names
find_tap "3D model"; sleep 3; shot body-model
check "the 3D model is chosen in the settings" 3d_model "$(adb shell run-as $PKG cat shared_prefs/stage_prefs.xml | grep -oP '"body">\K[^<]+')"
home
scene 3d-model character=duo body=3d_model outfit=gece
sleep 15; shot scene-3d-model-3
adb shell dumpsys gfxinfo $PKG reset >/dev/null; sleep 10
adb shell dumpsys gfxinfo $PKG | grep -E "Total frames|percentile" | head -4 | tee "$OUT/frames-3d.txt"
adb shell dumpsys meminfo $PKG | grep -E "TOTAL PSS" | tee "$OUT/memory-3d.txt"
if [ "$KIND" = watch ]; then
  scene 3d-jacket character=tizemi body=3d_model int:pet_percent=75 effect_mode=off bool:show_clock=false
  sleep 40; settings; find_tap "Dance"; sleep 1; home; sleep 1
  adb emu screenrecord start --time-limit 20 "$PWD/$OUT/jacket.webm"; sleep 24; adb emu screenrecord stop; sleep 3; shot 3d-jacket; ls -la "$OUT/jacket.webm"
fi
scene 3d-big character=kovaru body=3d_model int:pet_percent=$SOLO effect_mode=crown
sleep 15; shot scene-3d-big-3
toggle HIDE
before=$(adb logcat -d | grep -c "TizemiKovaru: 3D"); sleep 5
check "no 3D work while off" "$before" "$(adb logcat -d | grep -c 'TizemiKovaru: 3D')"
toggle SHOW
adb logcat -d | grep "TizemiKovaru: 3D" | cut -c1-200
scene duo-default character=duo

toggle HIDE
adb reboot
sleep 20
boot
sleep 10
home
shot 06-off-after-reboot
check "still off after a reboot" 0 "$(windows)"
check "service is running after the reboot" yes "$(alive)"
toggle SHOW
home
shot 07-on-after-reboot
check "can be switched on after a reboot" yes "$(bool "$(shown)")"

adb logcat -d > "$OUT/logcat.txt"
if grep -A3 "FATAL EXCEPTION" "$OUT/logcat.txt" | grep -q "$PKG"; then
  fail "crash: $(grep -A6 'FATAL EXCEPTION' "$OUT/logcat.txt" | grep -A4 "$PKG" | cut -c1-160 | tr '\n' ' ')"
else
  pass "no crash"
fi
echo "--- app warnings"
grep -E "TizemiKovaru|PetSwitch|PetNotif|PetMedia" "$OUT/logcat.txt" | grep -E " [WE] " | cut -c20-220 | sort | uniq -c | head -20 | tee "$OUT/warnings.txt"
exit $FAILED
