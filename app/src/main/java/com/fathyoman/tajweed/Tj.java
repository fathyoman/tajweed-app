package com.fathyoman.tajweed;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Design tokens «حبر وزنجفر» + theme + small view helpers. */
public class Tj {

    public static final int PAPER_L = 0xFFF5EEDF, SURFACE_L = 0xFFFFFAF0, SURFALT_L = 0xFFEDE4D0,
            INK_L = 0xFF1B2440, INKSOFT_L = 0xFF5B6580, LINE_L = 0xFFDCD0B6, PRIMARY_L = 0xFF233F73,
            ONPRIMARY_L = 0xFFFFF9EC, ACCENT_L = 0xFFB23E2E, GOLD_L = 0xFFA9812A, SUCCESS_L = 0xFF2F7D55;

    public static final int PAPER_D = 0xFF10162A, SURFACE_D = 0xFF192140, SURFALT_D = 0xFF222C50,
            INK_D = 0xFFEFE7D4, INKSOFT_D = 0xFFA3ABC4, LINE_D = 0xFF2E3960, PRIMARY_D = 0xFF8FB0F0,
            ONPRIMARY_D = 0xFF0E1530, ACCENT_D = 0xFFE58A74, GOLD_D = 0xFFD8B25A, SUCCESS_D = 0xFF6FCB98;

    private static Typeface fQuran, fDisplay, fUi, fUiBold, fUiKufi, fUiAmiri, fUiBoldBase;
    private static SharedPreferences prefs;

    public static void init(Context c) {
        if (prefs == null) prefs = c.getApplicationContext()
                .getSharedPreferences("tajweed", Context.MODE_PRIVATE);
    }

    public static SharedPreferences prefs() { return prefs; }

