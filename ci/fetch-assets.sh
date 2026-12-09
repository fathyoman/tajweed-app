#!/usr/bin/env bash
# The two binary inputs the build needs (fonts + the Uthmani text corpus) are
# fetched and pinned by sha256, so the APK carries exactly the bytes they were
# verified against. They are not committed as blobs because the web upload path
# used to bootstrap this repo cannot carry binaries.
set -euo pipefail
cd "$(dirname "$0")/.."
A=app/src/main/assets
mkdir -p "$A/fonts" "$A/content"

fetch() {
  url="$1"; out="$2"; sha="$3"
  if [ -f "$out" ] && [ "$(sha256sum "$out" | cut -d' ' -f1)" = "$sha" ]; then
    echo "have $out"; return
  fi
  curl -sSfL --retry 3 -o "$out" "$url"
  got=$(sha256sum "$out" | cut -d' ' -f1)
  [ "$got" = "$sha" ] || { echo "SHA MISMATCH $out: got $got want $sha"; exit 1; }
  echo "fetched $out"
}

# tanzil uthmani corpus, the same bytes the positions index was built on
fetch "https://raw.githubusercontent.com/fathyoman/awrad-app/60be6fec9ecc4b1127431424c738fc536f22ec9a/app/src/main/assets/quran/quran.txt.gz" \
  "$A/content/quran.txt.gz" 569d6234712b57b05a12cf5a5bdbf2b95651c685476909f61201c165a07a7678

# OFL fonts from the Google Fonts repository
fetch "https://raw.githubusercontent.com/google/fonts/main/ofl/amiriquran/AmiriQuran-Regular.ttf" \
  "$A/fonts/AmiriQuran-Regular.ttf" e2a47644762d16bdfb6d33e0d8db8c6ff30beae84150ef5a705316bbd829455c
fetch "https://raw.githubusercontent.com/google/fonts/main/ofl/notonaskharabic/NotoNaskhArabic%5Bwght%5D.ttf" \
  "$A/fonts/NotoNaskhArabic.ttf" 67b5a525a661b607971fbd3f96a81b89d3a768e74534fca84f18ac97e6fab72f
fetch "https://raw.githubusercontent.com/google/fonts/main/ofl/notokufiarabic/NotoKufiArabic%5Bwght%5D.ttf" \
  "$A/fonts/NotoKufiArabic.ttf" 494f6b61469d7a02a2d63f0fc4930bb007388d8cfe551de5eb98354e100889f3

# KFGQPC Uthmanic Hafs — the Madinah mushaf face, needed for the Uthmani marks
fetch "https://raw.githubusercontent.com/thetruetruth/quran-data-kfgqpc/main/hafs/font/hafs.18.ttf" \
  "$A/fonts/UthmanicHafs.ttf" a0636e68e375af9552470d67773936f54d536e6586ce2608311b2fe7f9cbec3a

# Positions index: the merged 114,806-position asset is carried in the repo as
# base64 chunks (the web bootstrap path cannot upload binaries) and rebuilt here.
POS_SHA=a2d5535ac48968552d24dcdb23ec605aaa0495cc569827b9d47fd158053835aa
if [ ! -f "$A/content/positions.json.gz" ]; then
  cat assetsrc/positions.b64.part* | base64 -d > "$A/content/positions.json.gz"
  got=$(sha256sum "$A/content/positions.json.gz" | cut -d' ' -f1)
  [ "$got" = "$POS_SHA" ] || { echo "SHA MISMATCH positions.json.gz: got $got want $POS_SHA"; exit 1; }
  echo "built positions.json.gz ($(stat -c%s "$A/content/positions.json.gz") bytes, sha ok)"
fi
# Lessons audio map (Quran Foundation links + reciter attribution) is carried the
# same way: base64 chunk(s) in assetsrc/, rebuilt here. No audio bytes, only URLs.
AUDIO_SHA=e9ea57e2bc05dc419f50683521bba45348270d5d844da08ad797dc20be251327
if [ ! -f "$A/content/lessons_audio.json" ]; then
  cat assetsrc/audio.b64.part* | base64 -d | gunzip > "$A/content/lessons_audio.json"
  got=$(sha256sum "$A/content/lessons_audio.json" | cut -d' ' -f1)
  [ "$got" = "$AUDIO_SHA" ] || { echo "SHA MISMATCH lessons_audio.json: got $got want $AUDIO_SHA"; exit 1; }
  echo "built lessons_audio.json ($(stat -c%s "$A/content/lessons_audio.json") bytes, sha ok)"
fi

# Surah An-Nur data for the tafsir section (7 lessons + 64 ayat + Quran Foundation
# links). Same base64-chunk route; only data and URLs, no audio bytes.
NUR_SHA=774f791b1051f5b297059cb7b2667cac7419d788a31177f3616827a755aa24ca
if [ ! -f "$A/content/al_nur_audio.json" ]; then
  cat assetsrc/nur.b64.part* | base64 -d | gunzip > "$A/content/al_nur_audio.json"
  got=$(sha256sum "$A/content/al_nur_audio.json" | cut -d' ' -f1)
  [ "$got" = "$NUR_SHA" ] || { echo "SHA MISMATCH al_nur_audio.json: got $got want $NUR_SHA"; exit 1; }
  echo "built al_nur_audio.json ($(stat -c%s "$A/content/al_nur_audio.json") bytes, sha ok)"
fi

python3 - "$A/content/positions.json.gz" <<'PY2'
import gzip, json, sys
d = json.load(gzip.open(sys.argv[1], 'rt'))
total = sum(len(v) for v in d.values())
print("positions index:", len(d), "ayat,", total, "positions")
assert total > 100000, "positions index looks truncated"
PY2
