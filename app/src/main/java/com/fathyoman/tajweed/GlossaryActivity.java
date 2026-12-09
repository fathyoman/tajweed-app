package com.fathyoman.tajweed;

import android.app.AlertDialog;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** الكلمات: قاموس المصطلحات (٢٤ مصطلحًا) مع ورقة شرح لكل كلمة. */
public class GlossaryActivity extends BaseActivity {

    private LinearLayout holder;

    @Override protected String title() { return "الكلمات"; }
    @Override protected int tab() { return 2; }

    @Override protected View content() {
        Curriculum.load(this);
        holder = Tj.col(this);
        render();
        return scroll(holder);
    }

    private void render() {
        holder.removeAllViews();
        JSONArray g = Curriculum.glossary();
        holder.addView(Tj.text(this, "قاموس الكلمات", 24, Tj.ink(this), Tj.display(this)));
        holder.addView(Tj.spacer(this, 4));
        holder.addView(Tj.text(this, Curriculum.glossary().length() + " مصطلح من المنهج. كل كلمة تحتها خط منقّط في الدروس موجودة هنا.",
                12, Tj.inkSoft(this), Tj.ui(this)));
        holder.addView(Tj.spacer(this, 14));

        if (g == null || g.length() == 0) {
            holder.addView(Tj.text(this, "القاموس لسه فاضي.", 13, Tj.inkSoft(this), Tj.ui(this)));
            return;
        }
        for (int i = 0; i < g.length(); i++) {
            final JSONObject t = g.optJSONObject(i);
            if (t == null) continue;
            LinearLayout card = Tj.col(this);
            card.setBackground(Tj.round(this, Tj.surface(this), 16));
            card.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
            card.setMinimumHeight(Tj.dp(this, 56));

            TextView term = new TextView(this);
            SpannableStringBuilder sb = new SpannableStringBuilder(t.optString("term"));
            sb.setSpan(new UnderlineSpan(), 0, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(Tj.ink(this)), 0, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            term.setText(sb);
            term.setTextSize(16);
            term.setTypeface(Tj.uiBold(this));
            card.addView(term);

            String def = t.optString("simple_ar");
            if (def.length() == 0) {
                org.json.JSONObject l = Curriculum.lesson(t.optString("lesson"));
                def = "الشرح لسه مش مضاف · من درس: " + (l == null ? "" : l.optString("title_ar"));
            }
            TextView simple = Tj.text(this, def, 13, Tj.inkSoft(this), Tj.ui(this));
            simple.setLineSpacing(0f, 1.6f);
            simple.setPadding(0, Tj.dp(this, 4), 0, 0);
            simple.setMaxLines(2);
            card.addView(simple);

            final String name = t.optString("term");
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { show(name); }
            });
            holder.addView(card);
            holder.addView(Tj.spacer(this, 10));
        }

        holder.addView(Tj.spacer(this, 6));
        TextView note = Tj.text(this, "الشروح مبسّطة ومكتوبة لغة سهلة، ومحتاجة مراجعة شيخ قبل النشر النهائي.",
                11, Tj.inkSoft(this), Tj.ui(this));
        note.setGravity(Gravity.CENTER);
        holder.addView(note);
    }

    private void show(String name) {
        JSONObject t = Curriculum.term(name);
        if (t == null) return;
        LinearLayout c = Tj.col(this);
        c.setPadding(Tj.dp(this, 20), Tj.dp(this, 18), Tj.dp(this, 20), Tj.dp(this, 10));
        c.addView(Tj.text(this, t.optString("term"), 22, Tj.ink(this), Tj.display(this)));
        c.addView(Tj.spacer(this, 10));
        TextView simple = Tj.text(this, t.optString("simple_ar"), 16, Tj.ink(this), Tj.ui(this));
        simple.setLineSpacing(0f, 1.7f);
        c.addView(simple);
        String formal = t.optString("formal_ar", "");
        if (formal.length() > 0) {
            TextView f = Tj.text(this, formal, 13, Tj.inkSoft(this), Tj.ui(this));
            f.setLineSpacing(0f, 1.6f);
            f.setPadding(0, Tj.dp(this, 12), 0, 0);
            c.addView(f);
        }
        String src = t.optString("source", "");
        if (src.length() > 0) {
            c.addView(Tj.text(this, "المصدر: " + src, 11, Tj.inkSoft(this), Tj.ui(this)));
        }
        new AlertDialog.Builder(this).setView(c).setPositiveButton("تم", null).show();
    }
}
