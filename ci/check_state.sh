#!/usr/bin/env bash
# اختبار الثبات: غيّر القيمة من الواجهة، اقفل التطبيق، افتحه تاني، واقرأ القيمة.
# بيتشغل على المحاكي بعد تثبيت الـAPK. بيفشل لو القيمة ما اتحفظتش.
#
#   bash ci/check_state.sh
set -uo pipefail
P=com.fathyoman.tajweed
UI=/tmp/ui.xml
fail=0

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/ui.xml 2>/dev/null > "$UI"
  cat "$UI"
}

# يطبع "x y" لمركز أول عنصر نصه فيه النص المطلوب
center_of() {
  python3 "$(dirname "$0")/ui_center.py" "$UI" "$1"
}

open_screen() {
  adb shell am force-stop "$P" >/dev/null 2>&1
  sleep 2
  adb shell am start -W -n "$P/$1" >/dev/null 2>&1
  sleep 4
}

check() { # $1=اسم الفحص $2=نص لازم يظهر
  local name="$1" want="$2" xml
  xml=$(dump)
  if printf '%s' "$xml" | grep -qF "$want"; then
    echo "PASS $name — لقيت: $want"
  else
    echo "FAIL $name — مش لاقي: $want"
    echo "--- آخر شجرة واجهة (أول 600 حرف) ---"
    printf '%s' "$xml" | head -c 600
    echo
    fail=1
  fi
}

echo "== ١) الوضع الليلي: غيّره واقفل وافتح واقرأ"
open_screen .SettingsActivity
dump >/dev/null
xy=$(center_of "غامق")
if [ -z "$xy" ]; then
  echo "FAIL theme — مفيش زرار «غامق» على الشاشة"
  fail=1
else
  echo "tap غامق at $xy"
  adb shell input tap $xy >/dev/null 2>&1
  sleep 3
  open_screen .SettingsActivity
  check "theme-persist" "الوضع الحالي: غامق"
  dump >/dev/null
  xy2=$(center_of "حسب النظام")
  [ -n "$xy2" ] && { adb shell input tap $xy2 >/dev/null 2>&1; sleep 2; }
fi

echo "== ٢) مؤقت الاختبار: شغّله واقفل وافتح واقرأ"
open_screen .ExamActivity
dump >/dev/null
xy=$(center_of "مؤقت 15 دقيقة")
if [ -z "$xy" ]; then
  echo "FAIL timer — مفيش شريحة المؤقت"
  fail=1
else
  echo "tap timer at $xy"
  adb shell input tap $xy >/dev/null 2>&1
  sleep 2
  open_screen .ExamActivity
  check "timer-persist" "✓ مؤقت 15 دقيقة"
  dump >/dev/null
  xy2=$(center_of "✓ مؤقت 15 دقيقة")
  [ -n "$xy2" ] && { adb shell input tap $xy2 >/dev/null 2>&1; sleep 2; }
fi

exit $fail
