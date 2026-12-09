package com.fathyoman.tajweed;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** الرحلة: ترحيب أول مرة، سؤال المستوى، وخريطة المراحل والدروس. */
public class MainActivity extends BaseActivity {

    private LinearLayout holder;

    @Override protected String title() {
        android.content.SharedPreferences p = Tj.prefs();
        String path = p == null ? "exam" : p.getString("path", "exam");
        String onb = p == null ? "" : p.getString("onboard", "");
        // شاشة الترحيب بتعرض كل المسارات، فمينفعش تاخد اسم مسار واحد.
        if (onb.length() == 0 || "welcome".equals(onb) || "level".equals(onb)) return "رحلتك";
        return "exam".equals(path) ? "مسار الامتحان" : "رحلتك";
    }
    @Override protected int tab() { return 0; }

    @Override protected View content() {
        Curriculum.load(this);
        ExamPath.load(this);
        if (getIntent().hasExtra("onboard")) {
            Tj.prefs().edit().putString("onboard", getIntent().getStringExtra("onboard")).apply();
        }
        if (getIntent().hasExtra("path")) {
            Tj.prefs().edit().putString("path", getIntent().getStringExtra("path")).apply();
        }
        setTitleText(title());   // العنوان بيتحسب بعد ما نعرف المسار والحالة
        holder = Tj.col(this);
        return scroll(holder);
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        if (holder == null) return;
        holder.removeAllViews();
        String onboard = Tj.prefs().getString("onboard", "");
        if (onboard.length() == 0 || "welcome".equals(onboard)) {
            welcome();
        } else if ("level".equals(onboard)) {
            level();
        } else {
            map();
        }
    }

    private void go(String state) {
        Tj.prefs().edit().putString("onboard", state).apply();
        render();
    }