    /* ---------- theme ---------- */
    public static boolean dark(Context c) {
        String t = prefs().getString("theme", "system");
        if ("dark".equals(t)) return true;
        if ("light".equals(t)) return false;
        int m = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return m == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int paper(Context c) { return dark(c) ? PAPER_D : PAPER_L; }
    public static int surface(Context c) { return dark(c) ? SURFACE_D : SURFACE_L; }
    public static int surfAlt(Context c) { return dark(c) ? SURFALT_D : SURFALT_L; }
    public static int ink(Context c) { return dark(c) ? INK_D : INK_L; }
    public static int inkSoft(Context c) { return dark(c) ? INKSOFT_D : INKSOFT_L; }
    public static int line(Context c) { return dark(c) ? LINE_D : LINE_L; }
    public static int primary(Context c) { return dark(c) ? PRIMARY_D : PRIMARY_L; }
    public static int onPrimary(Context c) { return dark(c) ? ONPRIMARY_D : ONPRIMARY_L; }
    public static int accent(Context c) { return dark(c) ? ACCENT_D : ACCENT_L; }
    public static int gold(Context c) { return dark(c) ? GOLD_D : GOLD_L; }
    public static int success(Context c) { return dark(c) ? SUCCESS_D : SUCCESS_L; }

    /** Hukm colour from the design tokens (color.hukm light/dark). */
    public static int hukm(Context c, String key) {
        boolean d = dark(c);
        if (key == null) return inkSoft(c);
        switch (key) {
            case "ghunna":     return d ? 0xFF5FD08F : 0xFF2F8F5B;
            case "ikhfa":      return d ? 0xFFF09A52 : 0xFFCC6B22;
            case "idghamBila": return d ? 0xFF6FB1EA : 0xFF2F78B5;
            case "iqlab":      return d ? 0xFFBE8EEA : 0xFF8A55B3;
            case "izhar":      return d ? 0xFFA5ABBB : 0xFF6A7080;
            case "qalqala":    return d ? 0xFFF07A7A : 0xFFC23B3B;
            case "madd":       return d ? 0xFFEE74AC : 0xFFB3306F;
            case "accent":     return accent(c);
            case "success":    return success(c);
            case "primary":    return primary(c);
            default:           return inkSoft(c);
        }
    }

    public static String hukmName(String key) {
        if (key == null) return "";
        switch (key) {
            case "ghunna": return "غنة";
            case "ikhfa": return "إخفاء";
            case "idghamBila": return "إدغام";
            case "iqlab": return "إقلاب";
            case "izhar": return "إظهار";
            case "qalqala": return "قلقلة";
            case "madd": return "مدّ";
            case "accent": return "تفخيم";
            case "success": return "ترقيق";
            default: return "";
        }
    }

    /* ---------- type ---------- */
    public static Typeface quran(Context c) {
        if (fQuran == null) fQuran = Typeface.createFromAsset(c.getAssets(), "fonts/UthmanicHafs.ttf");
        return fQuran;
    }
    public static Typeface display(Context c) {
        if (fDisplay == null) fDisplay = Typeface.createFromAsset(c.getAssets(), "fonts/NotoKufiArabic.ttf");
        return fDisplay;
    }
    /** خط القراءة المختار في الإعدادات: naskh (افتراضي) / kufi / amiri. الآيات مش بتتأثر — دايماً Uthmani. */
    public static String fontKey() {
        String k = prefs().getString("uiFont", "naskh");
        return k == null || k.length() == 0 ? "naskh" : k;
    }

    public static Typeface ui(Context c) {
        String k = fontKey();
        if ("kufi".equals(k)) {
            if (fUiKufi == null) fUiKufi = Typeface.createFromAsset(c.getAssets(), "fonts/NotoKufiArabic.ttf");
            return fUiKufi;
        }
        if ("amiri".equals(k)) {
            if (fUiAmiri == null) fUiAmiri = Typeface.createFromAsset(c.getAssets(), "fonts/AmiriQuran-Regular.ttf");
            return fUiAmiri;
        }
        if (fUi == null) fUi = Typeface.createFromAsset(c.getAssets(), "fonts/NotoNaskhArabic.ttf");
        return fUi;
    }

    public static Typeface uiBold(Context c) {
        Typeface base = ui(c);
        if (fUiBold == null || fUiBoldBase != base) {
            fUiBold = Typeface.create(base, Typeface.BOLD);
            fUiBoldBase = base;
        }
        return fUiBold;
    }

    /* ---------- units ---------- */
    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    /* ---------- drawables ---------- */
    public static GradientDrawable round(Context c, int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    public static GradientDrawable card(Context c) {
        GradientDrawable d = round(c, surface(c), 18);
        d.setStroke(dp(c, 1), line(c));
        return d;
    }

    public static GradientDrawable pill(Context c, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, 999));
        return d;
    }

    /* ---------- views ---------- */
    /** مقياس حجم النص من الإعدادات: صغير / متوسط / كبير. */
    public static float textScale() {
        if (prefs() == null) return 1f;
        String k = prefs().getString("textScale", "m");
        if ("s".equals(k)) return 0.92f;
        if ("l".equals(k)) return 1.15f;
        return 1f;
    }

