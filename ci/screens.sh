#!/usr/bin/env bash
# Runs inside the Android emulator (reactivecircus/android-emulator-runner).
# Installs the built APK, opens every v0.1 screen and captures it.
set -euo pipefail
P=com.fathyoman.tajweed
S="$GITHUB_WORKSPACE/shots"
mkdir -p "$S"
adb wait-for-device
adb shell 'while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 2; done'
adb install -r "$GITHUB_WORKSPACE/apk/tajweed.apk"
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "$S/$1.png"; echo "shot $1"; }
open() { adb shell am start -W -n "$P/$1" ${2:-} >/dev/null || echo "warn: could not open $1"; }

adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0

open .MainActivity
shot 01-home 6
open .ChaptersActivity
shot 02-index 4
open .HukmActivity --es rule noon_ikhfa
shot 03-hukm 4
open .LessonActivity --es rule noon_ikhfa
shot 04-lesson 4
open .ReaderActivity --ei surah 1
shot 05-reader 5
open .PlayerActivity
shot 06-player 5
open .SettingsActivity
shot 07-settings 4
adb shell cmd uimode night yes
open .MainActivity
shot 08-home-dark 6
adb shell cmd uimode night no

adb logcat -d > "$S/logcat.txt" || true
if adb shell pm list packages | grep -q "$P"; then echo "installed ok"; else echo "NOT INSTALLED"; exit 1; fi
grep -c "FATAL EXCEPTION" "$S/logcat.txt" && { echo "crash in logcat"; exit 1; } || echo "no crashes"