    /* ---------- ١) ترحيب بزرار واحد ---------- */
    private void welcome() {
        holder.addView(Tj.spacer(this, 12));
        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.primary(this), 22));
        card.setPadding(Tj.dp(this, 20), Tj.dp(this, 20), Tj.dp(this, 20), Tj.dp(this, 18));

        card.addView(Tj.text(this, "أحكام التجويد", 13, Tj.alpha(Tj.onPrimary(this), 0.75f), Tj.ui(this)));
        card.addView(Tj.spacer(this, 8));
        card.addView(Tj.text(this, "ابدأ من الصفر\nوافهم كل حاجة في طريقك", 24, Tj.onPrimary(this), Tj.display(this)));
        card.addView(Tj.spacer(this, 8));
        TextView p = Tj.text(this, Tj.count(Curriculum.stageCount(), "مرحلة", "مرحلتين", "مراحل")
                + " و" + Tj.countAcc(Curriculum.totalLessons(), "درس", "درسين", "دروس")
                + "، من مخارج الحروف لحد الوقف والابتداء.", 13,
                Tj.alpha(Tj.onPrimary(this), 0.9f), Tj.ui(this));
        card.addView(p);

        card.addView(Tj.spacer(this, 14));
        TextView startBtn = Tj.text(this, "ابدأ من أول درس", 16, Tj.primary(this), Tj.uiBold(this));
        startBtn.setGravity(Gravity.CENTER);
        startBtn.setBackground(Tj.round(this, Tj.onPrimary(this), 14));
        startBtn.setMinimumHeight(Tj.dp(this, 52));
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickLevel("new"); }
        });
        card.addView(startBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        holder.addView(card);

        holder.addView(Tj.spacer(this, 16));
        holder.addView(Tj.text(this, "أو اختار مسار", 14, Tj.ink(this), Tj.uiBold(this)));
        holder.addView(Tj.spacer(this, 8));

        holder.addView(pathCard("مسار الامتحان", "6 موضوعات بترتيب مذكرات الدكتور، و23 درسًا.", false, "exam"));
        holder.addView(Tj.spacer(this, 10));
        holder.addView(pathCard("التجويد من الصفر", Tj.count(Curriculum.stageCount(), "مرحلة", "مرحلتين", "مراحل")
                + " و" + Tj.countAcc(Curriculum.totalLessons(), "درس", "درسين", "دروس") + "، من المخارج للوقف والابتداء.", false, "full"));
        holder.addView(Tj.spacer(this, 10));

        LinearLayout taf = Tj.col(this);
        taf.setBackground(Tj.round(this, Tj.surface(this), 18));
        taf.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        taf.setMinimumHeight(Tj.dp(this, 89));
        taf.addView(Tj.text(this, "التفسير — سورة النور", 17, Tj.ink(this), Tj.uiBold(this)));
        TextView td = Tj.text(this, "مدخل التفسير و7 موضوعات في سورة النور، بنص الآيات وشرح الدكتور.",
                12, Tj.inkSoft(this), Tj.ui(this));
        td.setPadding(0, Tj.dp(this, 4), 0, 0);
        taf.addView(td);
        taf.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TafsirActivity.class));
            }
        });
        holder.addView(taf);

        holder.addView(Tj.spacer(this, 12));
        TextView note = Tj.text(this, "مفيش تسجيل ولا حساب. تقدّمك محفوظ على جهازك.", 12, Tj.inkSoft(this), Tj.ui(this));
        note.setGravity(Gravity.CENTER);
        holder.addView(note);
    }

    private LinearLayout pathCard(String title, String desc, boolean primary, final String path) {
        LinearLayout card = Tj.col(this);
        card.setBackground(primary ? Tj.round(this, Tj.primary(this), 18) : Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        card.setMinimumHeight(Tj.dp(this, 89));
        card.addView(Tj.text(this, title, 18, primary ? Tj.onPrimary(this) : Tj.ink(this), Tj.uiBold(this)));
        TextView d = Tj.text(this, desc, 12, primary ? Tj.alpha(Tj.onPrimary(this), 0.85f) : Tj.inkSoft(this), Tj.ui(this));
        d.setPadding(0, Tj.dp(this, 6), 0, 0);
        card.addView(d);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Tj.prefs().edit().putString("path", path).apply();
                go("level");
            }
        });
        return card;
    }

    /* ---------- ٢) سؤال المستوى ---------- */
    private void level() {
        holder.addView(Tj.spacer(this, 16));
        holder.addView(Tj.text(this, "قبل ما نبدأ", 24, Tj.ink(this), Tj.display(this)));
        holder.addView(Tj.spacer(this, 6));
        holder.addView(Tj.text(this, "اختر اللي يشبهك، ونقترح عليك نقطة البداية. كل المراحل هتفضل مفتوحة.",
                13, Tj.inkSoft(this), Tj.ui(this)));
        holder.addView(Tj.spacer(this, 16));

        String[][] opts = {
                {"new", "مبتدئ تمامًا", "مش عارف يعني إيه تجويد، وأبدأ من أول حرف."},
                {"basic", "أعرف الأساسيات", "قريت قبل كده عن النون والميم، وعايز أنظم معلوماتي."},
                {"review", "أراجع وأتقن", "عارف الأحكام، ومحتاج أراجع التفخيم والترقيق والمدود."}
        };
        for (final String[] o : opts) {
            LinearLayout card = Tj.col(this);
            card.setBackground(Tj.round(this, Tj.surface(this), 18));
            card.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
            card.setMinimumHeight(Tj.dp(this, 64));
            card.addView(Tj.text(this, o[1], 16, Tj.ink(this), Tj.uiBold(this)));
            TextView d = Tj.text(this, o[2], 12, Tj.inkSoft(this), Tj.ui(this));
            d.setPadding(0, Tj.dp(this, 4), 0, 0);
            card.addView(d);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { pickLevel(o[0]); }
            });
            holder.addView(card);
            holder.addView(Tj.spacer(this, 12));
        }
    }

    private void pickLevel(String level) {
        String start;
        if ("basic".equals(level)) start = "s3-l1";
        else if ("review".equals(level)) start = "s7-l3";
        else start = "s1-l1";
        Tj.prefs().edit().putString("level", level).putString("startLesson", start)
                .putString("onboard", "done").apply();
        render();
    }

    /* ---------- ٣) خريطة الرحلة ---------- */
    private void map() {
        if ("exam".equals(Tj.prefs().getString("path", "exam"))) {
            examMap();
            return;
        }
        int total = Curriculum.stageCount();
        String next = Curriculum.nextLesson();
        int stageOrder = next == null ? total : Curriculum.stageOrderOf(next);

        LinearLayout head = Tj.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout hc = Tj.col(this);
        hc.addView(Tj.text(this, "رحلتك", 12, Tj.inkSoft(this), Tj.ui(this)));
        hc.addView(Tj.text(this, "مرحلة " + ReaderActivity.toArabic(stageOrder) + " من " + ReaderActivity.toArabic(total),
                24, Tj.ink(this), Tj.display(this)));
        head.addView(hc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView done = Tj.text(this, MainActivity.format(Curriculum.doneCount()) + "/" + MainActivity.format(Curriculum.totalLessons()),
                12, Tj.primary(this), Tj.uiBold(this));
        done.setBackground(Tj.pill(this, Tj.surfAlt(this)));
        done.setPadding(Tj.dp(this, 10), Tj.dp(this, 6), Tj.dp(this, 10), Tj.dp(this, 6));
        head.addView(done);
        holder.addView(head);
        holder.addView(Tj.spacer(this, 12));

        // كارت الدرس الجاي
        JSONObject nl = next == null ? null : Curriculum.lesson(next);
        if (nl != null) {
            LinearLayout card = Tj.row(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Tj.round(this, Tj.primary(this), 20));
            card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
            card.setMinimumHeight(Tj.dp(this, 88));

            TextView play = Tj.text(this, "▶", 18, Tj.primary(this), Tj.uiBold(this));
            play.setGravity(Gravity.CENTER);
            play.setBackground(Tj.round(this, Tj.onPrimary(this), 26));
            card.addView(play, new LinearLayout.LayoutParams(Tj.dp(this, 52), Tj.dp(this, 52)));

            LinearLayout col = Tj.col(this);
            TextView k = Tj.text(this, "الدرس الجاي", 12, Tj.alpha(Tj.onPrimary(this), 0.8f), Tj.ui(this));
            k.setPadding(Tj.dp(this, 12), 0, 0, 0);
            col.addView(k);
            TextView t = Tj.text(this, nl.optString("title"), 19, Tj.onPrimary(this), Tj.display(this));
            t.setPadding(Tj.dp(this, 12), Tj.dp(this, 2), 0, 0);
            col.addView(t);
            card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final String lid = next;
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openLesson(lid); }
            });
            holder.addView(card);
            holder.addView(Tj.spacer(this, 14));
        }

        // المراحل
        for (int i = 0; i < total; i++) {
            JSONObject st = Curriculum.stageAt(i);
            if (st == null) continue;
            holder.addView(stageCard(st));
            holder.addView(Tj.spacer(this, 10));
        }

        int rest = total - (next == null ? total : stageOrder);
        if (rest > 0) {
            TextView f = Tj.text(this, "بعدها " + ReaderActivity.toArabic(rest) + " مراحل لحد الوقف والابتداء", 12, Tj.inkSoft(this), Tj.ui(this));
            f.setGravity(Gravity.CENTER);
            holder.addView(Tj.spacer(this, 6));
            holder.addView(f);
        }
    }


    /* ---------- خريطة مسار الامتحان: ٦ محطات ---------- */
    private int openStation = -1;

    private void examMap() {
        JSONArray t = ExamPath.topics();
        int doneInExam = 0;
        int totalInExam = 0;
        for (int i = 0; i < t.length(); i++) {
            JSONObject topic = t.optJSONObject(i);
            JSONArray ls = topic == null ? null : topic.optJSONArray("lesson_ids");
            if (ls == null) continue;
            for (int j = 0; j < ls.length(); j++) {
                totalInExam++;
                if (Curriculum.isDone(ls.optString(j))) doneInExam++;
            }
        }

        holder.addView(Tj.spacer(this, 4));

        if (openStation < 0) {
            for (int i = 0; i < t.length(); i++) {
                JSONObject topic0 = t.optJSONObject(i);
                JSONArray ls0 = topic0 == null ? null : topic0.optJSONArray("lesson_ids");
                if (ls0 == null) continue;
                boolean allDone = true;
                for (int j = 0; j < ls0.length(); j++) {
                    if (!Curriculum.isDone(ls0.optString(j))) { allDone = false; break; }
                }
                if (!allDone) { openStation = i; break; }
            }
            if (openStation < 0) openStation = 0;
        }

        int pct = totalInExam == 0 ? 0 : (doneInExam * 100 / totalInExam);
        LinearLayout sum = Tj.col(this);
        sum.setBackground(Tj.card(this));
        sum.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        TextView sumMeta = Tj.text(this, "6 موضوعات بترتيب مذكرات الدكتور، و"
                + Tj.count(totalInExam, "درس", "درسين", "دروس") + " في المسار.", 14, Tj.inkSoft(this), Tj.ui(this));
        sumMeta.setPadding(0, 0, 0, Tj.dp(this, 10));
        sum.addView(sumMeta);
        LinearLayout bar = Tj.row(this);
        bar.setBackground(Tj.round(this, Tj.surfAlt(this), 999));
        View fill = new View(this);
        fill.setBackground(Tj.round(this, Tj.primary(this), 999));
        if (pct > 0) {
            bar.addView(fill, new LinearLayout.LayoutParams(0, Tj.dp(this, 8), pct / 100f));
            bar.addView(new View(this), new LinearLayout.LayoutParams(0, Tj.dp(this, 8), (100 - pct) / 100f));
        } else {
            bar.addView(new View(this), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Tj.dp(this, 8)));
        }
        sum.addView(bar);
        holder.addView(sum);
        holder.addView(Tj.spacer(this, 12));

        TextView examBtn = Tj.text(this, "ابدأ الاختبار التجريبي", 16, Tj.primary(this), Tj.uiBold(this));
        examBtn.setGravity(Gravity.CENTER);
        examBtn.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
        examBtn.setMinimumHeight(Tj.dp(this, 50));
        examBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ExamActivity.class));
            }
        });
        holder.addView(examBtn);
        holder.addView(Tj.spacer(this, 16));

        for (int i = 0; i < t.length(); i++) {
            final JSONObject topic = t.optJSONObject(i);
            if (topic == null) continue;
            LinearLayout card = Tj.col(this);
            card.setBackground(Tj.round(this, Tj.surface(this), 20));
            card.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));

            LinearLayout h = Tj.row(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            TextView num = Tj.text(this, ReaderActivity.toArabic(topic.optInt("order")), 13, Tj.onPrimary(this), Tj.uiBold(this));
            num.setGravity(Gravity.CENTER);
            num.setBackground(Tj.round(this, Tj.primary(this), 22));
            h.addView(num, new LinearLayout.LayoutParams(Tj.dp(this, 40), Tj.dp(this, 40)));

            JSONArray ls = topic.optJSONArray("lesson_ids");
            int n = ls == null ? 0 : ls.length();
            int d = 0;
            if (ls != null) {
                for (int j = 0; j < n; j++) if (Curriculum.isDone(ls.optString(j))) d++;
            }
            LinearLayout col = Tj.col(this);
            TextView title = Tj.text(this, topic.optString("title"), 17, Tj.ink(this), Tj.uiBold(this));
            title.setPadding(0, 0, Tj.dp(this, 10), 0);
            col.addView(title);
            TextView sub = Tj.text(this, Tj.count(n, "درس", "درسين", "دروس") + (d > 0 ? " · خلصت " + d : ""),
                    12, d >= n && n > 0 ? Tj.success(this) : Tj.inkSoft(this), Tj.ui(this));
            sub.setPadding(0, Tj.dp(this, 2), Tj.dp(this, 10), 0);
            col.addView(sub);
            h.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(h);

            boolean open = i == openStation;
            if (open && ls != null) {
                card.addView(Tj.spacer(this, 8));
                for (int j = 0; j < ls.length(); j++) {
                    JSONObject l = Curriculum.lesson(ls.optString(j));
                    if (l != null) card.addView(lessonRow(l));
                }
            }
            JSONArray extras = topic.optJSONArray("extras");
            if (open && extras != null) {
                for (int j = 0; j < extras.length(); j++) {
                    JSONObject x = extras.optJSONObject(j);
                    if (x == null) continue;
                    card.addView(extraCard(x));
                }
            }
            final int stationIndex = i;
            h.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    openStation = openStation == stationIndex ? -1 : stationIndex;
                    render();
                }
            });
            holder.addView(card);
            holder.addView(Tj.spacer(this, 10));
        }

        holder.addView(Tj.spacer(this, 6));
        TextView all = Tj.text(this, "المنهج الكامل (١٠ مراحل) موجود في تبويب «المصحف» ← أو من هنا", 12, Tj.primary(this), Tj.ui(this));
        all.setGravity(Gravity.CENTER);
        all.setPadding(0, Tj.dp(this, 10), 0, Tj.dp(this, 10));
        all.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Tj.prefs().edit().putString("path", "full").apply();
                render();
            }
        });
        holder.addView(all);
    }

    /** كارت «زيادة من المذكرات» جوه المحطة — مش موضوع في المقرر. */
    private View extraCard(JSONObject x) {
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
        c.setPadding(Tj.dp(this, 12), Tj.dp(this, 10), Tj.dp(this, 12), Tj.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Tj.dp(this, 8);
        c.setLayoutParams(lp);

        LinearLayout trow = Tj.row(this);
        trow.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Tj.text(this, x.optString("title"), 15, Tj.ink(this), Tj.ui(this));
        trow.addView(t);
        TextView badge = Tj.text(this, "زيادة", 11, Tj.inkSoft(this), Tj.ui(this));
        badge.setBackground(Tj.pill(this, Tj.alpha(Tj.inkSoft(this), 0.10f)));
        badge.setPadding(Tj.dp(this, 8), Tj.dp(this, 2), Tj.dp(this, 8), Tj.dp(this, 2));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Tj.dp(this, 8);
        trow.addView(badge, blp);
        c.addView(trow);
        String pages = Tj.isoRange(x.optString("pages_ar"));
        if (pages.length() > 0) {
            TextView p = Tj.text(this, pages, 11, Tj.inkSoft(this), Tj.ui(this));
            p.setPadding(0, Tj.dp(this, 2), 0, 0);
            c.addView(p);
        }
        return c;
    }

    private View stageCard(JSONObject st) {
        int pct = Curriculum.stageProgress(st);
        String next = Curriculum.nextLesson();
        int stageOrder = next == null ? 0 : Curriculum.stageOrderOf(next);
        boolean isCurrent = st.optInt("order") == stageOrder;
        boolean complete = pct >= 100;

        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.surface(this), 20));
        card.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
        if (isCurrent) {
            // شريط لوني على الجنب للمرحلة الحالية
            card.setBackground(Tj.round(this, Tj.surface(this), 20));
        }

        LinearLayout head = Tj.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView num = Tj.text(this, ReaderActivity.toArabic(st.optInt("order")),
                13, complete ? Tj.onPrimary(this) : (isCurrent ? Tj.onPrimary(this) : Tj.gold(this)),
                Tj.uiBold(this));
        num.setGravity(Gravity.CENTER);
        num.setBackground(Tj.round(this, complete ? Tj.success(this) : (isCurrent ? Tj.primary(this) : Tj.surfAlt(this)), 22));
        head.addView(num, new LinearLayout.LayoutParams(Tj.dp(this, 40), Tj.dp(this, 40)));

        LinearLayout col = Tj.col(this);
        TextView t = Tj.text(this, st.optString("title_short", st.optString("title_ar", st.optString("title"))),
                16, isCurrent || complete ? Tj.ink(this) : Tj.inkSoft(this), Tj.uiBold(this));
        t.setPadding(0, 0, Tj.dp(this, 10), 0);
        col.addView(t);
        int n = Curriculum.lessonsOf(st).length();
        TextView c = Tj.text(this, Tj.count(n, "درس", "درسين", "دروس") + (complete ? " · خلصت" : (isCurrent ? " · إنت هنا" : "")),
                12, isCurrent ? Tj.primary(this) : Tj.inkSoft(this), Tj.ui(this));
        c.setPadding(0, Tj.dp(this, 2), Tj.dp(this, 10), 0);
        col.addView(c);
        head.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView mark = Tj.text(this, complete ? "✓" : (isCurrent ? "…" : ""), 16,
                complete ? Tj.success(this) : Tj.inkSoft(this), Tj.uiBold(this));
        head.addView(mark);
        card.addView(head);

        if (isCurrent) {
            card.addView(Tj.spacer(this, 10));
            View line = new View(this);
            line.setBackgroundColor(Tj.alpha(Tj.inkSoft(this), 0.15f));
            card.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            JSONArray ls = Curriculum.lessonsOf(st);
            for (int j = 0; j < ls.length(); j++) {
                JSONObject l = ls.optJSONObject(j);
                if (l == null) continue;
                card.addView(lessonRow(l));
            }
        }
        return card;
    }

    private View lessonRow(JSONObject l) {
        final String id = l.optString("id");
        boolean done = Curriculum.isDone(id);
        boolean here = id.equals(Curriculum.nextLesson());

        LinearLayout row = Tj.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Tj.dp(this, 6), Tj.dp(this, 12), Tj.dp(this, 6), Tj.dp(this, 12));
        row.setMinimumHeight(Tj.dp(this, 48));
        if (here) {
            row.setBackground(Tj.round(this, Tj.alpha(Tj.primary(this), 0.08f), 12));
        }

        String nameAr = l.optString("title_ar", l.optString("title"));
        TextView name = Tj.text(this, nameAr, 14, done ? Tj.inkSoft(this) : Tj.ink(this),
                here ? Tj.uiBold(this) : Tj.ui(this));
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (here) {
            TextView tag = Tj.text(this, "إنت هنا", 11, Tj.primary(this), Tj.uiBold(this));
            tag.setPadding(Tj.dp(this, 8), 0, Tj.dp(this, 8), 0);
            row.addView(tag);
        }

        if (!ExamPath.has(id)) {
            TextView tag = Tj.text(this, "زيادة", 11, Tj.inkSoft(this), Tj.ui(this));
            tag.setPadding(Tj.dp(this, 8), Tj.dp(this, 2), Tj.dp(this, 8), Tj.dp(this, 2));
            tag.setBackground(Tj.pill(this, Tj.surfAlt(this)));
            row.addView(tag);
            row.addView(Tj.spacer(this, 1));
        }

        TextView mark = Tj.text(this, done ? "✓" : "○", 22,
                done ? Tj.success(this) : Tj.inkSoft(this), Tj.uiBold(this));
        mark.setGravity(Gravity.CENTER);
        mark.setMinWidth(Tj.dp(this, 24));
        mark.setMinimumWidth(Tj.dp(this, 24));
        row.addView(mark);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openLesson(id); }
        });
        return row;
    }

    private void openLesson(String id) {
        Intent it = new Intent(this, LessonFlowActivity.class);
        it.putExtra("lesson", id);
        startActivity(it);
    }

    static String format(int n) {
        StringBuilder sb = new StringBuilder();
        String s = String.valueOf(n);
        int c = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            sb.append(s.charAt(i));
            if (++c % 3 == 0 && i > 0) sb.append('٬');
        }
        return sb.reverse().toString();
    }
    }
