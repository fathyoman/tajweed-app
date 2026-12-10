#!/usr/bin/env bash
# اختبار الثبات: غيّر القيمة من الواجهة، اقفل التطبيق، افتحه تاني، واقرأ القيمة.
# بيتشغل على المحاكي بعد تثبيت الـAPK. بيفشل لو القيمة ما اتحفظتش.
#
#   bash ci/check_state.sh
set -uo pipefail
P=com.fathyoman.tajweed
fail=0

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/ui.xml 2>/dev/null
}

# يطبع "x y" لمركز أول عنصر نصه مطابق
center_of() {
  python3 - "$1" <<'PY'
import re, sys, xml.etree.ElementTree as ET
want = sys.argv[1]
try:
    tree = ET.fromstring(sys.stdin.read())
except Exception:
    sys.exit(0)
for node in tree.iter("node"):
    t = node.get("text") or ""
    if want in t:
        b = node.get("bounds") or ""
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print((x1 + x2) // 2, (y1 + y2) // 2)
            break
PY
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
    fail=1
  fi
}

echo "== ١) الوضع الليلي: غيّره واقفل وافتح واقرأ"
open_screen .SettingsActivity
xy=$(dump | center_of "غامق")
[ -z "$xy" ] && { echo "FAIL theme — مفيش زرار «غامق» على الشاشة"; fail=1; } || {
  adb shell input tap $xy >/dev/null 2>&1
  sleep 3
  open_screen .SettingsActivity
  check "theme-persist" "الوضع الحالي: غامق"
  # رجّع الافتراضي
  xy2=$(dump | center_of "حسب النظام")
  [ -n "$xy2" ] && { adb shell input tap $xy2 >/dev/null 2>&1; sleep 2; }
}

echo "== ٢) مؤقت الاختبار: شغّله واقفل وافتح واقرأ"
open_screen .ExamActivity
xy=$(dump | center_of "مؤقت 15 دقيقة")
[ -z "$xy" ] && { echo "FAIL timer — مفيش شريحة المؤقت"; fail=1; } || {
  adb shell input tap $xy >/dev/null 2>&1
  sleep 2
  open_screen .ExamActivity
  check "timer-persist" "✓ مؤقت 15 دقيقة"
  # رجّعه مطفي
  xy2=$(dump | center_of "✓ مؤقت 15 دقيقة")
  [ -n "$xy2" ] && { adb shell input tap $xy2 >/dev/null 2>&1; sleep 2; }
}

exit $fail
