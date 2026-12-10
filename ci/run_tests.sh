#!/usr/bin/env bash
# تستات الوحدة (JUnit 5) على JVM.
# المشروع بيتبني من غير Gradle (aapt2 -> javac -> d8)، فالخطوة دي بتعمل نفس اللي
# `gradle test` بيعمله: بتكمبل المنطق اللي مالهوش اعتماد على أندرويد، وبتشغل التستات،
# وبترجع كود فشل لو أي تست فشل — فالـCI يقف.
#
# المكتبات بتتنزّل ببصمة sha256 ثابتة، زي أي أصل تاني في المشروع.
set -euo pipefail
cd "$(dirname "$0")/.."

OUT=build/test
JUNIT="$OUT/junit-platform-console-standalone-1.10.2.jar"
JSONLIB="$OUT/json-20240303.jar"
JUNIT_SHA=a1de557821293ce903c213c694165fff532cf92081bac4238b9e05b35f04f43f
JSON_SHA=3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed

mkdir -p "$OUT"

fetch() { # url sha dest
  url="$1"; sha="$2"; dest="$3"
  if [ -f "$dest" ] && [ "$(sha256sum "$dest" | cut -d' ' -f1)" = "$sha" ]; then
    return 0
  fi
  curl -sSfL --retry 3 -o "$dest" "$url"
  got=$(sha256sum "$dest" | cut -d' ' -f1)
  [ "$got" = "$sha" ] || { echo "SHA MISMATCH $dest: got $got want $sha"; exit 1; }
}

fetch "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar" \
  "$JUNIT_SHA" "$JUNIT"
fetch "https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar" \
  "$JSON_SHA" "$JSONLIB"

rm -rf "$OUT/classes"
mkdir -p "$OUT/classes"

echo "== javac (main + test)"
javac -encoding UTF-8 --release 8 -nowarn -cp "$JUNIT:$JSONLIB" -d "$OUT/classes" \
  app/src/main/java/com/fathyoman/tajweed/LessonMap.java \
  $(find app/src/test/java -name '*.java')

echo "== junit"
java -jar "$JUNIT" execute \
  --class-path "$OUT/classes:$JSONLIB" \
  --scan-class-path \
  --include-classname '^(Test.*|.+[.$]Test.*|.*Tests?)$' \
  --details=tree \
  --disable-banner
