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

public class SettingsActivity extends BaseActivity {

    private LinearLayout root;
    private TextView storageValue;

    @Override protected String title() { return "الإعدادات"; }
    @Override protected int tab() { return 4; }

    @Override protected View content() {
        root = Tj.col(this);
        build();
        return scroll(root);
    }

    private void build() {
        root.removeAllViews();

        root.addView(sectionTitle("المظهر"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout themeCard = Tj.col(this);
        themeCard.setBackground(Tj.card(this));
        themeCard.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        themeCard.addView(Tj.text(this, "الوضع", 15, Tj.ink(this), Tj.uiBold(this)));
        themeCard.addView(Tj.spacer(this, 8));
        LinearLayout row = Tj.row(this);
        String[] keys = {"system", "light", "dark"};
        String[] labels = {"حسب النظام", "فاتح", "غامق"};
        String current = Tj.prefs().getString("theme", "system");
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            boolean on = key.equals(current);
            TextView b = Tj.text(this, labels[i], 12, on ? Tj.onPrimary(this) : Tj.ink(this),
                    on ? Tj.uiBold(this) : Tj.ui(this));
            b.setGravity(Gravity.CENTER);
            b.setBackground(on ? Tj.pill(this, Tj.primary(this)) : Tj.round(this, Tj.surfAlt(this), 999));
            b.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
            b.setMinimumHeight(Tj.dp(this, 48));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Tj.dp(this, 4);
            lp.rightMargin = Tj.dp(this, 4);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Tj.prefs().edit().putString("theme", key).apply();
                    recreate();
                }
            });
            row.addView(b, lp);
        }
        themeCard.addView(row);
        // السطر ده بيتقرأ في اختبار الثبات (ci/check_state.sh) — بيثبت إن الاختيار اتحفظ فعلًا.
        String shown = "system".equals(current) ? "حسب النظام" : ("light".equals(current) ? "فاتح" : "غامق");
        TextView themeNow = Tj.text(this, "الوضع الحالي: " + shown, 12, Tj.inkSoft(this), Tj.ui(this));
        themeNow.setPadding(0, Tj.dp(this, 8), 0, 0);
        themeCard.addView(themeNow);
        root.addView(themeCard);

        root.addView(Tj.spacer(this, 12));
        LinearLayout fontCard = Tj.col(this);
        fontCard.setBackground(Tj.card(this));
        fontCard.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        fontCard.addView(Tj.text(this, "خط القراءة", 15, Tj.ink(this), Tj.uiBold(this)));
        fontCard.addView(Tj.text(this, "بيغيّر نصوص الواجهة بس. الآيات دايماً بخط المصحف.", 13, Tj.inkSoft(this), Tj.ui(this)));
        fontCard.addView(Tj.spacer(this, 8));
        LinearLayout frow = Tj.row(this);
        String[] fkeys = {"naskh", "kufi", "amiri"};
        String[] flabels = {"نسخ", "كوفي", "أميري"};
        String fcurrent = Tj.fontKey();
        for (int i = 0; i < fkeys.length; i++) {
            final String key = fkeys[i];
            boolean on = key.equals(fcurrent);
            TextView b = Tj.text(this, flabels[i], 13, on ? Tj.onPrimary(this) : Tj.ink(this),
                    on ? Tj.uiBold(this) : Tj.ui(this));
            b.setGravity(Gravity.CENTER);
            b.setBackground(on ? Tj.pill(this, Tj.primary(this)) : Tj.round(this, Tj.surfAlt(this), 999));
            b.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
            b.setMinimumHeight(Tj.dp(this, 48));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Tj.dp(this, 4);
            lp.rightMargin = Tj.dp(this, 4);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Tj.prefs().edit().putString("uiFont", key).apply();
                    recreate();
                }
            });
            frow.addView(b, lp);
        }
        fontCard.addView(frow);
        root.addView(fontCard);

        root.addView(Tj.spacer(this, 12));
        LinearLayout sizeCard = Tj.col(this);
        sizeCard.setBackground(Tj.card(this));
        sizeCard.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        sizeCard.addView(Tj.text(this, "حجم النص", 15, Tj.ink(this), Tj.uiBold(this)));
        sizeCard.addView(Tj.text(this, "بيغيّر حجم نصوص الواجهة كلها.", 13, Tj.inkSoft(this), Tj.ui(this)));
        sizeCard.addView(Tj.spacer(this, 8));
        LinearLayout srow = Tj.row(this);
        String[] skeys = {"s", "m", "l"};
        String[] slabels = {"صغير", "متوسط", "كبير"};
        String scurrent = Tj.prefs().getString("textScale", "m");
        for (int i = 0; i < skeys.length; i++) {
            final String key = skeys[i];
            boolean on = key.equals(scurrent);
            TextView b = Tj.text(this, slabels[i], 13, on ? Tj.onPrimary(this) : Tj.ink(this),
                    on ? Tj.uiBold(this) : Tj.ui(this));
            b.setGravity(Gravity.CENTER);
            b.setBackground(on ? Tj.pill(this, Tj.primary(this)) : Tj.round(this, Tj.surfAlt(this), 999));
            b.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
            b.setMinimumHeight(Tj.dp(this, 48));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Tj.dp(this, 4);
            lp.rightMargin = Tj.dp(this, 4);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Tj.prefs().edit().putString("textScale", key).apply();
                    recreate();
                }
            });
            srow.addView(b, lp);
        }
        sizeCard.addView(srow);
        root.addView(sizeCard);

        root.addView(Tj.spacer(this, 16));
        root.addView(sectionTitle("خط المصحف"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout qsizeCard = Tj.row(this);
        qsizeCard.setBackground(Tj.card(this));
        qsizeCard.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        TextView lbl = Tj.text(this, "حجم النص: " + Tj.quranSize(this) + "sp", 15, Tj.ink(this), Tj.ui(this));
        qsizeCard.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView minus = step("−", -2, lbl);
        qsizeCard.addView(minus);
        qsizeCard.addView(Tj.spacer(this, 1));
        qsizeCard.addView(step("+", 2, lbl));
        root.addView(qsizeCard);

        root.addView(Tj.spacer(this, 16));
        root.addView(sectionTitle("التخزين"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout storageCard = Tj.col(this);
        storageCard.setBackground(Tj.card(this));
        storageCard.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        storageValue = Tj.text(this, "", 15, Tj.ink(this), Tj.ui(this));
        storageCard.addView(storageValue);
        storageCard.addView(Tj.spacer(this, 4));
        storageCard.addView(Tj.text(this, "الصوت بيتنزّل مرة ويتخزن على الجهاز، ويشتغل بعدها بدون نت.",
                12, Tj.inkSoft(this), Tj.ui(this)));
        storageCard.addView(Tj.spacer(this, 8));
        TextView clear = Tj.text(this, "امسح الصوت المنزّل", 12, Tj.accent(this), Tj.uiBold(this));
        clear.setPadding(0, Tj.dp(this, 12), 0, Tj.dp(this, 12));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Audio.clear(SettingsActivity.this);
                refreshStorage();
                Tj.toast(SettingsActivity.this, "اتمسح");
            }
        });
        storageCard.addView(clear);
        root.addView(storageCard);
        refreshStorage();

        root.addView(Tj.spacer(this, 16));
        root.addView(sectionTitle("المصادر والحقوق"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout creditsCard = Tj.col(this);
        creditsCard.setBackground(Tj.card(this));
        creditsCard.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        creditsCard.addView(Tj.text(this, "التلاوات من Quran Foundation · نص المصحف · المصادر العلمية · الخطوط",
                15, Tj.ink(this), Tj.uiBold(this)));
        creditsCard.addView(Tj.spacer(this, 4));
        creditsCard.addView(Tj.text(this, "اسم كل قارئ ومصحفه، وترخيص كل مصدر. اضغط للتفاصيل.",
                12, Tj.inkSoft(this), Tj.ui(this)));
        creditsCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, SourcesActivity.class));
            }
        });
        root.addView(creditsCard);

        root.addView(Tj.spacer(this, 16));
        root.addView(sectionTitle("عن التطبيق"));
        root.addView(Tj.spacer(this, 8));
        LinearLayout about = Tj.col(this);
        about.setBackground(Tj.card(this));
        about.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        about.addView(Tj.text(this, "أحكام التجويد · النسخة " + version(), 15, Tj.ink(this), Tj.uiBold(this)));
        about.addView(Tj.spacer(this, 4));
        about.addView(Tj.text(this, Content.verifiedRules() + " حكمًا متحققًا بمصادره، و"
                + MainActivity.format(Content.indexPositions()) + " موضعًا في فهرس الأحكام، و"
                + Content.ayahCount() + " آية.", 12, Tj.inkSoft(this), Tj.ui(this)));
        about.addView(Tj.spacer(this, 8));
        about.addView(Tj.text(this, "التلاوات من Quran Foundation (quran.com) بموجب شروط استخدام المطوّرين. التسجيلات ملك أصحابها من القراء ومنتجيها. التطبيق مجاني، بلا إعلانات وبلا بيع.",
                12, Tj.inkSoft(this), Tj.ui(this)));
        root.addView(about);
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) { return "0.1"; }
    }

    private void refreshStorage() {
        if (storageValue != null) {
            storageValue.setText("الصوت المنزّل: " + PlayerActivity.mb(Audio.size(this) + Audio.examplesSize(this)));
        }
    }

    private TextView step(String s, final int delta, final TextView lbl) {
        TextView b = Tj.text(this, s, 20, Tj.ink(this), Tj.uiBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.round(this, Tj.surfAlt(this), 14));
        b.setMinimumWidth(Tj.dp(this, 48));
        b.setMinimumHeight(Tj.dp(this, 48));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int size = Tj.quranSize(SettingsActivity.this) + delta;
                if (size < 20) size = 20;
                if (size > 44) size = 44;
                Tj.prefs().edit().putInt("quranSize", size).apply();
                lbl.setText("حجم النص: " + size + "sp");
            }
        });
        return b;
    }

    private TextView sectionTitle(String s) {
        return Tj.text(this, s, 20, Tj.ink(this), Tj.uiBold(this));
    }

    private void showCredits() {
        JSONObject c = Content.credits();
        StringBuilder sb = new StringBuilder();
        try {
            sb.append(c.getJSONObject("app").optString("terms")).append("\n\n");
            sb.append("نص المصحف: ").append(c.getJSONObject("quran").optString("text")).append("\n\n");
            sb.append("القراء:\n");
            JSONArray audio = c.optJSONArray("audio");
            for (int i = 0; i < audio.length(); i++) {
                JSONObject r = audio.getJSONObject(i);
                sb.append("• ").append(r.optString("attribution")).append("\n");
                sb.append("  المصدر: ").append(r.optString("source", "mp3quran.net")).append("\n");
            }
            JSONObject rights = c.optJSONObject("audioRights");
            if (rights != null) {
                sb.append("\nحقوق الصوت:\n");
                sb.append(rights.optString("basis")).append("\n");
                sb.append(rights.optString("source")).append("\n");
                sb.append(rights.optString("note")).append("\n");
                sb.append(rights.optString("everyayah")).append("\n");
            }
            sb.append("\n").append(c.getJSONObject("app").optString("terms")).append("\n");
            sb.append(c.getJSONObject("app").optString("data")).append("\n");
            sb.append("\nالمصادر العلمية:\n");
            JSONArray works = c.optJSONArray("works");
            for (int i = 0; i < works.length(); i++) {
                JSONObject w = works.getJSONObject(i);
                sb.append("• ").append(w.optString("work")).append(" — ").append(w.optString("author")).append("\n");
            }
            sb.append("\n").append(c.optString("citationPolicy")).append("\n\n");
            sb.append("الخطوط: Amiri Quran · Noto Naskh Arabic · Noto Kufi Arabic (SIL OFL 1.1)");
        } catch (Exception e) {
            sb.append("تعذر قراءة بيانات المصادر.");
        }
        new AlertDialog.Builder(this)
                .setTitle("المصادر والحقوق")
                .setMessage(sb.toString())
                .setPositiveButton("تمام", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { }
                })
                .show();
    }
}