    public static TextView text(Context c, String s, float sizeSp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sizeSp * textScale());
        t.setTextColor(color);
        if (tf != null) t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        applyLineHeight(t, sizeSp * textScale(), tf);
        return t;
    }

    /* ---------- سلم الطباعة (sp) — مصدر واحد لكل مقاسات النص ---------- */
    public static final float T_TITLE = 28, T_BAR = 20, T_PAGE = 24, T_CARD = 18, T_ROW = 16,
            T_READ = 17, T_SECOND = 16, T_META = 14, T_SMALL = 13, T_TAB = 12, T_AYAH = 26, T_AYAH_TAFSIR = 28;
    /* المسافات (dp) */
    public static final float S_SCREEN = 16, S_CARD = 16, S_BETWEEN_CARDS = 12, S_SECTION = 20, S_TIGHT = 4;

    /** ارتفاع السطر بالـsp لكل مقاس، من سلم الطباعة في مواصفات الواجهة. */
    private static float lineHeightSp(float sizeSp, Typeface tf) {
        if (tf != null && tf == fQuran) return sizeSp * 2f;   // سطر الآية
        int s = Math.round(sizeSp);
        switch (s) {
            case 28: return 36;
            case 26: return 34;
            case 24: return 32;
            case 22: return 30;
            case 20: return 28;
            case 18: return 26;
            case 17: return 28;
            case 16: return 26;
            case 15: return 24;
            case 14: return 22;
            case 13: return 20;
            case 12: return 18;
            case 11: return 16;
            case 10: return 15;
            default: return Math.round(sizeSp * 1.6f);
        }
    }

    private static void applyLineHeight(TextView t, float sizeSp, Typeface tf) {
        float target = lineHeightSp(sizeSp, tf) * t.getResources().getDisplayMetrics().scaledDensity;
        Paint.FontMetrics fm = t.getPaint().getFontMetrics();
        float natural = fm.descent - fm.ascent;
        t.setLineSpacing(Math.max(0f, target - natural), 1f);
    }

    /** عدد + اسم بصيغة عربية صحيحة وبأرقام غربية: «درس واحد» / «درسين» / «3 دروس» / «11 درس». */
    /** يحوّل أي أرقام هندية جوه نص من بيانات لصيغة غربية، ويعزل النطاق LTR. */
    public static String western(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder(v.length());
        for (char c : v.toCharArray()) {
            if (c >= '\u0660' && c <= '\u0669') sb.append((char) ('0' + (c - '\u0660')));
            else sb.append(c);
        }
        return sb.toString();
    }

    /** يعزل أي نطاق أرقام جوه نص عربي (مثال «ص 19-20») باتجاه LTR. */
    public static String isoRange(String v) {
        String w = western(v);
        if (w.length() == 0) return w;
        return w.replaceAll("([0-9]+)[\\-\\u2013]([0-9]+)", "\u2066$1\u2013$2\u2069");
    }

    /** نطاق أرقام معزول LTR: «19-20» مايتقلبش جوه جملة عربية. */
    public static String range(int a, int b) {
        String v = b > a ? a + "\u2013" + b : String.valueOf(a);
        return "\u2066" + v + "\u2069";
    }

    /** زي count بس بصيغة «59 درسًا» للجمع الكثير. */
    public static String countAcc(int n, String singular, String dual, String plural) {
        if (n >= 11) return n + " " + singular + "\u064b\u0627";
        return count(n, singular, dual, plural);
    }

    public static String count(int n, String singular, String dual, String plural) {
        if (n == 1) return singular + " واحد";
        if (n == 2) return dual;
        if (n >= 3 && n <= 10) return n + " " + plural;
        return n + " " + singular;
    }

    public static TextView caption(Context c, String s) {
        return text(c, s, 12, inkSoft(c), ui(c));
    }

    public static TextView body(Context c, String s) {
        return text(c, s, 15, ink(c), ui(c));
    }

    public static TextView title(Context c, String s) {
        return text(c, s, 20, ink(c), uiBold(c));
    }

    public static TextView h2(Context c, String s) {
        return text(c, s, 24, ink(c), display(c));
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Card with the signature coloured margin stripe (right edge in RTL). */
    public static LinearLayout stripeCard(Context c, int stripeColor) {
        LinearLayout card = row(c);
        card.setBackground(card(c));
        card.setClipToOutline(true);
        View stripe = new View(c);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(c, 6), ViewGroup.LayoutParams.MATCH_PARENT);
        stripe.setBackgroundColor(stripeColor);
        card.addView(stripe, sp);
        LinearLayout inner = col(c);
        inner.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        card.addView(inner, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.setTag(inner);
        return card;
    }

    public static LinearLayout inner(LinearLayout stripeCard) {
        return (LinearLayout) stripeCard.getTag();
    }

    public static View spacer(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, h)));
        return v;
    }

    public static void margins(View v, int l, int t, int r, int b) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) lp).setMargins(l, t, r, b);
        }
    }

    public static LinearLayout.LayoutParams lp(Context c, int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static int quranSize(Context c) {
        int s = prefs().getInt("quranSize", 26);
        return s;
    }

    public static void toast(Context c, String s) {
        android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    public static int alpha(int color, float a) {
        return Color.argb(Math.round(a * 255), Color.red(color), Color.green(color), Color.blue(color));
    }
}
