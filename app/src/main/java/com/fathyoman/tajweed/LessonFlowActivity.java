package com.fathyoman.tajweed;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** الدرس: خمس خطوات — اسمع، افهم، شوف في المصحف، جرّب، اختبر. */
public class LessonFlowActivity extends BaseActivity {

    private static final String[] STEP_NAMES = {"اسمع", "افهم", "شوف في المصحف", "جرّب", "اختبر"};
    private static final Map<String, int[]> SAMPLES = new HashMap<>();

    private String lessonId;
    private JSONObject lesson;
    private List<String> rules = new ArrayList<>();
    private int step;
    private LinearLayout body;
    private LinearLayout stepBar;
    private LinearLayout bottomBar;

    // حالة الاختبار
    private int quizAsked, quizRight;
    private final int quizTotal = 3;
    private String qRule;
    private List<String> qOptions = new ArrayList<>();
    private TextView qFeedback;
    private boolean qAnswered;
    private final Random rnd = new Random();

    // حالة الصوت
    private int exIndex;
    private String reciterId;

    @Override protected String title() { return "الدرس"; }
    @Override protected boolean isInner() { return true; }

    @Override protected View content() {
        Curriculum.load(this);
        lessonId = getIntent().getStringExtra("lesson");
        if (lessonId == null) lessonId = Curriculum.nextLesson();
        lesson = Curriculum.lesson(lessonId);
        if (lesson != null) rules = Curriculum.rulesFor(lessonId);

        LinearLayout root = Tj.col(this);

        int so = Curriculum.stageOrderOf(lessonId);
        int lo = Curriculum.lessonOrderInStage(lessonId);
        JSONObject stage = so > 0 ? Curriculum.stageAt(so - 1) : null;
        int inStage = stage == null ? 0 : Curriculum.lessonsOf(stage).length();

        LinearLayout head = Tj.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout hc = Tj.col(this);
        hc.addView(Tj.text(this, "مرحلة " + so + " · الدرس " + lo + " من " + inStage,
                12, Tj.inkSoft(this), Tj.ui(this)));
        TextView t = Tj.text(this, lesson == null ? "الدرس" : lesson.optString("title_ar"), 22, Tj.ink(this), Tj.display(this));
        hc.addView(t);
        head.addView(hc);
        root.addView(head);
        root.addView(Tj.spacer(this, 10));

        stepBar = Tj.row(this);
        root.addView(stepBar);
        root.addView(Tj.spacer(this, 14));

        body = Tj.col(this);
        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout page = Tj.col(this);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setFillViewport(true);
        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        LinearLayout pad = Tj.col(this);
        pad.setPadding(Tj.dp(this, 16), Tj.dp(this, 8), Tj.dp(this, 16), Tj.dp(this, 8));
        pad.addView(root, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        frame.addView(pad, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP));
        sv.addView(frame, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        bottomBar = Tj.col(this);
        bottomBar.setPadding(Tj.dp(this, 16), Tj.dp(this, 8), Tj.dp(this, 16), Tj.dp(this, 10));
        bottomBar.setBackground(Tj.round(this, Tj.paper(this), 0));
        bottomBar.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                int nav = insets.getSystemWindowInsetBottom();
                v.setPadding(Tj.dp(LessonFlowActivity.this, 16), Tj.dp(LessonFlowActivity.this, 8),
                        Tj.dp(LessonFlowActivity.this, 16), Tj.dp(LessonFlowActivity.this, 10) + nav);
                return insets;
            }
        });
        page.addView(bottomBar);

        if (getIntent().hasExtra("step")) step = Math.max(0, Math.min(4, getIntent().getIntExtra("step", 0)));
        renderStep();
        final String demoTerm = getIntent().getStringExtra("term");
        if (demoTerm != null) {
            root.post(new Runnable() {
                @Override public void run() { showTerm(demoTerm); }
            });
        }
        return page;
    }

    private void renderStep() {
        if (body == null) return;
        body.removeAllViews();
        boolean inExam = ExamPath.has(lessonId);
        if (inExam) {
            TextView pathTag = Tj.text(this, "داخل الامتحان", 11, Tj.primary(this), Tj.uiBold(this));
            pathTag.setBackground(Tj.pill(this, Tj.alpha(Tj.primary(this), 0.12f)));
            pathTag.setPadding(Tj.dp(this, 10), Tj.dp(this, 4), Tj.dp(this, 10), Tj.dp(this, 4));
            body.addView(pathTag);
        } else {
            body.addView(Tj.text(this, "درس من المنهج الكامل", 11, Tj.inkSoft(this), Tj.ui(this)));
        }
        JSONObject examTopic = ExamPath.topicOf(lessonId);
        if (examTopic != null) {
            String pages = Tj.isoRange(examTopic.optString("pages_ar"));
            if (pages.length() > 0) {
                TextView pl = Tj.text(this, pages, 11, Tj.inkSoft(this), Tj.ui(this));
                pl.setPadding(0, Tj.dp(this, 4), 0, 0);
                body.addView(pl);
            }
        }
        body.addView(Tj.spacer(this, 8));
        drawStepBar();
        if (step == 0) stepListen();
        else if (step == 1) stepUnderstand();
        else if (step == 2) stepMushaf();
        else if (step == 3) stepTry();
        else stepQuiz();
        if (step < STEP_NAMES.length - 1) {
            View gap = new View(this);
            body.addView(gap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }
    }

    private void drawStepBar() {
        stepBar.removeAllViews();
        for (int i = 0; i < STEP_NAMES.length; i++) {
            boolean on = i <= step;
            LinearLayout cell = Tj.col(this);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView nm = Tj.text(this, STEP_NAMES[i], 10, on ? Tj.primary(this) : Tj.inkSoft(this),
                    on ? Tj.uiBold(this) : Tj.ui(this));
            nm.setGravity(Gravity.CENTER);
            nm.setSingleLine(true);
            nm.setMaxLines(1);
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                nm.setAutoSizeTextTypeUniformWithConfiguration(8, 10, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            }
            cell.addView(nm);
            View seg = new View(this);
            seg.setBackground(Tj.round(this, on ? Tj.primary(this) : Tj.surfAlt(this), 6));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Tj.dp(this, 5));
            sp.topMargin = Tj.dp(this, 5);
            cell.addView(seg, sp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Tj.dp(this, 3);
            lp.rightMargin = Tj.dp(this, 3);
            stepBar.addView(cell, lp);
        }
    }

    private void next() {
        if (step < STEP_NAMES.length - 1) {
            step++;
            renderStep();
        } else {
            finish();
        }
    }

    private TextView primaryButton(String text, View.OnClickListener l) {
        TextView b = Tj.text(this, text, 17, Tj.onPrimary(this), Tj.uiBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.round(this, Tj.primary(this), 16));
        b.setMinimumHeight(Tj.dp(this, 54));
        b.setOnClickListener(l);
        return b;
    }

    private void addNext(String label) {
        if (bottomBar == null) return;
        bottomBar.removeAllViews();
        bottomBar.addView(primaryButton(label, new View.OnClickListener() {
            @Override public void onClick(View v) { next(); }
        }), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private LinearLayout card() {
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.round(this, Tj.surface(this), 18));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        return c;
    }

    /** يحوّل كل مصطلح في النص لكلمة بخط منقّط يفتح التعريف. */
    private SpannableStringBuilder withTerms(String text) {
        SpannableStringBuilder sb = new SpannableStringBuilder(text);
        JSONArray terms = lesson == null ? null : lesson.optJSONArray("terms");
        if (terms == null) return sb;
        for (int i = 0; i < terms.length(); i++) {
            String nm = terms.optString(i);
            if (nm == null || nm.length() < 2) continue;
            int from = 0;
            while (true) {
                int at = text.indexOf(nm, from);
                if (at < 0) break;
                sb.setSpan(new TermSpan(nm), at, at + nm.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                from = at + nm.length();
            }
        }
        return sb;
    }

    private class TermSpan extends ClickableSpan {
        private final String name;
        TermSpan(String name) { this.name = name; }
        @Override public void onClick(View w) { showTerm(name); }
        @Override public void updateDrawState(TextPaint ds) {
            ds.setColor(Tj.primary(LessonFlowActivity.this));
            ds.setUnderlineText(true);
            ds.setFakeBoldText(false);
        }
    }

    private String firstRule() {
        return rules.isEmpty() ? null : rules.get(0);
    }

    /* ---------- ١) اسمع ---------- */
    private void stepListen() {
        body.addView(Tj.text(this, "اسمع", 13, Tj.primary(this), Tj.uiBold(this)));
        body.addView(Tj.spacer(this, 6));

        JSONObject audio = Curriculum.audioFor(lessonId);
        final JSONArray examples = audio == null ? null : audio.optJSONArray("examples");

        if (examples == null || examples.length() == 0) {
            String firstRuleId = firstRule();
            int[] idx = firstRuleId == null ? null : sample(firstRuleId);
            LinearLayout c = card();
            if (idx == null) {
                c.addView(Tj.text(this, "الدرس ده مفاهيمي", 16, Tj.ink(this), Tj.uiBold(this)));
                TextView note = Tj.text(this, "مفيش موضع محدد يتسمع عليه هنا. نفهم القاعدة الأول، وبعدها نشوفها شغالة في الدروس اللي بعدها.",
                        13, Tj.inkSoft(this), Tj.ui(this));
                note.setPadding(0, Tj.dp(this, 6), 0, 0);
                c.addView(note);
            } else {
                c.addView(Tj.text(this, "الموضع من الفهرس", 16, Tj.ink(this), Tj.uiBold(this)));
                TextView note = Tj.text(this, "مفيش تسجيل صوتي مربوط بالدرس ده لحد الآن. الموضع الملوّن تحت هو اللي عليه الحكم، وتقدر تسمعه من مصحفك أو من تبويب المصحف.",
                        13, Tj.inkSoft(this), Tj.ui(this));
                note.setPadding(0, Tj.dp(this, 6), 0, 0);
                c.addView(note);
                c.addView(Tj.spacer(this, 12));
                TextView q = new TextView(this);
                q.setText(mushaf(idx[0], idx[1], firstRuleId, null));
                q.setTextSize(28);
                q.setTextColor(Tj.ink(this));
                q.setTypeface(Tj.quran(this));
                q.setTextDirection(View.TEXT_DIRECTION_RTL);
                c.addView(q);
                c.addView(Tj.spacer(this, 6));
                c.addView(Tj.text(this, "سورة " + Content.surahName(idx[0]) + " · آية "
                        + ReaderActivity.toArabic(idx[1]) + " · الموضع الملوّن هو "
                        + Tj.hukmName(Content.colorKey(firstRuleId)), 11, Tj.inkSoft(this), Tj.ui(this)));
            }
            body.addView(c);
            addNext("فهمت، كمّل");
            return;
        }

        if (exIndex >= examples.length()) exIndex = 0;
        final JSONObject ex = examples.optJSONObject(exIndex);
        final JSONArray recs = exampleReciters(ex);
        if (recs.length() == 0) {
            LinearLayout c = card();
            c.addView(Tj.text(this, "مفيش تسجيل متاح للمثال ده", 15, Tj.ink(this), Tj.uiBold(this)));
            body.addView(c);
            addNext("فهمت، كمّل");
            return;
        }
        if (reciterId == null || indexOfReciter(recs, reciterId) < 0) {
            reciterId = recs.optJSONObject(0).optString("reciter_id");
        }
        final JSONObject rec = Curriculum.audioReciter(reciterId);
        final int surah = ex.optInt("surah");
        final int ayah = ex.optInt("ayah");
        final String rule = ex.optString("rule_id");
        final String url = urlOf(ex, reciterId);
        final String key = reciterId + ":" + surah + ":" + ayah;
        final boolean playing = key.equals(Audio.playingExample());
        final boolean cached = Audio.hasExample(this, reciterId, surah, ayah);

        /* الآية مع تظليل الموضع */
        LinearLayout qc = card();
        TextView q = new TextView(this);
        q.setText(mushaf(surah, ayah, rule, null));
        q.setTextSize(28);
        q.setTextColor(Tj.ink(this));
        q.setTypeface(Tj.quran(this));
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        qc.addView(q);
        qc.addView(Tj.spacer(this, 6));
        qc.addView(Tj.text(this, "سورة " + Content.surahName(surah) + " · آية " + ReaderActivity.toArabic(ayah)
                + " · الموضع الملوّن هو " + Tj.hukmName(Content.colorKey(rule)), 11, Tj.inkSoft(this), Tj.ui(this)));
        body.addView(qc);

        /* المشغّل + النسبة */
        body.addView(Tj.spacer(this, 12));
        LinearLayout pc = card();
        pc.addView(Tj.text(this, "تلاوة: " + Curriculum.reciterLabel(rec), 13, Tj.ink(this), Tj.uiBold(this)));
        TextView state = Tj.text(this,
                playing ? (cached ? "بيشتغل من النسخة المحمّلة على الجهاز (من غير نت)" : "بيشتغل من الشبكة")
                        : (cached ? "محمّل على الجهاز · جاهز من غير نت" : "من الشبكة وقت التشغيل"),
                11, playing ? Tj.primary(this) : Tj.inkSoft(this), Tj.ui(this));
        state.setPadding(0, Tj.dp(this, 6), 0, Tj.dp(this, 8));
        pc.addView(state);

        LinearLayout row = Tj.row(this);
        row.addView(chip(playing ? "إيقاف" : "اسمع", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (playing) {
                    Audio.stopExample();
                    renderStep();
                } else {
                    Audio.playExample(LessonFlowActivity.this, reciterId, surah, ayah, url, new Audio.PlayState() {
                        @Override public void onState(String st, String msg) {
                            if ("error".equals(st) && msg != null) Tj.toast(LessonFlowActivity.this, msg);
                            renderStep();
                        }
                    });
                }
            }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Tj.spacer(this, 1));
        row.addView(chip("غيّر القارئ", false, new View.OnClickListener() {
            @Override public void onClick(View v) { pickReciter(recs); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pc.addView(row);

        /* التحميل للأوفلاين */
        pc.addView(Tj.spacer(this, 12));
        long bytes = lessonBytes(examples, reciterId);
        if (cached) {
            TextView del = chip("امسح التحميل", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Audio.clearExamples(LessonFlowActivity.this);
                    renderStep();
                }
            });
            pc.addView(del);
        } else {
            pc.addView(Tj.text(this, "حجم الأمثلة: " + kb(bytes), 11, Tj.inkSoft(this), Tj.ui(this)));
            pc.addView(Tj.spacer(this, 6));
            final TextView dl = chip("تحميل للاستخدام من غير نت", false, null);
            dl.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    dl.setText("بينزّل…");
                    dl.setEnabled(false);
                    Audio.downloadExamples(LessonFlowActivity.this, examples, reciterId, new Audio.LessonDownload() {
                        @Override public void onProgress(int done, int total, long got, long totalBytes) {
                            dl.setText("بينزّل " + done + " من " + total);
                        }
                        @Override public void onDone(boolean ok, String error) {
                            if (!ok) Tj.toast(LessonFlowActivity.this, "التحميل وقف: " + (error == null ? "" : error));
                            renderStep();
                        }
                    });
                }
            });
            pc.addView(dl);
        }
        body.addView(pc);

        if (examples.length() > 1) {
            body.addView(Tj.spacer(this, 10));
            body.addView(chip("المثال " + ReaderActivity.toArabic(exIndex + 1) + " من " + ReaderActivity.toArabic(examples.length()) + " · اللي بعده", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Audio.stopExample();
                    exIndex = (exIndex + 1) % examples.length();
                    renderStep();
                }
            }));
        }

        addNext("فهمت، كمّل");
    }

    private TextView chip(String text, boolean filled, View.OnClickListener l) {
        TextView b = Tj.text(this, text, 13, filled ? Tj.onPrimary(this) : Tj.ink(this),
                filled ? Tj.uiBold(this) : Tj.ui(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(filled ? Tj.pill(this, Tj.primary(this)) : Tj.round(this, Tj.surfAlt(this), 999));
        b.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
        b.setMinimumHeight(Tj.dp(this, 44));
        if (l != null) b.setOnClickListener(l);
        return b;
    }

    /** القراء المتاحين للمثال ده (من اللي في ملف الصوت فعلًا). */
    private JSONArray exampleReciters(JSONObject ex) {
        JSONArray out = new JSONArray();
        if (ex == null) return out;
        JSONObject map = ex.optJSONObject("audio");
        if (map == null) return out;
        JSONArray all = Curriculum.reciterList();
        for (int i = 0; i < all.length(); i++) {
            JSONObject r = all.optJSONObject(i);
            if (r != null && map.has(r.optString("reciter_id"))) out.put(r);
        }
        return out;
    }

    private int indexOfReciter(JSONArray recs, String id) {
        for (int i = 0; i < recs.length(); i++) {
            JSONObject r = recs.optJSONObject(i);
            if (r != null && id.equals(r.optString("reciter_id"))) return i;
        }
        return -1;
    }

    private String urlOf(JSONObject ex, String id) {
        JSONObject map = ex == null ? null : ex.optJSONObject("audio");
        JSONObject one = map == null ? null : map.optJSONObject(id);
        return one == null ? null : one.optString("url");
    }

    private long lessonBytes(JSONArray examples, String id) {
        long n = 0;
        for (int i = 0; i < examples.length(); i++) {
            JSONObject ex0 = examples.optJSONObject(i);
            JSONObject map = ex0 == null ? null : ex0.optJSONObject("audio");
            JSONObject one = map == null ? null : map.optJSONObject(id);
            if (one != null) n += one.optLong("bytes");
        }
        return n;
    }

    private String kb(long bytes) {
        if (bytes <= 0) return "—";
        long kb = Math.max(1, Math.round(bytes / 1024.0));
        if (kb < 1024) return ReaderActivity.toArabic((int) kb) + " ك.ب";
        return String.format(java.util.Locale.US, "%.1f", kb / 1024.0) + " م.ب";
    }

    private void pickReciter(final JSONArray recs) {
        final String[] names = new String[recs.length()];
        for (int i = 0; i < recs.length(); i++) {
            names[i] = Curriculum.reciterLabel(recs.optJSONObject(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("اختار القارئ")
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        JSONObject r = recs.optJSONObject(which);
                        if (r != null) {
                            Audio.stopExample();
                            reciterId = r.optString("reciter_id");
                            renderStep();
                        }
                    }
                })
                .show();
    }

    /* ---------- ٢) افهم ---------- */
    private void stepUnderstand() {
        body.addView(Tj.text(this, "افهم", 13, Tj.primary(this), Tj.uiBold(this)));
        body.addView(Tj.spacer(this, 6));

        LinearLayout c = card();
        boolean wrote = false;
        String goal = lesson == null ? "" : lesson.optString("goal_ar");
        if (goal.length() > 0) {
            c.addView(Tj.text(this, "هدف الدرس", 12, Tj.primary(this), Tj.uiBold(this)));
            TextView g = Tj.text(this, goal, 14, Tj.ink(this), Tj.ui(this));
            g.setPadding(0, Tj.dp(this, 6), 0, 0);
            c.addView(g);
            wrote = true;
        }
        String simple = lesson == null ? "" : lesson.optString("rule_simple");
        if (simple.length() > 0) {
            TextView h = Tj.text(this, "الشرح بالبسيط", 12, Tj.primary(this), Tj.uiBold(this));
            h.setPadding(0, Tj.dp(this, wrote ? 14 : 0), 0, 0);
            c.addView(h);
            TextView d = Tj.text(this, "", Tj.T_READ, Tj.ink(this), Tj.ui(this));
            d.setText(withTerms(simple));
            d.setMovementMethod(LinkMovementMethod.getInstance());
            d.setPadding(0, Tj.dp(this, 6), 0, 0);
            c.addView(d);
            wrote = true;
        }
        String book = lesson == null ? "" : lesson.optString("rule_book");
        if (book.length() > 0) {
            TextView h = Tj.text(this, "نص الكتاب", 12, Tj.primary(this), Tj.uiBold(this));
            h.setPadding(0, Tj.dp(this, wrote ? 14 : 0), 0, 0);
            c.addView(h);
            TextView d = Tj.text(this, "", Tj.T_READ, Tj.inkSoft(this), Tj.ui(this));
            d.setText(withTerms(book));
            d.setMovementMethod(LinkMovementMethod.getInstance());
            d.setPadding(0, Tj.dp(this, 6), 0, 0);
            c.addView(d);
            wrote = true;
        }
        if (!wrote) c.addView(Tj.text(this, "الشرح هيوصلك مع تحديث المحتوى.", 13, Tj.inkSoft(this), Tj.ui(this)));
        body.addView(c);

        String mastery = lesson == null ? "" : lesson.optString("mastery");
        if (mastery.length() > 0) {
            body.addView(Tj.spacer(this, 12));
            LinearLayout m = Tj.col(this);
            m.setBackground(Tj.round(this, Tj.surfAlt(this), 16));
            m.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            LinearLayout mh = Tj.row(this);
            mh.setGravity(Gravity.CENTER_VERTICAL);
            TextView badge = Tj.text(this, "\u2713", 12, Tj.onPrimary(this), Tj.uiBold(this));
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Tj.round(this, Tj.success(this), 20));
            mh.addView(badge, new LinearLayout.LayoutParams(Tj.dp(this, 20), Tj.dp(this, 20)));
            TextView mlbl = Tj.text(this, "علامة الإتقان", 12, Tj.primary(this), Tj.uiBold(this));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mlp.leftMargin = Tj.dp(this, 6);
            mh.addView(mlbl, mlp);
            m.addView(mh);
            TextView mv = Tj.text(this, mastery, 13, Tj.ink(this), Tj.ui(this));
            mv.setPadding(0, Tj.dp(this, 6), 0, 0);
            m.addView(mv);
            body.addView(m);
        }

        JSONObject audioInfo = Curriculum.audioFor(lessonId);
        JSONArray audioEx = audioInfo == null ? null : audioInfo.optJSONArray("examples");
        String audioLine = audioEx != null && audioEx.length() > 0
                ? "الصوت: " + Tj.count(audioEx.length(), "مثال", "مثالين", "أمثلة") + " في خطوة اسمع"
                : "مفيش تسجيل للدرس ده لحد الآن.";
        LinearLayout arow = Tj.row(this);
        arow.setGravity(Gravity.CENTER);
        arow.setPadding(0, Tj.dp(this, 12), 0, 0);
        TextView info = Tj.text(this, "i", 9, Tj.inkSoft(this), Tj.uiBold(this));
        info.setGravity(Gravity.CENTER);
        info.setBackground(Tj.round(this, Tj.alpha(Tj.inkSoft(this), 0.12f), 20));
        arow.addView(info, new LinearLayout.LayoutParams(Tj.dp(this, 14), Tj.dp(this, 14)));
        TextView al = Tj.text(this, audioLine, 11, Tj.alpha(Tj.inkSoft(this), 0.9f), Tj.ui(this));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.leftMargin = Tj.dp(this, 6);
        arow.addView(al, alp);
        // سطر الصوت يقعد في نص المساحة الفاضية بين الكارت والزرار.
        View above = new View(this);
        body.addView(above, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        body.addView(arow);


        JSONArray terms = lesson == null ? null : lesson.optJSONArray("terms");
        if (terms != null && terms.length() > 0) {
            List<String> rest = new ArrayList<>();
            for (int i = 0; i < terms.length(); i++) {
                String nm = terms.optString(i);
                if (nm.length() == 0) continue;
                if (!simple.contains(nm) && !book.contains(nm)) rest.add(nm);
            }
            if (!rest.isEmpty()) {
                body.addView(Tj.spacer(this, 12));
                TextView more = new TextView(this);
                SpannableStringBuilder mb = new SpannableStringBuilder("مصطلحات الدرس: ");
                for (int i = 0; i < rest.size(); i++) {
                    if (i > 0) mb.append("، ");
                    int st = mb.length();
                    mb.append(rest.get(i));
                    mb.setSpan(new TermSpan(rest.get(i)), st, mb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                more.setText(mb);
                more.setTextSize(13);
                more.setTextColor(Tj.inkSoft(this));
                more.setTypeface(Tj.ui(this));
                more.setMovementMethod(LinkMovementMethod.getInstance());
                body.addView(more);
            }
        }
        addNext("شوف في المصحف");
    }

    private String titleOf(String lessonId) {
        org.json.JSONObject l = Curriculum.lesson(lessonId);
        return l == null ? "" : l.optString("title_ar");
    }

    void showTerm(String name) {
        JSONObject t = Curriculum.term(name);
        if (t == null) return;
        LinearLayout c = Tj.col(this);
        c.setPadding(Tj.dp(this, 20), Tj.dp(this, 18), Tj.dp(this, 20), Tj.dp(this, 10));
        c.addView(Tj.text(this, t.optString("term"), 22, Tj.ink(this), Tj.display(this)));
        c.addView(Tj.spacer(this, 10));
        String def = t.optString("simple_ar");
        if (def.length() == 0) {
            def = "الشرح المكتوب للمصطلح ده لسه مش مضاف. المصطلح من درس «"
                    + titleOf(t.optString("lesson")) + "»، وهيتضاف مع مراجعة الشيخ.";
        }
        TextView simple = Tj.text(this, def, 16, Tj.ink(this), Tj.ui(this));
        c.addView(simple);
        String formal = t.optString("formal_ar", "");
        if (formal.length() > 0) {
            TextView f = Tj.text(this, formal, 13, Tj.inkSoft(this), Tj.ui(this));
            f.setPadding(0, Tj.dp(this, 12), 0, 0);
            c.addView(f);
        }
        String src = t.optString("source", "");
        if (src.length() > 0) {
            TextView s = Tj.text(this, "المصدر: " + src, 11, Tj.inkSoft(this), Tj.ui(this));
            s.setPadding(0, Tj.dp(this, 12), 0, 0);
            c.addView(s);
        }
        new AlertDialog.Builder(this).setView(c).setPositiveButton("تم", null).show();
    }

    /* ---------- ٣) شوف في المصحف ---------- */
    private void stepMushaf() {
        body.addView(Tj.text(this, "شوف في المصحف", 13, Tj.primary(this), Tj.uiBold(this)));
        body.addView(Tj.spacer(this, 6));
        final String rule = firstRule();
        final int[] sample = rule == null ? null : sample(rule);

        LinearLayout c = card();
        if (sample == null) {
            c.addView(Tj.text(this, "الدرس ده مالوش مواضع في فهرس التلوين، فمفيش تلوين هنا.",
                    13, Tj.inkSoft(this), Tj.ui(this)));
            body.addView(c);
            addNext("جرّب");
            return;
        }
        TextView q = new TextView(this);
        q.setText(mushaf(sample[0], sample[1], rule, null));
        q.setTextSize(26);
        q.setTextColor(Tj.inkSoft(this));
        q.setTypeface(Tj.quran(this));
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        c.addView(q);
        c.addView(Tj.spacer(this, 8));
        c.addView(Tj.text(this, "الكلام الملوّن هو " + Tj.hukmName(Content.colorKey(rule))
                + " · الباقي رمادي عشان ما يتوهكش", 11, Tj.inkSoft(this), Tj.ui(this)));
        body.addView(c);

        body.addView(Tj.spacer(this, 12));
        TextView all = Tj.text(this, "شوف كل مواضع الحكم", 15, Tj.primary(this), Tj.uiBold(this));
        all.setGravity(Gravity.CENTER);
        all.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
        all.setMinimumHeight(Tj.dp(this, 50));
        all.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(LessonFlowActivity.this, ReaderActivity.class);
                it.putExtra("surah", sample[0]);
                it.putExtra("colorMode", rule);
                startActivity(it);
            }
        });
        body.addView(all);
        addNext("جرّب");
    }

    /* ---------- ٤) جرّب ---------- */
    private void stepTry() {
        body.addView(Tj.text(this, "جرّب", 13, Tj.primary(this), Tj.uiBold(this)));
        body.addView(Tj.spacer(this, 6));

        JSONObject exr = lesson == null ? null : lesson.optJSONObject("exercise");
        if (exr != null) {
            LinearLayout ec = card();
            boolean any = false;
            String[] keys = {"listen", "find_in_mushaf", "answer"};
            String[] heads = {"اسمع", "شوف في المصحف", "جاوب"};
            for (int i = 0; i < keys.length; i++) {
                String v = exr.optString(keys[i], "");
                if (v.length() == 0) continue;
                TextView h = Tj.text(this, heads[i], 12, Tj.primary(this), Tj.uiBold(this));
                h.setPadding(0, Tj.dp(this, any ? 12 : 0), 0, 0);
                ec.addView(h);
                TextView t = Tj.text(this, v, 14, Tj.ink(this), Tj.ui(this));
                t.setPadding(0, Tj.dp(this, 4), 0, 0);
                ec.addView(t);
                any = true;
            }
            if (any) {
                body.addView(ec);
                body.addView(Tj.spacer(this, 12));
            }
        }

        final String rule = firstRule();
        final int[] sample = rule == null ? null : sample(rule);
        LinearLayout c = card();
        if (sample == null) {
            c.addView(Tj.text(this, "الدرس ده مالوش مواضع في فهرس التلوين، فالتمرين هو اللي فوق.",
                    13, Tj.inkSoft(this), Tj.ui(this)));
            body.addView(c);
            addNext("اختبر");
            return;
        }
        c.addView(Tj.text(this, "اضغط على الكلمة اللي فيها " + Tj.hukmName(Content.colorKey(rule)),
                13, Tj.ink(this), Tj.ui(this)));
        c.addView(Tj.spacer(this, 10));

        final TextView fb = Tj.text(this, "", 13, Tj.inkSoft(this), Tj.uiBold(this));

        final TextView q = new TextView(this);
        q.setText(mushaf(sample[0], sample[1], rule, new WordTap() {
            @Override public void onWord(int idx) {
                boolean ok = wordHasRule(sample[0], sample[1], idx, rule);
                fb.setTextColor(ok ? Tj.success(LessonFlowActivity.this) : Tj.accent(LessonFlowActivity.this));
                fb.setText(ok
                        ? "صح! الكلمة دي فيها " + Tj.hukmName(Content.colorKey(rule)) + ". كمّل للاختبار."
                        : "لأ، جرّب كلمة تانية. بص على الحرف اللي جاي بعد الكلمة.");
            }
        }));
        q.setTextSize(26);
        q.setTextColor(Tj.ink(this));
        q.setTypeface(Tj.quran(this));
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        q.setMovementMethod(LinkMovementMethod.getInstance());
        c.addView(q);

        c.addView(Tj.spacer(this, 10));
        c.addView(fb);
        body.addView(c);
        addNext("اختبر");
    }

    /* ---------- ٥) اختبر ---------- */
    private void stepQuiz() {
        body.addView(Tj.text(this, "اختبر", 13, Tj.primary(this), Tj.uiBold(this)));
        body.addView(Tj.spacer(this, 6));

        if (rules.isEmpty()) {
            LinearLayout c = card();
            c.addView(Tj.text(this, "الدرس ده مفاهيمي، مفيش فيه حكم يتلوّن، فمفيش اختبار.", 13, Tj.ink(this), Tj.ui(this)));
            String mastery = lesson == null ? "" : lesson.optString("mastery");
            if (mastery.length() > 0) {
                c.addView(Tj.spacer(this, 10));
                c.addView(Tj.text(this, "علامة الإتقان: " + mastery, 12, Tj.inkSoft(this), Tj.ui(this)));
            }
            c.addView(Tj.spacer(this, 12));
            c.addView(primaryButton("خلّص وارجع للرحلة", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Curriculum.markDone(lessonId);
                    finish();
                }
            }));
            body.addView(c);
            return;
        }

        if (quizAsked >= quizTotal) {
            LinearLayout c = card();
            c.addView(Tj.text(this, "خلصت الدرس", 22, Tj.ink(this), Tj.display(this)));
            c.addView(Tj.spacer(this, 8));
            c.addView(Tj.text(this, "جبت " + ReaderActivity.toArabic(quizRight) + " من "
                    + ReaderActivity.toArabic(quizTotal) + " صح.", 14, Tj.ink(this), Tj.ui(this)));
            c.addView(Tj.spacer(this, 12));
            c.addView(primaryButton("خلّص وارجع للرحلة", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Curriculum.markDone(lessonId);
                    finish();
                }
            }));
            body.addView(c);
            return;
        }

        buildQuestion();
    }

    private void buildQuestion() {
        qAnswered = false;
        qOptions.clear();
        quizAsked++;

        JSONArray ps = null;
        JSONArray pick = null;
        String text = null;
        int s = 0, a = 0;
        for (int t = 0; t < 300; t++) {
            s = 1 + rnd.nextInt(114);
            int n = Content.surahAyat(s);
            if (n <= 0) continue;
            a = 1 + rnd.nextInt(n);
            if (Curriculum.isReviewAyah(s, a)) continue;
            ps = Content.positions(s, a);
            if (ps == null || ps.length() == 0) { ps = null; continue; }
            JSONArray cand = ps.optJSONArray(rnd.nextInt(ps.length()));
            if (cand == null || cand.length() < 5) continue;
            String rule = cand.optString(0);
            if (!rules.isEmpty() && !rules.contains(rule)) continue;
            text = Content.ayah(s, a);
            if (a == 1 && s != 1 && s != 9) {
                String bs = Content.ayah(1, 1);
                if (text.startsWith(bs)) text = text.substring(bs.length()).trim();
            }
            int[] rng = wordSpan(text, cand.optInt(1));
            if (rng == null || !isWord(text, rng[0], rng[1])) continue;
            pick = cand;
            break;
        }

        LinearLayout c = card();
        if (pick == null) {
            c.addView(Tj.text(this, "مفيش أسئلة كفاية للدرس ده.", 13, Tj.inkSoft(this), Tj.ui(this)));
            body.addView(c);
            return;
        }
        qRule = pick.optString(0);
        int qWord = pick.optInt(1);

        c.addView(Tj.text(this, "سؤال " + ReaderActivity.toArabic(quizAsked) + " من "
                + ReaderActivity.toArabic(quizTotal), 12, Tj.inkSoft(this), Tj.ui(this)));
        c.addView(Tj.spacer(this, 8));

        SpannableStringBuilder sb = new SpannableStringBuilder(text);
        int[] rng = wordSpan(text, qWord);
        if (rng != null && rng[1] > rng[0]) {
            sb.setSpan(new UnderlineSpan(), rng[0], rng[1], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(Tj.accent(this)), rng[0], rng[1], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new StyleSpan(Typeface.BOLD), rng[0], rng[1], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView q = new TextView(this);
        q.setText(sb, TextView.BufferType.SPANNABLE);
        q.setTextSize(26);
        q.setTextColor(Tj.ink(this));
        q.setTypeface(Tj.quran(this));
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        c.addView(q);
        c.addView(Tj.spacer(this, 6));
        c.addView(Tj.text(this, "إيه الحكم في الكلمة اللي تحتها خط؟ · سورة "
                + Content.surahName(s) + " آية " + ReaderActivity.toArabic(a), 11, Tj.inkSoft(this), Tj.ui(this)));
        c.addView(Tj.spacer(this, 10));

        List<String> pool = new ArrayList<>();
        for (String r : Content.ruleMap().keySet()) {
            if (!r.equals(qRule)) pool.add(r);
        }
        Collections.shuffle(pool, rnd);
        qOptions.add(qRule);
        for (int i = 0; i < 3 && i < pool.size(); i++) qOptions.add(pool.get(i));
        Collections.shuffle(qOptions, rnd);

        for (final String id : qOptions) {
            TextView b = Tj.text(this, ReaderActivity.ruleLabel(id), 14, Tj.ink(this), Tj.ui(this));
            b.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
            b.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            b.setMinimumHeight(Tj.dp(this, 48));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { answer(id); }
            });
            c.addView(b);
            c.addView(Tj.spacer(this, 8));
        }

        qFeedback = Tj.text(this, "", 13, Tj.inkSoft(this), Tj.uiBold(this));
        c.addView(qFeedback);
        body.addView(c);
    }

    private void answer(String id) {
        if (qAnswered) return;
        qAnswered = true;
        boolean right = id.equals(qRule);
        if (right) quizRight++;
        qFeedback.setTextColor(right ? Tj.success(this) : Tj.accent(this));
        qFeedback.setText(right
                ? "صح. " + ReaderActivity.ruleLabel(qRule)
                : "غلط. الصح: " + ReaderActivity.ruleLabel(qRule));

        TextView nb = primaryButton(quizAsked >= quizTotal ? "شوف النتيجة" : "سؤال تاني",
                new View.OnClickListener() {
                    @Override public void onClick(View v) { renderStep(); }
                });
        body.addView(Tj.spacer(this, 10));
        body.addView(nb);
    }

    /* ---------- أدوات ---------- */

    private interface WordTap { void onWord(int wordIndex); }

    /** أول آية فيها موضع للحكم (مع كاش). */
    static int[] sample(String rule) {
        int[] hit = SAMPLES.get(rule);
        if (hit != null) return hit;
        for (int s = 1; s <= 114; s++) {
            int n = Content.surahAyat(s);
            for (int a = 1; a <= n; a++) {
                if (Curriculum.isReviewAyah(s, a)) continue;
                JSONArray ps = Content.positions(s, a);
                if (ps == null) continue;
                for (int i = 0; i < ps.length(); i++) {
                    JSONArray p = ps.optJSONArray(i);
                    if (p != null && rule.equals(p.optString(0))) {
                        int[] v = new int[]{s, a};
                        SAMPLES.put(rule, v);
                        return v;
                    }
                }
            }
        }
        return null;
    }

    static int[] wordSpan(String a, int index) {
        int n = a.length(), wc = 0, k = 0;
        while (k < n) {
            while (k < n && Character.isWhitespace(a.charAt(k))) k++;
            if (k >= n) break;
            int s = k;
            while (k < n && !Character.isWhitespace(a.charAt(k))) k++;
            if (wc == index) return new int[]{s, k};
            wc++;
        }
        return null;
    }

    private static boolean isWord(String a, int from, int to) {
        if (to - from < 3) return false;
        int letters = 0;
        for (int i = from; i < to; i++) {
            char c = a.charAt(i);
            if (c >= 0x0621 && c <= 0x064A) letters++;
        }
        return letters >= 2;
    }

    private boolean wordHasRule(int surah, int ayah, int wordIndex, String rule) {
        String a = Content.ayah(surah, ayah);
        if (surah != 1 && ayah == 1) {
            String bs = Content.ayah(1, 1);
            if (a.startsWith(bs)) a = a.substring(bs.length());
        }
        int[] rng = wordSpan(a, wordIndex);
        if (rng == null) return false;
        JSONArray ps = Content.positions(surah, ayah);
        if (ps == null) return false;
        for (int i = 0; i < ps.length(); i++) {
            JSONArray p = ps.optJSONArray(i);
            if (p == null || p.length() < 5 || !rule.equals(p.optString(0))) continue;
            int st = p.optInt(3);
            if (st >= rng[0] && st < rng[1]) return true;
        }
        return false;
    }

    /** آية بكلمات ملوّنة بحكم الدرس، مع إمكانية الضغط على الكلمات. */
    private CharSequence mushaf(int surah, int ayah, String rule, WordTap tap) {
        String a = Content.ayah(surah, ayah);
        if (surah != 1 && ayah == 1) {
            String bs = Content.ayah(1, 1);
            if (a.startsWith(bs)) a = a.substring(bs.length());
        }
        int alen = a.length();
        int[] ws = new int[alen + 1];
        int[] we = new int[alen + 1];
        int wc = 0, k = 0;
        while (k < alen) {
            while (k < alen && Character.isWhitespace(a.charAt(k))) k++;
            if (k >= alen) break;
            int s0 = k;
            while (k < alen && !Character.isWhitespace(a.charAt(k))) k++;
            ws[wc] = s0;
            we[wc] = k;
            wc++;
        }
        Set<Integer> hit = new HashSet<>();
        JSONArray ps = Content.positions(surah, ayah);
        if (ps != null && rule != null) {
            for (int i = 0; i < ps.length(); i++) {
                JSONArray p = ps.optJSONArray(i);
                if (p == null || p.length() < 5 || !rule.equals(p.optString(0))) continue;
                int st = p.optInt(3);
                for (int q = 0; q < wc; q++) {
                    if (st >= ws[q] && st < we[q]) { hit.add(q); break; }
                }
            }
        }
        SpannableStringBuilder sb = new SpannableStringBuilder();
        for (int q = 0; q < wc; q++) {
            if (q > 0) sb.append(' ');
            int base = sb.length();
            sb.append(a, ws[q], we[q]);
            if (hit.contains(q)) {
                int col = Tj.hukm(this, Content.colorKey(rule));
                sb.setSpan(new ForegroundColorSpan(col), base, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new StyleSpan(Typeface.BOLD), base, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (tap != null) {
                final int wi = q;
                sb.setSpan(new ClickableSpan() {
                    @Override public void onClick(View widget) { tap.onWord(wi); }
                    @Override public void updateDrawState(TextPaint ds) { }
                }, base, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return sb;
    }
}
