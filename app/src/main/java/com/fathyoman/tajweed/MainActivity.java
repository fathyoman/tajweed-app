package com.fathyoman.tajweed;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.List;

public class MainActivity extends BaseActivity {

    @Override protected String title() { return "أحكام التجويد"; }
    @Override protected int tab() { return 0; }

    @Override protected View content() {
        LinearLayout root = Tj.col(this);

        root.addView(hero());
        root.addView(Tj.spacer(this, 12));
        root.addView(stats());
        root.addView(Tj.spacer(this, 12));
        root.addView(makharijCard());
        root.addView(Tj.spacer(this, 12));
        root.addView(progressCard());
        root.addView(Tj.spacer(this, 20));

        LinearLayout head = Tj.row(this);
        TextView h = Tj.h2(this, "الأبواب");
        head.addView(h, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView all = Tj.text(this, "الفهرس", 12, Tj.primary(this), Tj.uiBold(this));
        all.setPadding(Tj.dp(this, 8), Tj.dp(this, 8), 0, Tj.dp(this, 8));
        all.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, ChaptersActivity.class)); }
        });
        head.addView(all);
        root.addView(head);
        root.addView(Tj.spacer(this, 8));

        for (final JSONObject ch : Content.chapterList()) {
            root.addView(chapterCard(ch));
            root.addView(Tj.spacer(this, 12));
        }
        return scroll(root);
    }

    private View hero() {
        String last = Tj.prefs().getString("lastRule", null);
        JSONObject r = last == null ? null : Content.rule(last);
        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.primary(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));

        TextView kicker = Tj.text(this, r == null ? "ابدأ من هنا" : "كمّل من حيث وقفت",
                12, Tj.alpha(Tj.onPrimary(this), 0.75f), Tj.ui(this));
        card.addView(kicker);
        card.addView(Tj.spacer(this, 6));

        String t = r == null ? "خمسة أبواب في تجويد التلاوة" : r.optString("label");
        TextView title = Tj.text(this, t, 24, Tj.onPrimary(this), Tj.display(this));
        card.addView(title);

        String sub = r == null
                ? format(Content.verifiedRules()) + " حكمًا متحققًا بمصادره، و" + format(Content.indexPositions()) + " موضعًا في الفهرس"
                : format(r.optInt("positions")) + " موضعًا في " + format(r.optInt("ayat")) + " آية";
        TextView subv = Tj.text(this, sub, 12, Tj.alpha(Tj.onPrimary(this), 0.85f), Tj.ui(this));
        card.addView(Tj.spacer(this, 4));
        card.addView(subv);

        card.addView(Tj.spacer(this, 14));
        TextView btn = Tj.text(this, r == null ? "افتح فهرس الأبواب" : "افتح الدرس", 15,
                Tj.primary(this), Tj.uiBold(this));
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Tj.round(this, Tj.onPrimary(this), 14));
        btn.setMinimumHeight(Tj.dp(this, 48));
        btn.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String id = Tj.prefs().getString("lastRule", null);
                if (id == null) {
                    startActivity(new Intent(MainActivity.this, ChaptersActivity.class));
                } else {
                    Intent it = new Intent(MainActivity.this, LessonActivity.class);
                    it.putExtra("rule", id);
                    startActivity(it);
                }
            }
        });
        card.addView(btn);
        return card;
    }

    private View progressCard() {
        LinearLayout card = Tj.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        card.setMinimumHeight(Tj.dp(this, 56));
        LinearLayout col = Tj.col(this);
        col.addView(Tj.text(this, "التقدّم والاختبار", 16, Tj.ink(this), Tj.uiBold(this)));
        col.addView(Tj.text(this, "اختبر نفسك في مواضع الفهرس", 12, Tj.inkSoft(this), Tj.ui(this)));
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Tj.text(this, "‹", 24, Tj.primary(this), Tj.uiBold(this)));
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ProgressActivity.class));
            }
        });
        return card;
    }

    private View makharijCard() {
        LinearLayout card = Tj.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        card.setMinimumHeight(Tj.dp(this, 56));
        LinearLayout col = Tj.col(this);
        col.addView(Tj.text(this, "مخارج الحروف", 16, Tj.ink(this), Tj.uiBold(this)));
        col.addView(Tj.text(this, "خمسة مواضع عامة وسبعة عشر مخرجًا", 12, Tj.inkSoft(this), Tj.ui(this)));
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Tj.text(this, "‹", 24, Tj.primary(this), Tj.uiBold(this)));
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, MakharijActivity.class));
            }
        });
        return card;
    }

    private View stats() {
        LinearLayout row = Tj.row(this);
        row.setGravity(Gravity.CENTER);
        row.addView(stat("الأبواب", String.valueOf(Content.chapterList().size())), weight());
        row.addView(Tj.spacer(this, 1));
        row.addView(stat("أحكام متحققة", String.valueOf(Content.verifiedRules())), weight());
        row.addView(Tj.spacer(this, 1));
        row.addView(stat("مواضع الفهرس", format(Content.indexPositions())), weight());
        return row;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.leftMargin = Tj.dp(this, 4);
        p.rightMargin = Tj.dp(this, 4);
        return p;
    }

    private View stat(String label, String value) {
        LinearLayout c = Tj.col(this);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 8), Tj.dp(this, 12), Tj.dp(this, 8), Tj.dp(this, 12));
        TextView v = Tj.text(this, value, 20, Tj.ink(this), Tj.display(this));
        v.setGravity(Gravity.CENTER);
        TextView l = Tj.text(this, label, 12, Tj.inkSoft(this), Tj.ui(this));
        l.setGravity(Gravity.CENTER);
        c.addView(v);
        c.addView(l);
        return c;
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

    private View chapterCard(final JSONObject ch) {
        int color = Tj.hukm(this, ch.optString("color"));
        LinearLayout card = Tj.stripeCard(this, color);
        LinearLayout in = Tj.inner(card);

        LinearLayout top = Tj.row(this);
        TextView t = Tj.text(this, ch.optString("title"), 20, Tj.ink(this), Tj.uiBold(this));
        top.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView count = Tj.text(this, Content.rulesOf(ch).size() + " أحكام", 12, Tj.inkSoft(this), Tj.ui(this));
        top.addView(count);
        in.addView(top);

        List<JSONObject> rules = Content.rulesOf(ch);
        if (rules.isEmpty()) {
            in.addView(Tj.spacer(this, 6));
            in.addView(Tj.text(this, "قيد التحقق — لم يُعتمد بعد في الفهرس", 12, Tj.inkSoft(this), Tj.ui(this)));
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < rules.size(); i++) {
                if (i > 0) sb.append(" · ");
                sb.append(rules.get(i).optString("label"));
            }
            in.addView(Tj.spacer(this, 6));
            TextView list = Tj.text(this, sb.toString(), 12, Tj.inkSoft(this), Tj.ui(this));
            list.setMaxLines(3);
            in.addView(list);
            in.addView(Tj.spacer(this, 8));
            TextView pos = Tj.text(this, format(Content.chapterPositions(ch)) + " موضعًا في الفهرس",
                    12, color, Tj.uiBold(this));
            in.addView(pos);
        }

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(MainActivity.this, ChaptersActivity.class);
                it.putExtra("chapter", ch.optString("id"));
                startActivity(it);
            }
        });
        return card;
    }
}
