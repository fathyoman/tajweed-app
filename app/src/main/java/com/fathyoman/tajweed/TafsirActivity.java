package com.fathyoman.tajweed;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** التفسير: قائمة الموضوعات، وصفحة الموضوع (آيات بنص عثماني + شرح). */
public class TafsirActivity extends BaseActivity {

    @Override protected String title() { return "التفسير"; }
    @Override protected int tab() { return 0; }

    @Override protected View content() {
        Tafsir.load(this);
        String topicId = getIntent().getStringExtra("topic");
        LinearLayout root = Tj.col(this);
        if (topicId == null) list(root); else topic(root, Tafsir.topic(topicId));
        return scroll(root);
    }

    private void list(LinearLayout root) {
        root.addView(Tj.spacer(this, 12));
        root.addView(Tj.text(this, Tafsir.title(), 24, Tj.ink(this), Tj.display(this)));
        root.addView(Tj.spacer(this, 8));
        TextView note = Tj.text(this, Tafsir.note(), 12, Tj.inkSoft(this), Tj.ui(this));
        note.setLineSpacing(0f, 1.6f);
        root.addView(note);
        root.addView(Tj.spacer(this, 16));

        JSONArray t = Tafsir.topics();
        for (int i = 0; i < t.length(); i++) {
            final JSONObject o = t.optJSONObject(i);
            if (o == null) continue;
            LinearLayout card = Tj.row(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Tj.round(this, Tj.surface(this), 18));
            card.setPadding(Tj.dp(this, 14), Tj.dp(this, 14), Tj.dp(this, 14), Tj.dp(this, 14));
            card.setMinimumHeight(Tj.dp(this, 64));

            int ord = o.optInt("order");
            String ordLabel = ord == 0 ? "م" : ReaderActivity.toArabic(ord);
            TextView num = Tj.text(this, ordLabel, 13, Tj.onPrimary(this), Tj.uiBold(this));
            num.setGravity(Gravity.CENTER);
            num.setBackground(Tj.round(this, Tj.primary(this), 20));
            card.addView(num, new LinearLayout.LayoutParams(Tj.dp(this, 36), Tj.dp(this, 36)));

            LinearLayout col = Tj.col(this);
            TextView title = Tj.text(this, o.optString("title"), 16, Tj.ink(this), Tj.uiBold(this));
            title.setPadding(0, 0, Tj.dp(this, 10), 0);
            col.addView(title);
            TextView sum = Tj.text(this, o.optString("summary_ar"), 12, Tj.inkSoft(this), Tj.ui(this));
            sum.setPadding(0, Tj.dp(this, 3), Tj.dp(this, 10), 0);
            col.addView(sum);
            card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(TafsirActivity.this, TafsirActivity.class);
                    it.putExtra("topic", o.optString("id"));
                    startActivity(it);
                }
            });
            root.addView(card);
            root.addView(Tj.spacer(this, 10));
        }
    }

    private void topic(LinearLayout root, JSONObject o) {
        if (o == null) { list(root); return; }
        root.addView(Tj.spacer(this, 12));
        root.addView(Tj.text(this, "موضوع " + ReaderActivity.toArabic(o.optInt("order")), 12, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.text(this, o.optString("title"), 24, Tj.ink(this), Tj.display(this)));
        String pages = o.optString("pages_ar");
        String ayat = o.optString("ayat");
        if (pages.length() > 0) {
            TextView pl = Tj.text(this, pages + (ayat.length() > 0 ? " · الآيات " + ayat : ""), 11, Tj.inkSoft(this), Tj.ui(this));
            pl.setPadding(0, Tj.dp(this, 6), 0, 0);
            root.addView(pl);
        }
        root.addView(Tj.spacer(this, 12));

        JSONArray verses = o.optJSONArray("verses");
        if (verses != null && verses.length() > 0) {
            LinearLayout vc = Tj.col(this);
            vc.setBackground(Tj.round(this, Tj.surface(this), 18));
            vc.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
            for (int i = 0; i < verses.length(); i++) {
                JSONObject v = verses.optJSONObject(i);
                if (v == null) continue;
                int s = v.optInt("surah"), a = v.optInt("ayah");
                TextView q = new TextView(this);
                q.setText(Content.ayah(s, a));
                q.setTextSize(26);
                q.setTextColor(Tj.ink(this));
                q.setTypeface(Tj.quran(this));
                q.setTextDirection(View.TEXT_DIRECTION_RTL);
                q.setLineSpacing(0f, 1.8f);
                vc.addView(q);
                vc.addView(Tj.text(this, "سورة " + Content.surahName(s) + " · آية " + ReaderActivity.toArabic(a),
                        11, Tj.inkSoft(this), Tj.ui(this)));
                if (i < verses.length() - 1) vc.addView(Tj.spacer(this, 12));
            }
            root.addView(vc);
            root.addView(Tj.spacer(this, 12));
        }

        JSONArray body = o.optJSONArray("body_ar");
        LinearLayout bc = Tj.col(this);
        bc.setBackground(Tj.card(this));
        bc.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        if (body != null && body.length() > 0) {
            for (int i = 0; i < body.length(); i++) {
                TextView p = Tj.text(this, body.optString(i), 14, Tj.ink(this), Tj.ui(this));
                p.setLineSpacing(0f, 1.8f);
                bc.addView(p);
                if (i < body.length() - 1) bc.addView(Tj.spacer(this, 10));
            }
        } else {
            bc.addView(Tj.text(this, "شرح الموضوع هيوصل من مذكرات الدكتور.", 13, Tj.inkSoft(this), Tj.ui(this)));
        }
        root.addView(bc);
        root.addView(Tj.spacer(this, 18));
    }
}
