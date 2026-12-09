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
