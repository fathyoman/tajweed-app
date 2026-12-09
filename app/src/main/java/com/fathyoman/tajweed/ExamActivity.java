package com.fathyoman.tajweed;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * الاختبار التجريبي: أسئلة مولّدة من فهرس المواضع، نتيجة لكل محطة، وأضعف محطة.
 * عقد الأسئلة والتقرير في القسم (هـ) من مواصفات الواجهة.
 */
public class ExamActivity extends BaseActivity {

    private LinearLayout holder;
    private List<ExamGen.Station> stations = new ArrayList<>();
    private List<ExamGen.Q> flat = new ArrayList<>();
    private List<Integer> answers = new ArrayList<>(); // -1 = مش متجاوب
    private int index = 0;
    private long seed;
    private boolean shown = false;
    private long endsAt = 0;                  // 0 = مفيش مؤقت
    private android.os.Handler ticker;
    private TextView timerView;

    @Override protected String title() { return "الاختبار التجريبي"; }

    @Override protected boolean isInner() { return true; }

    @Override protected View content() {
        Curriculum.load(this);
        ExamPath.load(this);
        holder = Tj.col(this);
        if (!shown) {
            shown = true;
            start();
            // اختصار للقطات الشاشة في الـCI بس: demo=q يفتح أول سؤال، demo=result يعرض نتيجة.
            String demo = getIntent().getStringExtra("demo");
            if ("q".equals(demo)) {
                renderQuestion();
            } else if ("result".equals(demo)) {
                for (int i = 0; i < answers.size(); i++) answers.set(i, i % 4 == 0 ? 0 : (i % 7 == 0 ? -1 : 1));
                index = flat.size();
                renderResult();
            }
        }
        return scroll(holder);
    }

    private void start() {
        seed = System.currentTimeMillis();
        String weak = lastWeak();
        stations = ExamGen.generate(seed, weak, 2);
        flat.clear();
        answers.clear();
        for (ExamGen.Station st : stations) {
            for (ExamGen.Q q : st.questions) {
                flat.add(q);
                answers.add(-1);
            }
        }
        index = 0;
        renderIntro();
    }

    private String lastWeak() {
        try {
            JSONObject a = lastAttempt();
            return a == null ? "" : a.optString("weak", "");
        } catch (Exception e) {
            return "";
        }
    }

    private JSONObject lastAttempt() {
        android.content.SharedPreferences p = Tj.prefs();
        if (p == null) return null;
        String raw = p.getString("examAttempts", "");
        if (raw.length() == 0) return null;
        try {
            JSONArray arr = new JSONArray(raw);
            return arr.length() == 0 ? null : arr.optJSONObject(0);
        } catch (Exception e) {
            return null;
        }
    }

    /* ---------- المؤقت الاختياري (15 دقيقة) ---------- */

    private boolean timerOn() {
        return Tj.prefs() != null && Tj.prefs().getBoolean("examTimer", false);
    }

    private void startTimer() {
        stopTimer();
        if (!timerOn()) { endsAt = 0; return; }
        endsAt = System.currentTimeMillis() + 15L * 60L * 1000L;
        ticker = new android.os.Handler(android.os.Looper.getMainLooper());
        ticker.post(new Runnable() {
            @Override public void run() {
                if (endsAt == 0) return;
                long left = endsAt - System.currentTimeMillis();
                if (left <= 0) {
                    endsAt = 0;
                    index = flat.size();
                    renderResult();
                    return;
                }
                if (timerView != null) timerView.setText(clock(left));
                if (ticker != null) ticker.postDelayed(this, 1000);
            }
        });
    }

    private void stopTimer() {
        endsAt = 0;
        if (ticker != null) {
            ticker.removeCallbacksAndMessages(null);
            ticker = null;
        }
    }

    private static String clock(long ms) {
        long total = Math.max(0, ms / 1000);
        long m = total / 60, sec = total % 60;
        return m + ":" + (sec < 10 ? "0" + sec : "" + sec);
    }

    @Override protected void onDestroy() {
        stopTimer();
        super.onDestroy();
    }

    /* ---------- شاشة أول الاختبار ---------- */

