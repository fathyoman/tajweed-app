package com.fathyoman.tajweed;

import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** التقدّم والاختبار: نتيجة المستخدم، واختبار قصير من مواضع الفهرس نفسه. */
public class ProgressActivity extends BaseActivity {

    private final Random rnd = new Random();
    private LinearLayout scoreBox;
    private LinearLayout quizBox;
    private TextView feedback;
    private boolean answered;

    private int qSurah, qAyah, qWord;
    private String qRule;
    private final List<String> options = new ArrayList<>();

    @Override protected String title() { return "التقدّم والاختبار"; }
    @Override protected boolean isInner() { return true; }

    @Override protected View content() {
        LinearLayout root = Tj.col(this);
        scoreBox = Tj.col(this);
        root.addView(scoreBox);
        root.addView(Tj.spacer(this, 12));
        quizBox = Tj.col(this);
        root.addView(quizBox);
        drawScore();
        newQuestion();
        if (getIntent().hasExtra("demoAnswer") && !options.isEmpty()) answer(options.get(0));
        return scroll(root);
    }

    private int ok(String rule) { return Tj.prefs().getInt("qOk_" + rule, 0); }
    private int bad(String rule) { return Tj.prefs().getInt("qBad_" + rule, 0); }

    private void drawScore() {
        scoreBox.removeAllViews();
        int correct = 0, total = 0;
        List<String> mastered = new ArrayList<>();
        List<String> review = new ArrayList<>();
        for (String id : Content.ruleMap().keySet()) {
            correct += ok(id);
            total += ok(id) + bad(id);
            if (ok(id) >= 3 && bad(id) == 0) mastered.add(id);
            if (bad(id) > 0) review.add(id);
        }

        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        card.addView(Tj.text(this, "نتيجتك", 18, Tj.ink(this), Tj.display(this)));
        card.addView(Tj.spacer(this, 8));

        LinearLayout nums = Tj.row(this);
        nums.setGravity(Gravity.CENTER);
        nums.addView(statBox("صح", MainActivity.format(correct)), weight());
        nums.addView(Tj.spacer(this, 1));
        nums.addView(statBox("أسئلة", MainActivity.format(total)), weight());
        nums.addView(Tj.spacer(this, 1));
        int pct = total == 0 ? 0 : Math.round(correct * 100f / total);
        nums.addView(statBox("النسبة", MainActivity.format(pct) + "٪"), weight());
        card.addView(nums);

        if (!mastered.isEmpty()) {
            card.addView(Tj.spacer(this, 12));
            card.addView(Tj.text(this, "أحكام اتقنتها", 13, Tj.ink(this), Tj.uiBold(this)));
            card.addView(chips(mastered, Tj.success(this)));
        }
        if (!review.isEmpty()) {
            card.addView(Tj.spacer(this, 12));
            card.addView(Tj.text(this, "تحتاج مراجعة", 13, Tj.ink(this), Tj.uiBold(this)));
            card.addView(chips(review, Tj.accent(this)));
        }
        if (mastered.isEmpty() && review.isEmpty()) {
            card.addView(Tj.spacer(this, 8));
            card.addView(Tj.text(this, "لسه مفيش إجابات. جاوب شوية أسئلة وهنا يظهر تقدّمك.",
                    12, Tj.inkSoft(this), Tj.ui(this)));
        }
        scoreBox.addView(card);
    }

    private View statBox(String label, String value) {
        LinearLayout c = Tj.col(this);
        c.setGravity(Gravity.CENTER);
        TextView v = Tj.text(this, value, 22, Tj.primary(this), Tj.display(this));
        v.setGravity(Gravity.CENTER);
        TextView l = Tj.text(this, label, 11, Tj.inkSoft(this), Tj.ui(this));
        l.setGravity(Gravity.CENTER);
        c.addView(v);
        c.addView(l);
        return c;
    }

