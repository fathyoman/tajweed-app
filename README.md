# تطبيق أحكام التجويد

مصنع مستقل تمامًا، منفصل عن الأوراد: ريبو كود خاص بالتطبيق + قناة تحديث خاصة.

## البنية
- `app/src/main/java/com/fathyoman/tajweed/` — Java، واجهات مبنية بالكود على tokens «حبر وزنجفر».
- `app/src/main/assets/content/` — المحتوى الحقيقي: 18 حكمًا بمصادرها، فهرس الأبواب، نص المصحف (6236 آية)،
  مخارج الحروف، ومانيفست الصوت (6 قراء × 114 سورة).
- `build.sh` — بناء بدون Gradle: aapt2 → javac → d8 → zipalign → apksigner.
- `tools/check_content.py` — بوابة المحتوى: البناء يفشل لو المحتوى ناقص أو فيه نص توضيحي.
- `ci/review.sh` — ريل `review-<version>` + `reviews/<version>.json` (بصمة sha256).
- `ci/publish.sh` — النشر لـ`tajweed-updates` بعد تطابق البصمة.
- `ci/screens.sh` — يفتح الشاشات على محاكي ويصوّرها.

## قواعد لازم تتنفذ
- **تغيير الواجهة**: وصف الشاشة الهدف ثم أقل تغيير يوصلها + معيار قبول + لقطة قبل/بعد. القاعدة وجدول القبول في `docs/screen-diff.md`.
- **بوابة الشبكة**: كل طلب شبكة بيعدّي على `Audio.hostAllowed` — https إجباري والمضيف من mp3quran أو Quran Foundation بس، وأي مصدر تاني يترفض قبل ما الطلب يتبعت. `usesCleartextTraffic="false"` في المانيفست.
- **تغيير المحتوى**: بيتحقق قبل ما يتثبت — البناء واللقطات بيشتغلوا على الـPR، والـrelease واللقطات العامة على workflow_dispatch بس.
- **الدروس والقرارات**: القواعد العشرة اللي المشروع بيمشي بيها في `docs/LESSONS.md`، وسجل القرارات (إيه اتقرر وليه وإيه اللي اترفض) في `docs/DECISIONS.md`.

## الوركفلو
- `.github/workflows/build-tajweed.yml` — بناء + توقيع + artifact + ريل مراجعة (+ لقطات على محاكي).
- `.github/workflows/sync-source.yml` — يفكّ `source.tar.gz` المرفوع من الواجهة وي commits الشجرة
  (لأن التوكن المخزّن مالوش صلاحية push على الريبو الجديد).
- النشر نفسه في `fathyoman/tajweed-updates`: `.github/workflows/publish-tajweed.yml`.

## التوقيع
`KEYSTORE_BASE64` + `KEYSTORE_PASS` في إعدادات الريبو (Secrets). التوقيع لازم يفضل ثابت.

### بصمة المفتاح (ثابتة — لا تتغير أبدًا)
- alias: `tajweed` · RSA 4096 · صلاحية 10000 يوم · CN=Fathy Mohamed, O=Tajweed, C=EG
- SHA-256 للشهادة: `0376187780ee29af311827be16a619f60edc9606a53ea165fac4a219c05564ec`
- SHA-1: `135cb7ae2513e42a7bf7f81ad771c6b778b8a015`
- المصدر الدائم للملف هو السرّان `KEYSTORE_BASE64` و`KEYSTORE_PASS` في إعدادات الريبو؛
  أي نسخة على قرص مؤقت تتبني منهم. التحقق: `apksigner verify --print-certs <apk>`.

## الإصدارات المنشورة
- 0.1 — versionCode 1 · sha256 `a8546e87b74bd91a568f0b80a32dab84a1249373becd42afa830d4016a4a9e88`
- 0.2 — versionCode 2 · sha256 `1bc3cbcc3baddb3422fbe848be26ed48738d85633a1b4188d5d15b5d17ffc05c`
- 0.2.1 — versionCode 3 · sha256 `ff336e684d9a9be50dfbb25d4c37fe37c126b66d27807462cb0e26d8c79d23e8`
