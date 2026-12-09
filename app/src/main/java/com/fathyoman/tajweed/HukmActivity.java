package com.fathyoman.tajweed;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class HukmActivity extends BaseActivity {

    private JSONObject rule;
    private String ruleId;

    @Override protected String title() { return "صفحة الحكم"; }
    @Override protected boolean isInner() { return true; }

    @Override protected View content() {
        ruleId = getIntent().getStringExtra("rule");
        rule = Content.rule(ruleId);
        LinearLayout root = Tj.col(this);
        if (rule == null) {
            root.addView(Tj.body(this, "الحكم غير موجود في المحتوى."));
            return scroll(root);
        }
        final int color = Tj.hukm(this, Content.colorKey(ruleId));

        LinearLayout head = Tj.col(this);
        head.setBackground(Tj.round(this, Tj.alpha(color, 0.12f), 18));
        head.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        TextView kicker = Tj.text(this, Tj.hukmName(Content.colorKey(ruleId)), 12, color, Tj.uiBold(this));
        head.addView(kicker);
        head.addView(Tj.spacer(this, 4));
        head.addView(Tj.text(this, rule.optString("label"), 24, Tj.ink(this), Tj.display(this)));
        head.addView(Tj.spacer(this, 8));
        head.addView(Tj.text(this, rule.optString("definition"), 15, Tj.ink(this), Tj.ui(this)));
        root.addView(head);

        root.addView(Tj.spacer(this, 12));

        LinearLayout stats = Tj.row(this);
        stats.addView(stat(MainActivity.format(rule.optInt("positions")), "موضعًا في المصحف", color));
        stats.addView(Tj.spacer(this, 1));
        stats.addView(stat(MainActivity.format(rule.optInt("ayat")), "آية تحمل الحكم", Tj.ink(this)));
        root.addView(stats);

        root.addView(Tj.spacer(this, 16));
        TextView sh = Tj.h2(this, "من المصادر");
        root.addView(sh);
        root.addView(Tj.spacer(this, 8));
        JSONArray src = rule.optJSONArray("sources");
        if (src != null) {
            for (int i = 0; i < src.length(); i++) {
                JSONObject s = src.optJSONObject(i);
                if (s == null) continue;
                LinearLayout card = Tj.stripeCard(this, color);
                LinearLayout in = Tj.inner(card);
                in.addView(Tj.text(this, s.optString("work"), 15, Tj.ink(this), Tj.uiBold(this)));
                in.addView(Tj.spacer(this, 2));
                in.addView(Tj.text(this, s.optString("author"), 12, Tj.inkSoft(this), Tj.ui(this)));
                String quote = s.optString("quote", "");
                if (!quote.isEmpty()) {
                    in.addView(Tj.spacer(this, 8));
                    TextView q = Tj.text(this, quote, 17, Tj.ink(this), Tj.quran(this));
                    q.setLineSpacing(Tj.dp(this, 4), 1f);
                    in.addView(q);
                }
                in.addView(Tj.spacer(this, 8));
                String loc = s.optString("locator", "");
                if (!loc.isEmpty()) in.addView(Tj.text(this, loc, 12, Tj.inkSoft(this), Tj.ui(this)));
                in.addView(Tj.text(this, s.optString("status"), 12, color, Tj.ui(this)));
                root.addView(card);
                root.addView(Tj.spacer(this, 12));
            }
        }

        if (rule.has("evidence")) {
            root.addView(Tj.text(this, "التحقق", 15, Tj.ink(this), Tj.uiBold(this)));
            root.addView(Tj.spacer(this, 4));
            root.addView(Tj.text(this, rule.optString("evidence"), 12, Tj.inkSoft(this), Tj.ui(this)));
            root.addView(Tj.spacer(this, 16));
        }

        root.addView(button("افتح الدرس", color, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(HukmActivity.this, LessonActivity.class);
                it.putExtra("rule", ruleId);
                startActivity(it);
            }
        }));
        root.addView(Tj.spacer(this, 8));
        root.addView(buttonOutline("في المصحف", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(HukmActivity.this, ReaderActivity.class);
                startActivity(it);
            }
        }));
        return scroll(root);
    }

    private View stat(String value, String label, int color) {
        LinearLayout c = Tj.col(this);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 8), Tj.dp(this, 12), Tj.dp(this, 8), Tj.dp(this, 12));
        TextView v = Tj.text(this, value, 20, color, Tj.display(this));
        v.setGravity(Gravity.CENTER);
        TextView l = Tj.text(this, label, 12, Tj.inkSoft(this), Tj.ui(this));
        l.setGravity(Gravity.CENTER);
        c.addView(v);
        c.addView(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Tj.dp(this, 4);
        lp.rightMargin = Tj.dp(this, 4);
        c.setLayoutParams(lp);
        return c;
    }

    static TextView button(android.content.Context c, String label, int color, View.OnClickListener l) {
        TextView b = Tj.text(c, label, 15, android.graphics.Color.WHITE, Tj.uiBold(c));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.round(c, color, 14));
        b.setMinimumHeight(Tj.dp(c, 48));
        b.setOnClickListener(l);
        return b;
    }

    private TextView button(String label, int color, View.OnClickListener l) {
        return button(this, label, color, l);
    }

    private TextView buttonOutline(String label, View.OnClickListener l) {
        TextView b = Tj.text(this, label, 15, Tj.ink(this), Tj.uiBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.card(this));
        b.setMinimumHeight(Tj.dp(this, 48));
        b.setOnClickListener(l);
        return b;
    }
}