    private View chips(List<String> ids, int colour) {
        LinearLayout wrap = Tj.col(this);
        LinearLayout row = Tj.row(this);
        row.setPadding(0, Tj.dp(this, 6), 0, 0);
        int count = 0;
        for (String id : ids) {
            if (count > 0 && count % 3 == 0) {
                wrap.addView(row);
                row = Tj.row(this);
                row.setPadding(0, Tj.dp(this, 6), 0, 0);
            }
            LinearLayout chip = Tj.row(this);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setBackground(Tj.card(this));
            chip.setPadding(Tj.dp(this, 8), Tj.dp(this, 5), Tj.dp(this, 8), Tj.dp(this, 5));
            View dot = new View(this);
            dot.setBackground(Tj.round(this, colour, 4));
            chip.addView(dot, new LinearLayout.LayoutParams(Tj.dp(this, 8), Tj.dp(this, 8)));
            TextView label = Tj.text(this, ReaderActivity.ruleLabel(id), 11, Tj.inkSoft(this), Tj.ui(this));
            label.setPadding(Tj.dp(this, 4), 0, 0, 0);
            chip.addView(label);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Tj.dp(this, 4);
            lp.rightMargin = Tj.dp(this, 4);
            row.addView(chip, lp);
            count++;
        }
        wrap.addView(row);
        return wrap;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private void newQuestion() {
        answered = false;
        options.clear();
        quizBox.removeAllViews();

        JSONArray ps = null;
        JSONArray pick = null;
        for (int t = 0; t < 200; t++) {
            qSurah = 1 + rnd.nextInt(114);
            int n = Content.surahAyat(qSurah);
            if (n <= 0) continue;
            qAyah = 1 + rnd.nextInt(n);
            ps = Content.positions(qSurah, qAyah);
            if (ps == null || ps.length() == 0) { ps = null; continue; }
            JSONArray cand = ps.optJSONArray(rnd.nextInt(ps.length()));
            if (cand == null || cand.length() < 5) continue;
            int wi = cand.optInt(1);
            String txt = Content.ayah(qSurah, qAyah);
            int[] rng = wordSpan(txt, wi);
            // ask about a real word, never a lone mark or a single letter
            if (rng == null || !isWord(txt, rng[0], rng[1])) continue;
            pick = cand;
            break;
        }
        ps = pick == null ? null : ps;

        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        card.addView(Tj.text(this, "اختبار سريع", 18, Tj.ink(this), Tj.display(this)));
        card.addView(Tj.spacer(this, 4));
        card.addView(Tj.text(this, "إيه الحكم في الكلمة اللي تحتها خط؟", 12, Tj.inkSoft(this), Tj.ui(this)));
        card.addView(Tj.spacer(this, 12));

        if (ps == null) {
            card.addView(Tj.text(this, "مفيش مواضع متاحة للاختبار", 13, Tj.ink(this), Tj.ui(this)));
            quizBox.addView(card);
            return;
        }

        JSONArray p = pick;
        qRule = p.optString(0);
        qWord = p.optInt(1);

        String ayahText = Content.ayah(qSurah, qAyah);
        SpannableStringBuilder sb = new SpannableStringBuilder(ayahText);
        int[] span = wordSpan(ayahText, qWord);
        if (span != null && span[1] > span[0]) {
            sb.setSpan(new ForegroundColorSpan(Tj.accent(this)), span[0], span[1],
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new UnderlineSpan(), span[0], span[1],
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new StyleSpan(Typeface.BOLD), span[0], span[1],
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView q = new TextView(this);
        q.setText(sb, TextView.BufferType.SPANNABLE);
        q.setTextSize(26);
        q.setTextColor(Tj.ink(this));
        q.setTypeface(Tj.quran(this));
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        q.setLineSpacing(0f, 1.5f);
        card.addView(q);
        card.addView(Tj.spacer(this, 6));
        card.addView(Tj.text(this, "سورة " + Content.surahName(qSurah) + " · آية "
                + ReaderActivity.toArabic(qAyah), 11, Tj.inkSoft(this), Tj.ui(this)));
        card.addView(Tj.spacer(this, 12));

        List<String> pool = new ArrayList<>(Content.ruleMap().keySet());
        pool.remove(qRule);
        Collections.shuffle(pool, rnd);
        options.add(qRule);
        for (int i = 0; i < 3 && i < pool.size(); i++) options.add(pool.get(i));
        Collections.shuffle(options, rnd);

        for (final String id : options) {
            TextView b = Tj.text(this, ReaderActivity.ruleLabel(id), 14, Tj.ink(this), Tj.ui(this));
            b.setBackground(Tj.card(this));
            b.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            b.setMinimumHeight(Tj.dp(this, 48));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { answer(id); }
            });
            card.addView(b);
            card.addView(Tj.spacer(this, 8));
        }

        feedback = Tj.text(this, "", 13, Tj.inkSoft(this), Tj.uiBold(this));
        feedback.setPadding(0, Tj.dp(this, 6), 0, 0);
        card.addView(feedback);
        quizBox.addView(card);
    }

    private void answer(String id) {
        if (answered) return;
        answered = true;
        boolean right = id.equals(qRule);
        String key = right ? "qOk_" : "qBad_";
        Tj.prefs().edit().putInt(key + qRule, Tj.prefs().getInt(key + qRule, 0) + 1).apply();

        feedback.setTextColor(right ? Tj.success(this) : Tj.accent(this));
        feedback.setText(right
                ? "صح. الحكم: " + ReaderActivity.ruleLabel(qRule)
                : "غلط. الحكم الصحيح: " + ReaderActivity.ruleLabel(qRule));

        TextView next = Tj.text(this, "سؤال تاني", 15, Tj.primary(this), Tj.uiBold(this));
        next.setGravity(Gravity.CENTER);
        next.setBackground(Tj.card(this));
        next.setMinimumHeight(Tj.dp(this, 48));
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawScore();
                newQuestion();
            }
        });
        quizBox.addView(Tj.spacer(this, 8));
        quizBox.addView(next);
    }

    /** A highlight target must be a real word: 3+ characters and at least 2 letters. */
    private static boolean isWord(String a, int from, int to) {
        if (to - from < 3) return false;
        int letters = 0;
        for (int i = from; i < to; i++) {
            char c = a.charAt(i);
            if (c >= 0x0621 && c <= 0x064A) letters++;
        }
        return letters >= 2;
    }

    /** Character range of word #index (0-based) inside an ayah. */
    private static int[] wordSpan(String a, int index) {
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
    }
