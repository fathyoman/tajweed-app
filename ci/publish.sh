#!/usr/bin/env bash
# Publish the reviewed APK to the update channel (app-latest) and prove the
# public links work. Runs inside fathyoman/tajweed-updates with its own GITHUB_TOKEN.
#
#   VER       version being published (e.g. 0.1)
#   SRC_REPO  the code repo that holds review-<VER> and reviews/<VER>.json
set -euo pipefail

: "${VER:?}"
: "${SRC_REPO:?}"
UPDATES_REPO="${GITHUB_REPOSITORY:?}"

mkdir -p /tmp/new
REVIEW_URL="https://github.com/$SRC_REPO/releases/download/review-$VER/tajweed-$VER.apk"
curl -sSfL -o /tmp/new/tajweed.apk "$REVIEW_URL"
GOT=$(sha256sum /tmp/new/tajweed.apk | cut -d' ' -f1)
SIZE=$(stat -c%s /tmp/new/tajweed.apk)
echo "reviewed apk sha256=$GOT size=$SIZE"

curl -sSfL -o /tmp/new/review.json "https://raw.githubusercontent.com/$SRC_REPO/main/reviews/$VER.json"
cat /tmp/new/review.json
WANT=$(python3 -c "import json;print(json.load(open('/tmp/new/review.json'))['apk_sha256'])")
RV=$(python3 -c "import json;print(json.load(open('/tmp/new/review.json'))['version'])")
VC=$(python3 -c "import json;print(json.load(open('/tmp/new/review.json'))['versionCode'])")
FULL=$(python3 -c "import json;print(str(json.load(open('/tmp/new/review.json')).get('full_version_ok')).lower())")

[ "$RV" = "$VER" ] || { echo "GATE: review file is for $RV not $VER"; exit 1; }
[ "$GOT" = "$WANT" ] || { echo "GATE: apk on review-$VER is not the reviewed sha256"; exit 1; }
if [ "$FULL" != "true" ] && [ "${CONFIRM:-false}" != "true" ]; then
  echo "GATE: full_version_ok=false — the build was not marked reviewed"; exit 1
fi
echo "gates ok: version $VER versionCode $VC sha $GOT"

# never go backwards on the channel
PREV_VC=0
if curl -sfL -o /tmp/new/prev.json "https://github.com/$UPDATES_REPO/releases/download/app-latest/apk.json"; then
  PREV_VC=$(python3 -c "import json;print(json.load(open('/tmp/new/prev.json')).get('versionCode',0))")
  echo "previous live versionCode=$PREV_VC"
fi
[ "$VC" -gt "${PREV_VC:-0}" ] || { echo "GATE: versionCode $VC is not newer than live $PREV_VC"; exit 1; }

VC="$VC" VN="$RV" SHA="$GOT" SIZE="$SIZE" python3 - <<'PY'
import json, os, time
json.dump({
    "versionCode": int(os.environ["VC"]),
    "versionName": os.environ["VN"],
    "sha256": os.environ["SHA"],
    "size": int(os.environ["SIZE"]),
    "channel": True,
    "ts": int(time.time() * 1000),
}, open("/tmp/new/apk.json", "w"), indent=2)
PY
cat /tmp/new/apk.json

if ! gh release view app-latest -R "$UPDATES_REPO" >/dev/null 2>&1; then
  gh release create app-latest -R "$UPDATES_REPO" -t "آخر نسخة من التطبيق" -n "published channel build"
fi
gh release upload app-latest /tmp/new/tajweed.apk -R "$UPDATES_REPO" --clobber
gh release upload app-latest /tmp/new/apk.json -R "$UPDATES_REPO" --clobber

echo "== verify from the public URLs"
APK_URL="https://github.com/$UPDATES_REPO/releases/download/app-latest/tajweed.apk"
JSON_URL="https://github.com/$UPDATES_REPO/releases/download/app-latest/apk.json"
C1=$(curl -sL -o /tmp/v.apk -w '%{http_code}' "$APK_URL?t=$(date +%s)")
C2=$(curl -sL -o /tmp/v.json -w '%{http_code}' "$JSON_URL?t=$(date +%s)")
VSHA=$(sha256sum /tmp/v.apk | cut -d' ' -f1)
echo "apk http=$C1 sha=$VSHA size=$(stat -c%s /tmp/v.apk)"
echo "json http=$C2"; cat /tmp/v.json
[ "$C1" = "200" ] && [ "$C2" = "200" ] || { echo "GATE: public urls are not 200"; exit 1; }
[ "$VSHA" = "$GOT" ] || { echo "GATE: public apk sha mismatch"; exit 1; }
python3 - "$VSHA" "$VC" <<'PY'
import json, sys
d = json.load(open('/tmp/v.json'))
assert d['sha256'] == sys.argv[1], 'apk.json sha != public apk sha'
assert int(d['versionCode']) == int(sys.argv[2]), 'apk.json versionCode != apk versionCode'
print('public json matches the public apk:', d['versionCode'], d['versionName'], d['sha256'][:16])
PY
echo "APK_URL=$APK_URL"
echo "JSON_URL=$JSON_URL"
echo "ALL_GOOD"
