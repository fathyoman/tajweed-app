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
                13, Tj.inkSoft(this), Tj.ui(this)));
        TextView t = Tj.text(this, lesson == null ? "الدرس" : lesson.optString("title_ar"), 22, Tj.ink(this), Tj.display(this));
        hc.addView(t);
        head.addView(hc);
        root.addView(head);
        root.addView(Tj.spacer(this, 10));

        stepBar = Tj.row(this);
        root.addView(stepBar);
        root.addView(Tj.spacer(this, 14));

        body = Tj.col(this);
        root.addView(body);

        if (getIntent().hasExtra("step")) step = Math.max(0, Math.min(4, getIntent().getIntExtra("step", 0)));
        renderStep();
        final String demoTerm = getIntent().getStringExtra("term");
        if (demoTerm != null) {
            root.post(new Runnable() {
                @Override public void run() { showTerm(demoTerm); }
            });
        }
        LinearLayout screen = Tj.col(this);
        screen.addView(scroll(root), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        bottomBar = Tj.col(this);
        bottomBar.setBackgroundColor(Tj.paper(this));
        bottomBar.setPadding(Tj.dp(this, 16), Tj.dp(this, 10), Tj.dp(this, 16), Tj.dp(this, 10));
        bottomBar.setVisibility(View.GONE);
        screen.addView(bottomBar);
        renderStep();
        return screen;
    }

    private void renderStep() {
        if (body == null) return;
        body.removeAllViews();
        setPrimary(null, null);
        JSONObject examTopic = ExamPath.topicOf(lessonId);
        if (examTopic != null) {
            String pages = examTopic.optString("pages_ar");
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
    }

    private void drawStepBar() {
        stepBar.removeAllViews();
        for (int i = 0; i < STEP_NAMES.length; i++) {
            final int idx = i;
            LinearLayout col = Tj.col(this);
            View seg = new View(this);
            int c = i <= step ? Tj.primary(this) : Tj.surfAlt(this);
            seg.setBackground(Tj.round(this, c, 6));
            col.addView(seg, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Tj.dp(this, 4)));
            TextView name = Tj.text(this, STEP_NAMES[i], 12,
                    i <= step ? Tj.primary(this) : Tj.inkSoft(this),
                    i == step ? Tj.uiBold(this) : Tj.ui(this));
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, Tj.dp(this, 6), 0, 0);
            col.addView(name);
            col.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (idx <= step) { step = idx; renderStep(); }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Tj.dp(this, 3);
            lp.rightMargin = Tj.dp(this, 3);
            stepBar.addView(col, lp);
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
        setPrimary(label, new View.OnClickListener() {
            @Override public void onClick(View v) { next(); }
        });
    }

    /** الزرار الأساسي في شريط سفلي ثابت، بيتغيّر مع كل خطوة. */
    private void setPrimary(String label, View.OnClickListener l) {
        if (bottomBar == null) return;
        bottomBar.removeAllViews();
        if (label == null) { bottomBar.setVisibility(View.GONE); return; }
        TextView b = primaryButton(label, l);
        bottomBar.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Tj.dp(this, 56)));
        bottomBar.setVisibility(View.VISIBLE);
    }

    private LinearLayout card() {
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.round(this, Tj.surface(this), 18));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        return c;
    }

    /** كلمة من مصطلحات الدرس تتعلّم داخل النص بخط منقّط وتفتح ورقة المصطلح. */
    private class TermSpan extends ClickableSpan {
        private final String term;
        TermSpan(String term) { this.term = term; }
        @Override public void onClick(View w) { showTerm(term); }
        @Override public void updateDrawState(TextPaint tp) {
            super.updateDrawState(tp);
            tp.setColor(Tj.primary(LessonFlowActivity.this));
            tp.setUnderlineText(true);
            tp.setPathEffect(new android.graphics.DashPathEffect(new float[]{2f, 3f}, 0f));
        }
    }

    private CharSequence withTerms(String text) {
        JSONArray terms = lesson == null ? null : lesson.optJSONArray("terms");
        if (terms != null && terms.length() > 0) {
            StringBuilder rest = new StringBuilder();
            for (int i = 0; i < terms.length(); i++) {
                String name = terms.optString(i);
                if (name.length() == 0) continue;
                if (goal.contains(name) || simple.contains(name) || book.contains(name)) continue;
                if (rest.length() > 0) rest.append(" · ");
                rest.append(name);
            }
            if (rest.length() > 0) {
                body.addView(Tj.spacer(this, 12));
                body.addView(Tj.text(this, "مصطلحات الدرس: " + rest, 13, Tj.inkSoft(this), Tj.ui(this)));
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
            body.addView(c);
            setPrimary("خلّص وارجع للرحلة", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Curriculum.markDone(lessonId);
                    finish();
                }
            });
            return;
        }

        if (quizAsked >= quizTotal) {
            LinearLayout c = card();
            c.addView(Tj.text(this, "خلصت الدرس", 22, Tj.ink(this), Tj.display(this)));
            c.addView(Tj.spacer(this, 8));
            c.addView(Tj.text(this, "جبت " + ReaderActivity.toArabic(quizRight) + " من "
                    + ReaderActivity.toArabic(quizTotal) + " صح.", 14, Tj.ink(this), Tj.ui(this)));
            body.addView(c);
            setPrimary("خلّص وارجع للرحلة", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Curriculum.markDone(lessonId);
                    finish();
                }
            });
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
