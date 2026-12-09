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
        LinearLayout root = Tj.col(this);

        root.addView(head("مصدر التلاوات"));
        root.addView(Tj.spacer(this, 8));

        LinearLayout c = Tj.col(this);
        c.setBackground(Tj.card(this));
        c.setPadding(Tj.dp(this, 16), Tj.dp(this, 14), Tj.dp(this, 16), Tj.dp(this, 14));

        c.addView(par("التلاوات الصوتية في هذا التطبيق من Quran Foundation (Quran.com)، بموجب Quran Foundation Developer Terms of Service (آخر تحديث 20 نوفمبر 2026):"));
        c.addView(Tj.spacer(this, 6));
        TextView link = Tj.text(this, TERMS, 12, Tj.primary(this), Tj.ui(this));
        link.setAutoLinkMask(Linkify.WEB_URLS);
        link.setMovementMethod(LinkMovementMethod.getInstance());
        link.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(TERMS)));
                } catch (Exception ignored) { }
            }
        });
        c.addView(link);

        c.addView(Tj.spacer(this, 14));
        c.addView(Tj.text(this, "القراء المتاحون:", 13, Tj.ink(this), Tj.uiBold(this)));
        c.addView(Tj.spacer(this, 6));
        JSONArray recs = Curriculum.reciterList();
        for (int i = 0; i < recs.length(); i++) {
            JSONObject r = recs.optJSONObject(i);
            if (r == null) continue;
            TextView line = Tj.text(this, "• " + Curriculum.reciterLabel(r), 13, Tj.ink(this), Tj.ui(this));
            line.setLineSpacing(0f, 1.5f);
            c.addView(line);
        }

        c.addView(Tj.spacer(this, 14));
        c.addView(par("التسجيلات ملك أصحابها من القراء ومنتجيها، وليست ملك التطبيق، ولا يُقصد بها الإضرار بأي حق."));
        c.addView(Tj.spacer(this, 6));
        c.addView(par("هذا التطبيق مجاني، بلا إعلانات، وبلا بيع."));
        root.addView(c);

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

    private TextView head(String s) { return Tj.text(this, s, 13, Tj.primary(this), Tj.uiBold(this)); }

    private TextView par(String s) {
        TextView t = Tj.text(this, s, 13, Tj.ink(this), Tj.ui(this));
        t.setLineSpacing(0f, 1.7f);
        return t;
    }
}
