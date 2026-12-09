package com.fathyoman.tajweed;

import android.content.Intent;
import android.net.Uri;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** المصادر والنسبة: Quran Foundation والقراء ومصاحفهم (نص الترخيص حرفيًا). */
public class SourcesActivity extends BaseActivity {

    private static final String TERMS = "https://api-docs.quran.foundation/legal/developer-terms/";

    @Override protected String title() { return "المصادر"; }
    @Override protected int tab() { return 4; }

    @Override protected View content() {
        Curriculum.load(this);
        LinearLayout root = Tj.col(this);

        root.addView(head("مصدر التلاوات"));
        root.addView(Tj.spacer(this, 8));

        JSONObject cr = Content.credits();
        JSONObject src = cr == null ? null : cr.optJSONObject("audioSources");
        JSONObject mq = src == null ? null : src.optJSONObject("mp3quran");

        // 1) Quran Foundation: دروس التجويد وسورة النور
        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        TextView c1h = Tj.text(this, iso("١. تلاوة دروس التجويد وسورة النور — Quran Foundation"), 13, Tj.ink(this), Tj.uiBold(this));
        c1h.setTextDirection(View.TEXT_DIRECTION_RTL);
        c.addView(c1h);
        c.addView(Tj.spacer(this, 8));
        c.addView(par("التلاوات الصوتية في دروس التجويد وسورة النور من Quran Foundation على موقع Quran.com، بموجب شروط استخدام المطوّرين، آخر تحديث 20 نوفمبر 2026:"));
        c.addView(Tj.spacer(this, 6));
        c.addView(linkText(TERMS, TERMS));
        c.addView(Tj.spacer(this, 12));
        c.addView(Tj.text(this, "القراء المتاحون:", 13, Tj.ink(this), Tj.uiBold(this)));
        c.addView(Tj.spacer(this, 6));
        JSONArray recs = Curriculum.reciterList();
        java.util.LinkedHashMap<String, java.util.List<String>> byName = new java.util.LinkedHashMap<>();
        for (int i = 0; i < recs.length(); i++) {
            JSONObject r = recs.optJSONObject(i);
            if (r == null) continue;
            String nm = r.optString("name_ar");
            if (nm.length() == 0) nm = r.optString("name_en");
            String variant = r.optString("style_ar");
            if (variant.length() == 0 || "null".equals(variant)) variant = r.optString("mushaf_name_ar");
            if ("null".equals(variant)) variant = "";
            if (variant.startsWith("المصحف ")) variant = variant.substring("المصحف ".length());
            if (variant.startsWith("ال") && variant.length() > 3) variant = variant.substring(2);
            java.util.List<String> vs = byName.get(nm);
            if (vs == null) { vs = new java.util.ArrayList<>(); byName.put(nm, vs); }
            if (variant.length() > 0 && !vs.contains(variant)) vs.add(variant);
        }
        for (java.util.Map.Entry<String, java.util.List<String>> e : byName.entrySet()) {
            LinearLayout row = Tj.col(this);
            row.addView(Tj.text(this, "• " + e.getKey(), 13, Tj.ink(this), Tj.ui(this)));
            if (e.getValue().size() > 0) {
                TextView v = Tj.text(this, "متاح: " + android.text.TextUtils.join(" و", e.getValue()), 11, Tj.inkSoft(this), Tj.ui(this));
                v.setPadding(Tj.dp(this, 14), Tj.dp(this, 2), 0, Tj.dp(this, 4));
                row.addView(v);
            }
            c.addView(row);
        }
        root.addView(c);

        // 2) MP3Quran.net: السور الكاملة
        root.addView(Tj.spacer(this, 12));
        LinearLayout m = Tj.col(this);
        m.setBackground(Tj.card(this));
        m.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        TextView c2h = Tj.text(this, iso("٢. تلاوة السور الكاملة — MP3Quran.net"), 13, Tj.ink(this), Tj.uiBold(this));
        c2h.setTextDirection(View.TEXT_DIRECTION_RTL);
        m.addView(c2h);
        m.addView(Tj.spacer(this, 8));
        m.addView(par("تلاوة السور الكاملة في المشغّل من موقع MP3Quran.net، وده بيانهم المنشور على موقعهم:"));
        m.addView(Tj.spacer(this, 6));
        TextView q = Tj.text(this, mq == null ? "" : mq.optString("quoteEn"), 12, Tj.inkSoft(this), Tj.ui(this));
        q.setTextDirection(View.TEXT_DIRECTION_LTR);
        q.setGravity(android.view.Gravity.START);
        m.addView(q);
        m.addView(Tj.spacer(this, 6));
        String mqUrl = mq == null ? "" : mq.optString("url");
        m.addView(linkText(mqUrl, mqUrl));
        m.addView(Tj.spacer(this, 12));
        m.addView(Tj.text(this, "القراء المتاحون:", 13, Tj.ink(this), Tj.uiBold(this)));
        m.addView(Tj.spacer(this, 6));
        JSONArray full = Content.reciters();
        for (int i = 0; i < full.length(); i++) {
            JSONObject r = full.optJSONObject(i);
            if (r == null) continue;
            String ed = r.optString("edition");
            TextView line = Tj.text(this, iso("• " + r.optString("name") + (ed.length() == 0 ? "" : " — " + ed)), 13, Tj.ink(this), Tj.ui(this));
            m.addView(line);
        }
        root.addView(m);

        root.addView(Tj.spacer(this, 12));
        root.addView(par(src == null ? "" : src.optString("note")));

        root.addView(Tj.spacer(this, 12));
        LinearLayout own = Tj.col(this);
        own.setBackground(Tj.card(this));
        own.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        own.addView(par("التسجيلات ملك أصحابها من القراء ومنتجيها، وليست ملك التطبيق، ولا يُقصد بها الإضرار بأي حق."));
        own.addView(Tj.spacer(this, 6));
        own.addView(par("هذا التطبيق مجاني، بلا إعلانات، وبلا بيع."));
        root.addView(own);

        root.addView(Tj.spacer(this, 16));
        root.addView(head("عن التطبيق"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout a = Tj.col(this);
        a.setBackground(Tj.card(this));
        a.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        a.addView(par("تطبيق «أحكام التجويد» للدراسة الشخصية: المنهج على الجزرية وتحفة الأطفال وهداية القاري، والمواضع من فهرس مبني على نص المصحف العثماني."));
        a.addView(Tj.spacer(this, 8));
        a.addView(par("التلاوات من Quran Foundation (quran.com) بموجب شروط استخدام المطوّرين. كل التسجيلات ملك أصحابها من القراء ومنتجيها."));
        root.addView(a);

        root.addView(Tj.spacer(this, 16));
        root.addView(head("الصوت والتحميل"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout d = Tj.col(this);
        d.setBackground(Tj.card(this));
        d.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));
        d.addView(par("الصوت بيتشغّل من روابط Quran Foundation مباشرة. لما تختار «تحميل للاستخدام من غير نت» الملفات بتنزل على جهازك جوه مساحة التطبيق الخاصة، ومش بتتصدّر لأي تطبيق تاني."));
        d.addView(Tj.spacer(this, 8));
        TextView size = Tj.text(this, "المساحة المستخدمة للصوت: " + PlayerActivity.mb(Audio.examplesSize(this)),
                12, Tj.inkSoft(this), Tj.ui(this));
        d.addView(size);
        d.addView(Tj.spacer(this, 8));
        TextView clear = Tj.text(this, "امسح كل التحميلات", 13, Tj.primary(this), Tj.uiBold(this));
        clear.setPadding(0, Tj.dp(this, 8), 0, Tj.dp(this, 4));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Audio.clearExamples(SourcesActivity.this);
                recreate();
            }
        });
        d.addView(clear);
        root.addView(d);

