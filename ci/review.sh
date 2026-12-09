#!/usr/bin/env bash
# Review release: the built APK goes to review-<version> in THIS repo, and the
# sha256 it was built from is committed to reviews/<version>.json.
# publish-tajweed.yml refuses to publish anything whose sha256 does not match that file.
set -euo pipefail

: "${VERSION_NAME:?}"
: "${BT:?}"
VER="$VERSION_NAME"
APK=build/tajweed.apk
[ -f "$APK" ] || { echo "no apk at $APK"; exit 1; }

SHA=$(sha256sum "$APK" | cut -d' ' -f1)
SIZE=$(stat -c%s "$APK")
VC=$("$BT/aapt2" dump badging "$APK" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p" | head -1)
VN=$("$BT/aapt2" dump badging "$APK" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p" | head -1)
[ -n "$VC" ] && [ -n "$VN" ] || { echo "no versionCode/versionName in the apk"; exit 1; }
echo "apk versionCode=$VC versionName=$VN sha256=$SHA size=$SIZE"

cp "$APK" "/tmp/tajweed-$VER.apk"
gh release delete "review-$VER" -R "$GITHUB_REPOSITORY" --cleanup-tag -y 2>/dev/null || true
gh release create "review-$VER" -R "$GITHUB_REPOSITORY" \
  -t "مراجعة $VER" -n "build run $GITHUB_RUN_ID · versionCode $VC" \
  "/tmp/tajweed-$VER.apk"

mkdir -p reviews
cat > "reviews/$VER.json" <<EOF
{
  "version": "$VN",
  "versionCode": $VC,
  "apk_sha256": "$SHA",
  "size": $SIZE,
  "reviewed_by": "build workflow run $GITHUB_RUN_ID",
  "full_version_ok": ${REVIEW_OK:-false},
  "apk_url": "https://github.com/$GITHUB_REPOSITORY/releases/download/review-$VER/tajweed-$VER.apk"
}
EOF
cat "reviews/$VER.json"
git config user.name "tajweed build"
git config user.email "agent@tajweed.local"
git add "reviews/$VER.json"
git commit -m "review $VER: $SHA" || echo "reviews/$VER.json unchanged"
git push
echo REVIEW_RELEASE="https://github.com/$GITHUB_REPOSITORY/releases/tag/review-$VER" >> "$GITHUB_ENV"
