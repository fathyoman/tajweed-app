package com.fathyoman.tajweed;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class LessonActivity extends BaseActivity {

    private JSONObject rule;
    private String ruleId;

    @Override protected String title() { return "الدرس"; }
    @Override protected boolean isInner() { return true; }

    @Override protected View content() {
        ruleId = getIntent().getStringExtra("rule");
        rule = Content.rule(ruleId);
        LinearLayout root = Tj.col(this);
        if (rule == null) {
            root.addView(Tj.body(this, "الدرس غير موجود في المحتوى."));
            return scroll(root);
        }
        Tj.prefs().edit().putString("lastRule", ruleId).apply();
        final int color = Tj.hukm(this, Content.colorKey(ruleId));

        TextView kicker = Tj.text(this, chapterOf(ruleId), 12, color, Tj.uiBold(this));
        root.addView(kicker);
        root.addView(Tj.spacer(this, 4));
        root.addView(Tj.text(this, rule.optString("label"), 30, Tj.ink(this), Tj.display(this)));
        root.addView(Tj.spacer(this, 12));

        LinearLayout defBox = Tj.col(this);
        defBox.setBackground(Tj.round(this, Tj.surfAlt(this), 18));
        defBox.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        defBox.addView(Tj.text(this, "التعريف", 12, Tj.inkSoft(this), Tj.uiBold(this)));
        defBox.addView(Tj.spacer(this, 6));
        defBox.addView(Tj.text(this, rule.optString("definition"), 17, Tj.ink(this), Tj.ui(this)));
        root.addView(defBox);

        root.addView(Tj.spacer(this, 16));
        root.addView(sectionTitle("الحكم في المصحف"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout nums = Tj.row(this);
        nums.addView(numBox(MainActivity.format(rule.optInt("positions")), "موضعًا", color));
        nums.addView(Tj.spacer(this, 1));
        nums.addView(numBox(MainActivity.format(rule.optInt("ayat")), "آية", Tj.ink(this)));
        nums.addView(Tj.spacer(this, 1));
        nums.addView(numBox(rule.optString("span").equals("pair") ? "زوج" : "حرف", "نوع الموضع", Tj.ink(this)));
        root.addView(nums);

        JSONArray examples = examples();
        if (examples != null && examples.length() > 0) {
            root.addView(Tj.spacer(this, 16));
            root.addView(sectionTitle("أمثلة من المصحف"));
            root.addView(Tj.spacer(this, 8));
            for (int i = 0; i < Math.min(3, examples.length()); i++) {
                JSONObject e = examples.optJSONObject(i);
                if (e == null) continue;
                String ref = e.optString("ayah");
                String text = Content.ayah(ref);
                if (text.isEmpty()) continue;
                LinearLayout card = Tj.stripeCard(this, color);
                LinearLayout in = Tj.inner(card);
                TextView q = Tj.text(this, text, 24, Tj.ink(this), Tj.quran(this));
                q.setLineSpacing(Tj.dp(this, 8), 1f);
                in.addView(q);
                in.addView(Tj.spacer(this, 6));
                in.addView(Tj.text(this, "سورة " + surahOf(ref) + " · الآية " + ref.split(":")[1]
                        + " · " + e.optString("word_text", ""), 12, Tj.inkSoft(this), Tj.ui(this)));
                final String surah = ref.split(":")[0];
                card.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Intent it = new Intent(LessonActivity.this, ReaderActivity.class);
                        it.putExtra("surah", Integer.parseInt(surah));
                        startActivity(it);
                    }
                });
                root.addView(card);
                root.addView(Tj.spacer(this, 12));
            }
        }

        root.addView(Tj.spacer(this, 8));
        root.addView(sectionTitle("المصادر"));
        root.addView(Tj.spacer(this, 8));
        JSONArray src = rule.optJSONArray("sources");
        if (src != null) {
            for (int i = 0; i < src.length(); i++) {
                JSONObject s = src.optJSONObject(i);
                if (s == null) continue;
                LinearLayout card = Tj.col(this);
                card.setBackground(Tj.card(this));
                card.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
                card.addView(Tj.text(this, s.optString("work"), 15, Tj.ink(this), Tj.uiBold(this)));
                String quote = s.optString("quote", "");
                if (!quote.isEmpty()) {
                    card.addView(Tj.spacer(this, 6));
                    card.addView(Tj.text(this, quote, 17, Tj.ink(this), Tj.quran(this)));
                }
                card.addView(Tj.spacer(this, 6));
                String loc = s.optString("locator", "");
                if (!loc.isEmpty()) card.addView(Tj.text(this, loc, 12, Tj.inkSoft(this), Tj.ui(this)));
                card.addView(Tj.text(this, s.optString("status"), 12, color, Tj.ui(this)));
                root.addView(card);
                root.addView(Tj.spacer(this, 8));
            }
        }

        root.addView(Tj.spacer(this, 8));
        root.addView(Tj.text(this, rule.optString("evidence"), 12, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.spacer(this, 16));

        LinearLayout navRow = Tj.row(this);
        JSONObject prev = sibling(-1), next = sibling(1);
        if (prev != null) {
            navRow.addView(navButton("السابق: " + prev.optString("label"), prev.optString("id")), weight());
            navRow.addView(Tj.spacer(this, 1));
        }
        if (next != null) {
            navRow.addView(navButton("التالي: " + next.optString("label"), next.optString("id")), weight());
        }
        root.addView(navRow);
        return scroll(root);
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.leftMargin = Tj.dp(this, 4);
        p.rightMargin = Tj.dp(this, 4);
        return p;
    }

    private TextView sectionTitle(String s) {
        return Tj.text(this, s, 20, Tj.ink(this), Tj.uiBold(this));
    }

    private View numBox(String value, String label, int color) {
        LinearLayout c = Tj.col(this);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 6), Tj.dp(this, 10), Tj.dp(this, 6), Tj.dp(this, 10));
        TextView v = Tj.text(this, value, 17, color, Tj.display(this));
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

    private TextView navButton(String label, final String id) {
        TextView b = Tj.text(this, label, 12, Tj.ink(this), Tj.uiBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.card(this));
        b.setMinimumHeight(Tj.dp(this, 48));
        b.setPadding(Tj.dp(this, 8), Tj.dp(this, 10), Tj.dp(this, 8), Tj.dp(this, 10));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(LessonActivity.this, LessonActivity.class);
                it.putExtra("rule", id);
                it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(it);
                finish();
            }
        });
        return b;
    }

    /** Real ayah examples: only where the verified position data covers this rule. */
    private JSONArray examples() {
        JSONArray items = Content.lamJalalah().optJSONArray("items");
        if (items == null) return null;
        JSONArray out = new JSONArray();
        for (int i = 0; i < items.length() && out.length() < 3; i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null) continue;
            if (!ruleId.equals(it.optString("verdict"))) continue;
            out.put(it);
        }
        return out;
    }

    private String surahOf(String ref) {
        try { return Content.surahName(Integer.parseInt(ref.split(":")[0])); }
        catch (Exception e) { return ""; }
    }

    private String chapterOf(String id) {
        for (JSONObject ch : Content.chapterList()) {
            for (JSONObject r : Content.rulesOf(ch)) {
                if (id.equals(r.optString("id"))) return ch.optString("title");
            }
        }
        return "";
    }

    private JSONObject sibling(int delta) {
        List<JSONObject> flat = new java.util.ArrayList<>();
        for (JSONObject ch : Content.chapterList()) flat.addAll(Content.rulesOf(ch));
        for (int i = 0; i < flat.size(); i++) {
            if (flat.get(i).optString("id").equals(ruleId)) {
                int j = i + delta;
                if (j >= 0 && j < flat.size()) return flat.get(j);
                return null;
            }
        }
        return null;
    }
}
