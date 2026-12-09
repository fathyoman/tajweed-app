package com.fathyoman.tajweed;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * التفسير: قائمة (المدخل + ٧ دروس سورة النور + آيات صوت بس)،
 * وصفحة الموضوع (آيات بنص عثماني + تلاوة لكل آية + شرح لما يوصل).
 */
public class TafsirActivity extends BaseActivity {

    private static final String AUDIO_ONLY = "nur_audio_only";

    private String reciterId;

    @Override protected String title() { return "التفسير"; }
    @Override protected int tab() { return 0; }

    @Override protected View content() {
        Tafsir.load(this);
        reciterId = Tj.prefs().getString("tafsirReciter", "");
        if (reciterId.length() == 0) {
            JSONArray r = Tafsir.reciters();
            reciterId = r.length() > 0 ? r.optJSONObject(0).optString("reciter_id") : "";
        }
        String topicId = getIntent().getStringExtra("topic");
        LinearLayout root = Tj.col(this);
        if (topicId == null) list(root);
        else if (AUDIO_ONLY.equals(topicId)) audioOnly(root);
        else if ("t0".equals(topicId)) madkhal(root, Tafsir.madkhal());
        else lesson(root, Tafsir.lesson(topicId));
        return scroll(root);
    }

    /* ---------- القائمة ---------- */
    private void list(LinearLayout root) {
        root.addView(Tj.spacer(this, 12));
        root.addView(Tj.text(this, "التفسير — سورة النور", 24, Tj.ink(this), Tj.display(this)));
        root.addView(Tj.spacer(this, 8));
        TextView note = Tj.text(this, "العناوين والترتيب وأرقام الصفحات من مذكرات الدكتور. الشرح هيوصل من المذكرات، ومفيش شرح بنكتبه من عندنا.",
                12, Tj.inkSoft(this), Tj.ui(this));
        note.setLineSpacing(0f, 1.6f);
        root.addView(note);
        root.addView(Tj.spacer(this, 16));

        JSONObject mad = Tafsir.madkhal();
        if (mad != null) {
            root.addView(sectionTitle("أولًا: المدخل"));
            root.addView(Tj.spacer(this, 8));
            root.addView(topicCard("م", mad.optString("title"),
                    Tafsir.pagesAr(mad).length() > 0 ? Tafsir.pagesAr(mad) : mad.optString("pages_ar"), "t0"));
            root.addView(Tj.spacer(this, 16));
        }

        JSONArray lessons = Tafsir.lessons();
        root.addView(sectionTitle("ثانيًا: سورة النور — " + ReaderActivity.toArabic(lessons.length()) + " دروس"));
        root.addView(Tj.spacer(this, 8));
        for (int i = 0; i < lessons.length(); i++) {
            JSONObject l = lessons.optJSONObject(i);
            if (l == null) continue;
            JSONArray range = l.optJSONArray("ayat_range");
            String sub = Tafsir.pagesAr(l);
            if (range != null && range.length() >= 2) {
                sub += " · الآيات " + ReaderActivity.toArabic(range.optInt(0))
                        + (range.optInt(1) > range.optInt(0) ? "-" + ReaderActivity.toArabic(range.optInt(1)) : "");
            }
            root.addView(topicCard(ReaderActivity.toArabic(l.optInt("order")), l.optString("title_ar"), sub,
                    l.optString("lesson_id")));
            root.addView(Tj.spacer(this, 10));
        }

        root.addView(Tj.spacer(this, 6));
        root.addView(sectionTitle("ثالثًا: آيات مش مشروحة في المذكرات"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.round(this, Tj.surfAlt(this), 16));
        c.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));
        TextView t = Tj.text(this, "الآيات ٣٥-٦٤ — صوت بس", 16, Tj.ink(this), Tj.uiBold(this));
        c.addView(t);
        TextView d = Tj.text(this, "المذكرات بتخلص عند الآية ٣٤. الآيات اللي بعدها متاحة للتلاوة بس، من غير شرح، ومكتوب عليها كده صريح.",
                12, Tj.inkSoft(this), Tj.ui(this));
        d.setLineSpacing(0f, 1.6f);
        d.setPadding(0, Tj.dp(this, 4), 0, 0);
        c.addView(d);
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(TafsirActivity.this, TafsirActivity.class);
                it.putExtra("topic", AUDIO_ONLY);
                startActivity(it);
            }
        });
        root.addView(c);
        root.addView(Tj.spacer(this, 18));
    }

    private View topicCard(String numText, String title, String sub, final String topicId) {
        LinearLayout card = Tj.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Tj.round(this, Tj.surface(this), 18));
        card.setPadding(Tj.dp(this, 14), Tj.dp(this, 14), Tj.dp(this, 14), Tj.dp(this, 14));
        card.setMinimumHeight(Tj.dp(this, 64));

        TextView num = Tj.text(this, numText, 13, Tj.onPrimary(this), Tj.uiBold(this));
        num.setGravity(Gravity.CENTER);
        num.setBackground(Tj.round(this, Tj.primary(this), 20));
        card.addView(num, new LinearLayout.LayoutParams(Tj.dp(this, 36), Tj.dp(this, 36)));

        LinearLayout col = Tj.col(this);
        TextView t = Tj.text(this, title, 15, Tj.ink(this), Tj.uiBold(this));
        t.setPadding(0, 0, Tj.dp(this, 10), 0);
        t.setLineSpacing(0f, 1.4f);
        col.addView(t);
        if (sub != null && sub.length() > 0) {
            TextView s = Tj.text(this, sub, 11, Tj.inkSoft(this), Tj.ui(this));
            s.setPadding(0, Tj.dp(this, 3), Tj.dp(this, 10), 0);
            col.addView(s);
        }
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(TafsirActivity.this, TafsirActivity.class);
                it.putExtra("topic", topicId);
                startActivity(it);
            }
        });
        return card;
    }

    /* ---------- المدخل ---------- */
    private void madkhal(LinearLayout root, JSONObject o) {
        if (o == null) { list(root); return; }
        root.addView(Tj.spacer(this, 12));
        root.addView(Tj.text(this, "المدخل", 12, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.text(this, o.optString("title"), 24, Tj.ink(this), Tj.display(this)));
        root.addView(Tj.spacer(this, 6));
        root.addView(Tj.text(this, Tafsir.pagesAr(o).length() > 0 ? Tafsir.pagesAr(o) : o.optString("pages_ar"),
                11, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.spacer(this, 14));

        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        TextView p = Tj.text(this, "الشرح التفصيلي للمدخل هيوصل من مذكرات الدكتور: معنى التفسير والتأويل والفرق بينهما، نشأة علم التفسير، الحاجة إليه وفائدته وحكم دراسته وشرفه، وشروط المفسر.",
                13, Tj.inkSoft(this), Tj.ui(this));
        p.setLineSpacing(0f, 1.8f);
        c.addView(p);
        root.addView(c);
        root.addView(Tj.spacer(this, 18));
    }

    /* ---------- درس من سورة النور ---------- */
    private void lesson(LinearLayout root, JSONObject l) {
        if (l == null) { list(root); return; }
        root.addView(Tj.spacer(this, 12));
        root.addView(Tj.text(this, "موضوع " + ReaderActivity.toArabic(l.optInt("order")), 12, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.text(this, l.optString("title_ar"), 22, Tj.ink(this), Tj.display(this)));
        root.addView(Tj.spacer(this, 6));
        JSONArray range = l.optJSONArray("ayat_range");
        String sub = Tafsir.pagesAr(l);
        if (range != null && range.length() >= 2) {
            sub += " · الآيات " + ReaderActivity.toArabic(range.optInt(0))
                    + (range.optInt(1) > range.optInt(0) ? "-" + ReaderActivity.toArabic(range.optInt(1)) : "");
        }
        root.addView(Tj.text(this, sub, 11, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.spacer(this, 12));

        root.addView(playerBar(root));

        JSONArray ex = l.optJSONArray("examples");
        if (ex != null) {
            for (int i = 0; i < ex.length(); i++) {
                JSONObject e = ex.optJSONObject(i);
                if (e == null) continue;
                root.addView(verseCard(e, true));
                root.addView(Tj.spacer(this, 10));
            }
        }

        LinearLayout note = Tj.col(this);
        note.setBackground(Tj.card(this));
        note.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        TextView np = Tj.text(this, "شرح الموضوع من مذكرات الدكتور هيوصل، ومش بنكتب شرح من عندنا.", 13, Tj.inkSoft(this), Tj.ui(this));
        np.setLineSpacing(0f, 1.8f);
        note.addView(np);
        root.addView(note);
        root.addView(Tj.spacer(this, 18));
    }

    /* ---------- الآيات ٣٥-٦٤: صوت بس ---------- */
    private void audioOnly(LinearLayout root) {
        root.addView(Tj.spacer(this, 12));
        root.addView(Tj.text(this, "آيات مش مشروحة في المذكرات", 22, Tj.ink(this), Tj.display(this)));
        root.addView(Tj.spacer(this, 6));
        root.addView(Tj.text(this, "الآيات ٣٥-٦٤ من سورة النور: تلاوة بس، من غير شرح. المذكرات بتخلص عند الآية ٣٤.",
                12, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(Tj.spacer(this, 12));
        root.addView(playerBar(root));

        JSONArray a = Tafsir.uncoveredAyat();
        for (int i = 0; i < a.length(); i++) {
            JSONObject e = a.optJSONObject(i);
            if (e == null) continue;
            root.addView(verseCard(e, false));
            root.addView(Tj.spacer(this, 10));
        }
        root.addView(Tj.spacer(this, 18));
    }

    /* ---------- شريط القارئ: النسبة + تبديل القارئ ---------- */
    private View playerBar(final LinearLayout root) {
        JSONObject r = Tafsir.reciter(reciterId);
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
        c.setPadding(Tj.dp(this, 14), Tj.dp(this, 12), Tj.dp(this, 14), Tj.dp(this, 12));

        TextView line = Tj.text(this, "تلاوة: " + Tafsir.label(r), 12, Tj.ink(this), Tj.uiBold(this));
        line.setLineSpacing(0f, 1.5f);
        c.addView(line);

        TextView change = Tj.text(this, "غيّر القارئ", 12, Tj.primary(this), Tj.ui(this));
        change.setPadding(0, Tj.dp(this, 8), 0, 0);
        change.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickReciter(); }
        });
        c.addView(change);
        return c;
    }

    private void pickReciter() {
        final JSONArray recs = Tafsir.reciters();
        final String[] names = new String[recs.length()];
        for (int i = 0; i < recs.length(); i++) names[i] = Tafsir.label(recs.optJSONObject(i));
        new AlertDialog.Builder(this)
                .setTitle("اختار القارئ")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        JSONObject r = recs.optJSONObject(which);
                        if (r != null) {
                            Audio.stopExample();
                            reciterId = r.optString("reciter_id");
                            Tj.prefs().edit().putString("tafsirReciter", reciterId).apply();
                            recreate();
                        }
                    }
                })
                .show();
    }

    /* ---------- آية واحدة: النص + زرار التشغيل ---------- */
    private View verseCard(JSONObject e, boolean showLabel) {
        int surah = e.optInt("surah");
        int ayah = e.optInt("ayah");
        String text = e.optString("ayah_text");
        final String url = Tafsir.url(e, reciterId);
        final String key = reciterId + ":" + surah + ":" + ayah;
        final boolean playing = key.equals(Audio.playingExample());

        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.round(this, Tj.surface(this), 18));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));

        TextView q = new TextView(this);
        q.setText(text);
        q.setTextSize(24);
        q.setTextColor(Tj.ink(this));
        q.setTypeface(Tj.quran(this));
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        q.setLineSpacing(0f, 1.9f);
        c.addView(q);

        LinearLayout row = Tj.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Tj.dp(this, 10), 0, 0);

        TextView ref = Tj.text(this, "النور · آية " + ReaderActivity.toArabic(ayah), 11, Tj.inkSoft(this), Tj.ui(this));
        row.addView(ref, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView play = Tj.text(this, playing ? "إيقاف" : "اسمع", 12, Tj.onPrimary(this), Tj.uiBold(this));
        play.setGravity(Gravity.CENTER);
        play.setBackground(Tj.pill(this, Tj.primary(this)));
        play.setPadding(Tj.dp(this, 16), Tj.dp(this, 8), Tj.dp(this, 16), Tj.dp(this, 8));
        play.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (playing) {
                    Audio.stopExample();
                    recreate();
                } else if (url == null || url.length() == 0) {
                    Tj.toast(TafsirActivity.this, "مفيش تسجيل للآية دي");
                } else {
                    Audio.playExample(TafsirActivity.this, reciterId, surah, ayah, url, new Audio.PlayState() {
                        @Override public void onState(String st, String msg) {
                            if ("error".equals(st) && msg != null) Tj.toast(TafsirActivity.this, msg);
                            recreate();
                        }
                    });
                }
            }
        });
        row.addView(play);
        c.addView(row);
        return c;
    }

    private TextView sectionTitle(String s) {
        return Tj.text(this, s, 13, Tj.primary(this), Tj.uiBold(this));
    }
}
