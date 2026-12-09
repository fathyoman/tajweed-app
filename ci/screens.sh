#!/usr/bin/env bash
# Runs inside the Android emulator (reactivecircus/android-emulator-runner).
# Installs the built APK, opens every v0.1 screen and captures it.
# Every screen is a cold start (force-stop first) so the shot really is that
# screen, and the run fails if two shots come out identical.
set -euo pipefail
P=com.fathyoman.tajweed
S="$GITHUB_WORKSPACE/shots"
mkdir -p "$S"
adb wait-for-device
adb shell 'while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 2; done'
adb install -r "$GITHUB_WORKSPACE/apk/tajweed.apk"

shot() {
  sleep "${2:-3}"
  adb exec-out screencap -p > "$S/$1.png"
  echo "shot $1 $(sha256sum "$S/$1.png" | cut -c1-12)"
}
open() {
  act="$1"; shift
  adb shell am force-stop "$P" >/dev/null 2>&1 || true
  sleep 3
  adb shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
  adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
  for try in 1 2 3; do
    out=$(adb shell am start -W -n "$P/$act" "$@" 2>&1 || true)
    case "$out" in *"Status: ok"*) break ;; esac
    echo "retry $try for $act: $(printf '%s' "$out" | tr '\n' ' ' | cut -c1-140)"
    sleep 3
  done
  sleep 3
  resumed=$(adb shell dumpsys activity activities 2>/dev/null | grep -m1 -E "mResumedActivity|topResumedActivity" || true)
  case "$resumed" in
    *"$P/$act"*) echo "on screen: $act" ;;
    *) echo "NOT ON SCREEN: $act -> $resumed"; echo "fail:$act" >> "$S/noton.txt" ;;
  esac
}

adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0

open .MainActivity
shot 01-home 6
open .ChaptersActivity
shot 02-index 5
open .HukmActivity --es rule noon_ikhfa
shot 03-hukm 5
open .LessonActivity --es rule noon_ikhfa
shot 04-lesson 5
open .ReaderActivity --ei surah 1 --es colorMode off
shot 05-reader 6
open .ReaderActivity --ei surah 2 --es colorMode off
shot 09-reader-baqarah 8
open .ReaderActivity --ei surah 1 --es colorMode all
shot 10-reader-color-all 7
open .ReaderActivity --ei surah 1 --es colorMode lam_jalalah_tarqeeq
shot 11-reader-color-one 7
open .MakharijActivity
shot 12-makharij 6
open .ProgressActivity
shot 13-quiz 6
open .ProgressActivity --ez demoAnswer true
shot 14-quiz-answered 6
open .PlayerActivity
shot 06-player 6
open .SettingsActivity
shot 07-settings 5
adb shell cmd uimode night yes
open .MainActivity
shot 08-home-dark 6
adb shell cmd uimode night no

adb logcat -d > "$S/logcat.txt" || true
if adb shell pm list packages | grep -q "$P"; then echo "installed ok"; else echo "NOT INSTALLED"; exit 1; fi
echo "== native / crash buffer"
adb logcat -d -b crash 2>/dev/null | tail -40 || true
echo "== fatal signals"
grep -E "Fatal signal|tombstone|libc  *:|DEBUG   :" "$S/logcat.txt" | tail -20 || true
echo "== crash detail"
grep -B2 -A14 "FATAL EXCEPTION" "$S/logcat.txt" || echo "no FATAL EXCEPTION in logcat"
echo "== app log tail"
grep -E "com\\.fathyoman\\.tajweed" "$S/logcat.txt" | tail -30 || true

echo "== shot fingerprints"
sha256sum "$S"/*.png
if [ -f "$S/noton.txt" ]; then echo "FAIL: these screens never reached the foreground:"; cat "$S/noton.txt"; exit 1; fi
dups=$(sha256sum "$S"/*.png | awk '{print $1}' | sort | uniq -d | wc -l)
if [ "$dups" != "0" ]; then
  echo "FAIL: $dups pair(s) of screenshots are identical — a screen did not open"
  exit 1
fi
echo "all shots are distinct"