        return scroll(root);
    }

    private TextView linkText(final String label, final String url) {
        TextView link = Tj.text(this, label, 12, Tj.primary(this), Tj.ui(this));
        link.setAutoLinkMask(Linkify.WEB_URLS);
        link.setMovementMethod(LinkMovementMethod.getInstance());
        link.setTextDirection(View.TEXT_DIRECTION_LTR);
        link.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) { }
            }
        });
        return link;
    }

    /** يعزل كل مقطع لاتيني داخل نص عربي: LRI/PDI + مسافة غير قابلة للكسر جوه الاسم. */
    static String iso(String s) {
        if (s == null || s.length() == 0) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?:https?://[^\\s]+|[A-Za-z][A-Za-z0-9&.,'\\u2019()\\-/:]*(?:[ ][A-Za-z][A-Za-z0-9&.,'\\u2019()\\-/:]*)*)")
                .matcher(s);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (m.find()) {
            out.append(s, last, m.start());
            String run = m.group().replace(" ", "\u00A0");
            out.append('\u2066').append(run).append('\u2069');
            last = m.end();
        }
        out.append(s, last, s.length());
        return out.toString();
    }

    private TextView head(String s) { return Tj.text(this, iso(s), 13, Tj.primary(this), Tj.uiBold(this)); }

    private TextView par(String s) {
        TextView t = Tj.text(this, iso(s), 13, Tj.ink(this), Tj.ui(this));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(android.view.Gravity.RIGHT);
        return t;
    }
}