    private void renderIntro() {
        holder.removeAllViews();
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        c.addView(Tj.text(this, "الاختبار ده على التجويد بس", 15, Tj.ink(this), Tj.uiBold(this)));
        c.addView(Tj.spacer(this, 6));
        c.addView(Tj.text(this, "الأسئلة بتتولّد من فهرس مواضع الأحكام. التفسير مالوش أسئلة، فمش داخل في التقييم.",
                13, Tj.inkSoft(this), Tj.ui(this)));
        c.addView(Tj.spacer(this, 10));
        int n = flat.size();
        int stationsCount = 0;
        for (ExamGen.Station st : stations) if (!st.questions.isEmpty()) stationsCount++;
        c.addView(Tj.text(this, Tj.countAcc(n, "سؤال", "سؤالين", "أسئلة") + " على "
                + Tj.count(stationsCount, "محطة", "محطتين", "محطات") + ". بدون وقت، وتقدر تسيب أي سؤال.", 13,
                Tj.ink(this), Tj.ui(this)));
        holder.addView(c);
        holder.addView(Tj.spacer(this, 12));
        holder.addView(primary("ابدأ الاختبار", new View.OnClickListener() {
            @Override public void onClick(View v) { startTimer(); renderQuestion(); }
        }));
        holder.addView(Tj.spacer(this, 10));
        final boolean on = timerOn();
        TextView tgl = Tj.text(this, (on ? "✓ " : "") + "مؤقت 15 دقيقة", 13,
                on ? Tj.onPrimary(this) : Tj.inkSoft(this), on ? Tj.uiBold(this) : Tj.ui(this));
        tgl.setGravity(Gravity.CENTER);
        tgl.setBackground(on ? Tj.pill(this, Tj.primary(this)) : Tj.round(this, Tj.surfAlt(this), 999));
        tgl.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
        tgl.setMinimumHeight(Tj.dp(this, 44));
        tgl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Tj.prefs().edit().putBoolean("examTimer", !on).apply();
                renderIntro();
            }
        });
        holder.addView(tgl);

        List<ExamGen.Station> skipped = new ArrayList<>();
        for (ExamGen.Station st : stations) if (!st.enough) skipped.add(st);
        if (!skipped.isEmpty()) {
            holder.addView(Tj.spacer(this, 14));
            LinearLayout sc = Tj.col(this);
            sc.setBackground(Tj.card(this));
            sc.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            for (ExamGen.Station st : skipped) {
                TextView r = Tj.text(this, "مفيش أسئلة كفاية في المحطة دي: " + st.title, 12, Tj.inkSoft(this), Tj.ui(this));
                sc.addView(r);
            }
            holder.addView(sc);
        }
    }

    /* ---------- سؤال ---------- */

    private void renderQuestion() {
        holder.removeAllViews();
        if (index >= flat.size()) { renderResult(); return; }
        final ExamGen.Q q = flat.get(index);

        LinearLayout head = Tj.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView chip = Tj.text(this, q.stationTitle, 11, Tj.primary(this), Tj.uiBold(this));
        chip.setBackground(Tj.pill(this, Tj.alpha(Tj.primary(this), 0.12f)));
        chip.setPadding(Tj.dp(this, 10), Tj.dp(this, 4), Tj.dp(this, 10), Tj.dp(this, 4));
        head.addView(chip);
        TextView counter = Tj.text(this, "سؤال " + ReaderActivity.toArabic(index + 1) + " من "
                + ReaderActivity.toArabic(flat.size()), 11, Tj.inkSoft(this), Tj.ui(this));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.rightMargin = Tj.dp(this, 8);
        head.addView(counter, clp);
        timerView = null;
        if (endsAt > 0) {
            timerView = Tj.text(this, clock(endsAt - System.currentTimeMillis()), 12, Tj.primary(this), Tj.uiBold(this));
            head.addView(timerView);
        }
        holder.addView(head);
        holder.addView(Tj.spacer(this, 10));

        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));

        if (q.type == ExamGen.TRUE_FALSE) {
            c.addView(Tj.text(this, q.statement, 17, Tj.ink(this), Tj.ui(this)));
        } else if (q.type == ExamGen.WHICH_WORD) {
            c.addView(Tj.text(this, "أي كلمة فيها " + ReaderActivity.ruleLabel(q.rule) + "؟", 16, Tj.ink(this), Tj.uiBold(this)));
            c.addView(Tj.spacer(this, 8));
            TextView a = Tj.text(this, q.ayahText, 22, Tj.ink(this), Tj.quran(this));
            a.setTextDirection(View.TEXT_DIRECTION_RTL);
            c.addView(a);
        } else {
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(q.ayahText);
            if (q.underline != null && q.underline[1] > q.underline[0]) {
                sb.setSpan(new android.text.style.UnderlineSpan(), q.underline[0], q.underline[1],
                        android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                        q.underline[0], q.underline[1], android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            TextView a = new TextView(this);
            a.setText(sb, TextView.BufferType.SPANNABLE);
            a.setTextSize(22);
            a.setTextColor(Tj.ink(this));
            a.setTypeface(Tj.quran(this));
            a.setTextDirection(View.TEXT_DIRECTION_RTL);
            c.addView(a);
            c.addView(Tj.spacer(this, 8));
            c.addView(Tj.text(this, "إيه الحكم في الكلمة اللي تحتها خط؟", 12, Tj.inkSoft(this), Tj.ui(this)));
        }
        holder.addView(c);
        holder.addView(Tj.spacer(this, 10));

        final TextView feedback = Tj.text(this, "", 13, Tj.inkSoft(this), Tj.uiBold(this));
        for (int i = 0; i < q.options.length; i++) {
            final int oi = i;
            TextView b = Tj.text(this, q.options[i], q.type == ExamGen.WHICH_WORD ? 20 : 14,
                    Tj.ink(this), q.type == ExamGen.WHICH_WORD ? Tj.quran(this) : Tj.ui(this));
            b.setGravity(q.type == ExamGen.WHICH_WORD ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
            b.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
            b.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            b.setMinimumHeight(Tj.dp(this, 48));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (answers.get(index) >= 0) return;
                    answers.set(index, oi == q.correct ? 1 : 0);
                    renderQuestion();
                }
            });
            holder.addView(b);
            holder.addView(Tj.spacer(this, 8));
        }
        if (answers.get(index) >= 0) {
            boolean right = answers.get(index) == 1;
            feedback.setTextColor(right ? Tj.success(this) : Tj.accent(this));
            feedback.setText(right ? "صح" : "لأ · الصح: " + q.correctText());
        }
        holder.addView(feedback);
        holder.addView(Tj.spacer(this, 10));

        if (answers.get(index) >= 0) {
            holder.addView(primary(index + 1 >= flat.size() ? "شوف النتيجة" : "السؤال اللي بعده",
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { index++; renderQuestion(); }
                    }));
        } else {
            TextView skip = Tj.text(this, "سيبه وكمّل", 14, Tj.inkSoft(this), Tj.ui(this));
            skip.setGravity(Gravity.CENTER);
            skip.setMinimumHeight(Tj.dp(this, 44));
            skip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { index++; renderQuestion(); }
            });
            holder.addView(skip);
        }
    }

    /* ---------- النتيجة ---------- */

    private void renderResult() {
        stopTimer();
        holder.removeAllViews();
        LinearLayout head = Tj.col(this);
        head.addView(Tj.text(this, "النتيجة", 24, Tj.ink(this), Tj.display(this)));
        int right = 0, wrong = 0, blank = 0;
        for (int a : answers) {
            if (a == 1) right++;
            else if (a == 0) wrong++;
            else blank++;
        }
        int pct = (right + wrong) == 0 ? 0 : Math.round(100f * right / (right + wrong));
        head.addView(Tj.spacer(this, 6));
        head.addView(Tj.text(this, pct + "% · " + right + " صح · " + wrong + " غلط"
                + (blank > 0 ? " · " + blank + " مش متجاوب" : ""), 13, Tj.inkSoft(this), Tj.ui(this)));
        holder.addView(head);
        holder.addView(Tj.spacer(this, 12));

        String weakestId = "";
        int weakestPct = 101;
        for (ExamGen.Station st : stations) {
            LinearLayout row = Tj.col(this);
            row.setBackground(Tj.card(this));
            row.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            row.addView(Tj.text(this, st.title, 15, Tj.ink(this), Tj.uiBold(this)));
            if (!st.enough || st.questions.isEmpty()) {
                row.addView(Tj.text(this, "مفيش أسئلة كفاية في المحطة دي", 12, Tj.inkSoft(this), Tj.ui(this)));
                holder.addView(row);
                holder.addView(Tj.spacer(this, 8));
                continue;
            }
            int r = 0, w = 0, u = 0;
            for (int i = 0; i < flat.size(); i++) {
                ExamGen.Q q = flat.get(i);
                if (!st.id.equals(q.stationId)) continue;
                int a = answers.get(i);
                if (a == 1) r++;
                else if (a == 0) w++;
                else u++;
            }
            int p = (r + w) == 0 ? 0 : Math.round(100f * r / (r + w));
            row.addView(Tj.text(this, p + "% · " + r + " صح · " + w + " غلط"
                    + (u > 0 ? " · " + u + " مش متجاوب" : ""), 12, Tj.inkSoft(this), Tj.ui(this)));
            if (r + w > 0 && p < weakestPct) { weakestPct = p; weakestId = st.id; }
            holder.addView(row);
            holder.addView(Tj.spacer(this, 8));
        }

        String weakTitle = "";
        for (ExamGen.Station st : stations) if (st.id.equals(weakestId)) weakTitle = st.title;
        holder.addView(Tj.spacer(this, 4));
        if (weakTitle.length() > 0) {
            holder.addView(Tj.text(this, "أضعف محطة: " + weakTitle, 14, Tj.ink(this), Tj.uiBold(this)));
            holder.addView(Tj.spacer(this, 10));
            holder.addView(primary("راجع " + weakTitle, new View.OnClickListener() {
                @Override public void onClick(View v) { review(); }
            }));
            holder.addView(Tj.spacer(this, 10));
        }
        final List<String> wrongRefs = new ArrayList<>();
        for (int i = 0; i < flat.size(); i++) {
            if (answers.get(i) == 0) wrongRefs.add(flat.get(i).ref);
        }
        if (!wrongRefs.isEmpty()) {
            final TextView toggle = Tj.text(this, "الأسئلة اللي غلطت فيها: " + ReaderActivity.toArabic(wrongRefs.size()),
                    13, Tj.primary(this), Tj.uiBold(this));
            toggle.setPadding(0, Tj.dp(this, 8), 0, Tj.dp(this, 8));
            holder.addView(toggle);
            final LinearLayout list = Tj.col(this);
            for (String ref : wrongRefs) {
                list.addView(Tj.text(this, "· " + ref, 12, Tj.inkSoft(this), Tj.ui(this)));
            }
            list.setVisibility(View.GONE);
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    list.setVisibility(list.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                }
            });
            holder.addView(list);
        }
        holder.addView(Tj.spacer(this, 14));
        TextView again = Tj.text(this, "محاولة تانية", 15, Tj.primary(this), Tj.uiBold(this));
        again.setGravity(Gravity.CENTER);
        again.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
        again.setMinimumHeight(Tj.dp(this, 50));
        again.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { start(); }
        });
        holder.addView(again);

        saveAttempt(weakestId);
    }

    private void review() {
        for (int i = 0; i < flat.size(); i++) {
            ExamGen.Q q = flat.get(i);
            if (answers.get(i) != 0 || q.lessonId.length() == 0) continue;
            Intent it = new Intent(this, LessonFlowActivity.class);
            it.putExtra("lesson", q.lessonId);
            startActivity(it);
            return;
        }
    }

    private void saveAttempt(String weakId) {
        try {
            android.content.SharedPreferences p = Tj.prefs();
            if (p == null) return;
            JSONObject a = new JSONObject();
            a.put("seed", seed);
            a.put("weak", weakId);
            a.put("ts", System.currentTimeMillis());
            JSONArray rows = new JSONArray();
            for (ExamGen.Station st : stations) {
                int r = 0, w = 0, u = 0;
                for (int i = 0; i < flat.size(); i++) {
                    ExamGen.Q q = flat.get(i);
                    if (!st.id.equals(q.stationId)) continue;
                    int ans = answers.get(i);
                    if (ans == 1) r++;
                    else if (ans == 0) w++;
                    else u++;
                }
                JSONObject row = new JSONObject();
                row.put("id", st.id);
                row.put("right", r);
                row.put("wrong", w);
                row.put("blank", u);
                row.put("enough", st.enough);
                rows.put(row);
            }
            a.put("stations", rows);
            JSONArray arr = new JSONArray();
            arr.put(a);
            String raw = p.getString("examAttempts", "");
            if (raw.length() > 0) {
                JSONArray old = new JSONArray(raw);
                for (int i = 0; i < old.length() && arr.length() < 5; i++) arr.put(old.optJSONObject(i));
            }
            p.edit().putString("examAttempts", arr.toString()).apply();
        } catch (Exception e) {
            // لو الحفظ فشل، النتيجة تفضل معروضة على الشاشة.
        }
    }

    private TextView primary(String text, View.OnClickListener l) {
        TextView b = Tj.text(this, text, 16, Tj.onPrimary(this), Tj.uiBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.round(this, Tj.primary(this), 16));
        b.setMinimumHeight(Tj.dp(this, 54));
        b.setOnClickListener(l);
        return b;
    }
}
