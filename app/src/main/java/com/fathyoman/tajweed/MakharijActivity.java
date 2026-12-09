package com.fathyoman.tajweed;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** مخارج الحروف: المواضع العامة الخمسة وما تحتها من المخارج السبعة عشر. */
public class MakharijActivity extends BaseActivity {

    @Override protected String title() { return "مخارج الحروف"; }
    @Override protected boolean isInner() { return true; }

    @Override protected View content() {
        LinearLayout root = Tj.col(this);
        JSONObject d = Content.makharij();
        if (d == null) {
            root.addView(Tj.text(this, "جدول المخارج غير موجود", 14, Tj.ink(this), Tj.ui(this)));
            return scroll(root);
        }

        JSONObject meta = d.optJSONObject("meta");
        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        TextView t1 = Tj.text(this, meta == null ? "مخارج الحروف" : meta.optString("title", "مخارج الحروف"),
                18, Tj.ink(this), Tj.display(this));
        card.addView(t1);
        String basis = meta == null ? "" : meta.optString("basis", "");
        if (basis.length() > 0) {
            TextView b = Tj.text(this, basis, 12, Tj.inkSoft(this), Tj.ui(this));
            b.setPadding(0, Tj.dp(this, 6), 0, 0);
            card.addView(b);
        }
        root.addView(card);
        root.addView(Tj.spacer(this, 16));

        JSONArray general = d.optJSONArray("general_positions");
        JSONArray specific = d.optJSONArray("specific_positions");
        if (general != null) {
            for (int i = 0; i < general.length(); i++) {
                JSONObject g = general.optJSONObject(i);
                if (g == null) continue;
                root.addView(generalCard(g, specific));
                root.addView(Tj.spacer(this, 12));
            }
        }

        JSONArray order = d.optJSONArray("teaching_order");
        if (order != null && order.length() > 0) {
            root.addView(Tj.h2(this, "ترتيب التدريس"));
            root.addView(Tj.spacer(this, 8));
            LinearLayout oc = Tj.col(this);
            oc.setBackground(Tj.round(this, Tj.surface(this), 18));
            oc.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
            for (int i = 0; i < order.length(); i++) {
                JSONObject s = order.optJSONObject(i);
                if (s == null) continue;
                String letters = join(s.optJSONArray("letters"));
                LinearLayout row = Tj.row(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, Tj.dp(this, 6), 0, Tj.dp(this, 6));
                TextView n = Tj.text(this, ReaderActivity.toArabic(s.optInt("step", i + 1)),
                        13, Tj.primary(this), Tj.uiBold(this));
                n.setMinimumWidth(Tj.dp(this, 24));
                row.addView(n);
                LinearLayout col = Tj.col(this);
                TextView l = Tj.text(this, letters + "  " + s.optString("why", ""), 12,
                        Tj.ink(this), Tj.ui(this));
                col.addView(l);
                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                oc.addView(row);
            }
            root.addView(oc);
        }
        return scroll(root);
    }

    private View generalCard(JSONObject g, JSONArray specific) {
        LinearLayout card = Tj.col(this);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));

        LinearLayout head = Tj.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = Tj.text(this, g.optString("name", ""), 18, Tj.ink(this), Tj.display(this));
        head.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView letters = Tj.text(this, join(g.optJSONArray("letters")), 22, Tj.primary(this), Tj.quran(this));
        head.addView(letters);
        card.addView(head);

        String desc = g.optString("desc", "");
        if (desc.length() > 0) {
            TextView dv = Tj.text(this, desc, 12, Tj.inkSoft(this), Tj.ui(this));
            dv.setLineSpacing(0f, 1.45f);
            dv.setPadding(0, Tj.dp(this, 8), 0, 0);
            card.addView(dv);
        }

        if (specific == null) return card;
        String gid = g.optString("id", "");
        for (int i = 0; i < specific.length(); i++) {
            JSONObject s = specific.optJSONObject(i);
            if (s == null || !gid.equals(s.optString("general", ""))) continue;
            card.addView(Tj.spacer(this, 12));
            View line = new View(this);
            line.setBackgroundColor(Tj.alpha(Tj.inkSoft(this), 0.18f));
            card.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            card.addView(Tj.spacer(this, 10));

            TextView sn = Tj.text(this, s.optString("name", ""), 14, Tj.ink(this), Tj.uiBold(this));
            card.addView(sn);
            String motion = s.optString("motion", "");
            if (motion.length() > 0) {
                TextView mv = Tj.text(this, motion, 12, Tj.inkSoft(this), Tj.ui(this));
                mv.setLineSpacing(0f, 1.45f);
                mv.setPadding(0, Tj.dp(this, 4), 0, 0);
                card.addView(mv);
            }
            String ex = s.optString("quran_example", "");
            if (ex.length() > 0) {
                TextView ev = Tj.text(this, ex, 12, Tj.primary(this), Tj.quran(this));
                ev.setPadding(0, Tj.dp(this, 4), 0, 0);
                card.addView(ev);
            }
            String bayt = s.optString("jazariyya_bayt", "");
            if (bayt.length() > 0) {
                TextView bv = Tj.text(this, "من الجزرية: البيت " + bayt, 11, Tj.inkSoft(this), Tj.ui(this));
                bv.setPadding(0, Tj.dp(this, 4), 0, 0);
                card.addView(bv);
            }
        }
        return card;
    }

    private static String join(JSONArray a) {
        if (a == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(a.optString(i));
        }
        return sb.toString();
    }
}
