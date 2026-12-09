#!/usr/bin/env bash
# Build the tajweed APK without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Local (workspace) and CI use the same script; paths come from BT / PLATFORM env.
set -euo pipefail
cd "$(dirname "$0")"

APP=app/src/main
OUT=build
KS="${KS:?set KS to the release keystore path}"
KS_PASS="${KS_PASS:?set KS_PASS}"
KEY_ALIAS="${KEY_ALIAS:-tajweed}"
VC="${VERSION_CODE:?set VERSION_CODE}"
VN="${VERSION_NAME:?set VERSION_NAME}"
BT="${BT:?set BT to build-tools 33.0.2}"
PLATFORM="${PLATFORM:?set PLATFORM to android-33/android.jar}"

echo "== content gate"
python3 tools/check_content.py .

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile"
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"

echo "== aapt2 link (versionCode $VC / $VN)"
sed -e "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VC\"/" \
    -e "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VN\"/" \
    "$APP/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" link -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$OUT/AndroidManifest.xml" \
  --java "$OUT/gen" \
  -A "$APP/assets" \
  --min-sdk-version 21 \
  --target-sdk-version 33 \
  --version-code "$VC" --version-name "$VN" \
  "$OUT/res.zip"

echo "== javac"
javac -encoding UTF-8 -source 8 -target 8 -nowarn -bootclasspath "$PLATFORM" -d "$OUT/classes" \
  $(find "$OUT/gen" -name '*.java') \
  $(find "$APP/java" -name '*.java')

echo "== d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --release --lib "$PLATFORM" --min-api 21 --output "$OUT/dex" @"$OUT/classes.txt"

echo "== package dex"
python3 - "$OUT" <<'PY'
import sys, zipfile, os
out = sys.argv[1]
src = os.path.join(out, 'base.apk')
dst = os.path.join(out, 'unaligned.apk')
with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        zout.writestr(item, zin.read(item.filename))
    zout.write(os.path.join(out, 'dex', 'classes.dex'), 'classes.dex')
print('packaged', os.path.getsize(dst))
PY

echo "== zipalign"
"$BT/zipalign" -p -f 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"

echo "== sign"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$OUT/tajweed.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/tajweed.apk" | head -4
"$BT/aapt2" dump badging "$OUT/tajweed.apk" | head -3
ls -l "$OUT/tajweed.apk"
