package com.fathyoman.tajweed;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReaderActivity extends BaseActivity {

    private static final String PREF_COLOR = "tjColorMode";
    private static final String OFF = "off";
    private static final String ALL = "all";

    private int surah = 1;
    private LinearLayout textHolder;
    private TextView headView;
    private TextView colorBtn;

    @Override protected String title() { return "المصحف"; }
    @Override protected int tab() { return 1; }

    private String mode() {
        String m = Tj.prefs().getString(PREF_COLOR, OFF);
        return m == null || m.length() == 0 ? OFF : m;
    }

    private void setMode(String m) {
        Tj.prefs().edit().putString(PREF_COLOR, m).apply();
        render();
    }

    @Override protected View content() {
        if (getIntent().hasExtra("surah")) surah = getIntent().getIntExtra("surah", 1);
        if (getIntent().hasExtra("colorMode")) {
            Tj.prefs().edit().putString(PREF_COLOR, getIntent().getStringExtra("colorMode")).apply();
        }

        LinearLayout root = Tj.col(this);

        LinearLayout bar = Tj.row(this);
        TextView pick = Tj.text(this, "", 15, Tj.primary(this), Tj.uiBold(this));
        pick.setBackground(Tj.card(this));
        pick.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
        pick.setMinimumHeight(Tj.dp(this, 48));
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickSurah(); }
        });
        bar.addView(pick, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headView = pick;

        bar.addView(Tj.spacer(this, 1));
        colorBtn = sizeButton("تلوين");
        colorBtn.setTextSize(13);
        colorBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickColor(); }
        });
        bar.addView(colorBtn);
        bar.addView(Tj.spacer(this, 1));
        TextView minus = sizeButton("−");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resize(-2); }
        });
        bar.addView(minus);
        bar.addView(Tj.spacer(this, 1));
        TextView plus = sizeButton("+");
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resize(2); }
        });
        bar.addView(plus);
        root.addView(bar);
        root.addView(Tj.spacer(this, 12));

        textHolder = Tj.col(this);
        textHolder.setBackground(Tj.round(this, Tj.surface(this), 18));
        textHolder.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
        root.addView(textHolder);
        render();
        return scroll(root);
    }

    private TextView sizeButton(String s) {
        TextView b = Tj.text(this, s, 20, Tj.ink(this), Tj.uiBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tj.card(this));
        b.setMinimumWidth(Tj.dp(this, 48));
        b.setMinimumHeight(Tj.dp(this, 48));
        return b;
    }

    private void resize(int delta) {
        int size = Tj.quranSize(this) + delta;
        if (size < 20) size = 20;
        if (size > 44) size = 44;
        Tj.prefs().edit().putInt("quranSize", size).apply();
        render();
    }

    private static double ruleRank(String rule) {
        if (rule.contains("idgham") || rule.contains("idghaam")) return 6;
        if (rule.contains("ikhfa")) return 5;
        if (rule.contains("iqlab")) return 4;
        if (rule.contains("ghunn")) return 3;
        if (rule.contains("madd")) return 2;
        if (rule.contains("qalqalah")) return 1.5;
        return 1;
    }

    /** Arabic label for a rule id; rules.json labels win, otherwise a standard tajweed name. */
    static String ruleLabel(String id) {
        try {
            org.json.JSONObject r = Content.rule(id);
            if (r != null) {
                String l = r.optString("label", "");
                if (l.length() > 0) return l;
            }
        } catch (Exception ignored) { }
        return baseLabel(id);
    }

    private static String baseLabel(String id) {
        switch (id) {
            case "lam_shamsiyya":        return "لام شمسية";
            case "lam_qamariyya":        return "لام قمرية";
            case "madd_tabeei":          return "مد طبيعي";
            case "madd_arid_lilsukun":   return "مد عارض للسكون";
            case "madd_silah_sughra":    return "مد الصلة الصغرى";
            case "madd_silah_kubra":     return "مد الصلة الكبرى";
            case "ghunna_mushaddadah":   return "غنة مشددة";
            case "qalqalah_kubra":       return "قلقلة كبرى";
            case "tafkhim_istila":       return "تفخيم حروف الاستعلاء";
            case "waqf_muanaqa":         return "وقف المعانقة";
            case "waqf_wasl_awla":       return "الوصل أولى";
            case "waqf_waqf_awla":       return "الوقف أولى";
            case "waqf_jawaz":           return "وقف جائز";
            case "waqf_la":              return "لا وقف";
            case "waqf_lazim":           return "وقف لازم";
            case "ishmam_sad":           return "إشمام الصاد";
            case "sakt":                 return "سكت";
            default:                     return id;
        }
    }

    /** Rule id -> occurrences in the current surah, most frequent first. */
    private List<String> rulesInSurah() {
        final Map<String, Integer> counts = new HashMap<>();
        int n = Content.surahAyat(surah);
        for (int i = 1; i <= n; i++) {
            JSONArray ps = Content.positions(surah, i);
            if (ps == null) continue;
            for (int j = 0; j < ps.length(); j++) {
                JSONArray p = ps.optJSONArray(j);
                if (p == null || p.length() < 1) continue;
                String rule = p.optString(0);
                Integer c = counts.get(rule);
                counts.put(rule, c == null ? 1 : c + 1);
            }
        }
        List<String> ids = new ArrayList<>(counts.keySet());
        Collections.sort(ids, new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return counts.get(b) - counts.get(a);
            }
        });
        return ids;
    }

    private void pickColor() {
        final List<String> ids = rulesInSurah();
        final List<String> keys = new ArrayList<>();
        final List<String> values = new ArrayList<>();
        String m = mode();
        keys.add(OFF);
        values.add((OFF.equals(m) ? "✓ " : "") + "بدون تلوين");
        keys.add(ALL);
        values.add((ALL.equals(m) ? "✓ " : "") + "كل الأحكام معًا");
        for (String id : ids) {
            keys.add(id);
            values.add((id.equals(m) ? "✓ " : "") + ruleLabel(id));
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("تلوين الأحكام");
        b.setItems(values.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int which) {
                setMode(keys.get(which));
            }
        });
        b.show();
    }

    private void render() {
        String m = mode();
        headView.setText("سورة " + Content.surahName(surah) + " · " + MainActivity.format(Content.surahAyat(surah)) + " آية");
        colorBtn.setTextColor(OFF.equals(m) ? Tj.inkSoft(this) : Tj.primary(this));
        textHolder.removeAllViews();

        int size = Tj.quranSize(this);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        LinkedHashMap<String, Integer> legend = new LinkedHashMap<>();
        Map<String, Integer> keyCount = new HashMap<>();
        Map<String, String> keyTopRule = new HashMap<>();
        int n = Content.surahAyat(surah);
        for (int i = 1; i <= n; i++) {
            String a = Content.ayah(surah, i);
            if (i == 1 && surah != 1 && surah != 9) {
                String bs = Content.ayah(1, 1);
                if (a.startsWith(bs)) {
                    TextView bsm = new TextView(this);
                    bsm.setText(bs);
                    bsm.setTextSize(size);
                    bsm.setTextColor(Tj.ink(this));
                    bsm.setTypeface(Tj.quran(this));
                    bsm.setGravity(Gravity.CENTER);
                    bsm.setTextDirection(View.TEXT_DIRECTION_RTL);
                    textHolder.addView(bsm);
                    textHolder.addView(Tj.spacer(this, 10));
                    a = a.substring(bs.length());
                }
            }
            int alen = a.length();
            int[] ws = new int[alen + 1];
            int[] we = new int[alen + 1];
            int wc = 0, k = 0;
            while (k < alen) {
                while (k < alen && Character.isWhitespace(a.charAt(k))) k++;
                if (k >= alen) break;
                int s0 = k;
                while (k < alen && !Character.isWhitespace(a.charAt(k))) k++;
                ws[wc] = s0;
                we[wc] = k;
                wc++;
            }
            // whole-word colouring: a span never starts or ends inside a word,
            // so Arabic shaping inside the word is untouched.
            Map<Integer, HashSet<String>> wordRules = new HashMap<>();
            if (!OFF.equals(m)) {
                JSONArray ps = Content.positions(surah, i);
                if (ps != null) {
                    for (int j = 0; j < ps.length(); j++) {
                        JSONArray p = ps.optJSONArray(j);
                        if (p == null || p.length() < 5) continue;
                        String rule = p.optString(0);
                        int st = p.optInt(3);
                        if (st < 0 || st >= alen) continue;
                        int wi = -1;
                        for (int q = 0; q < wc; q++) {
                            if (st >= ws[q] && st < we[q]) { wi = q; break; }
                        }
                        if (wi < 0) continue;
                        HashSet<String> set = wordRules.get(wi);
                        if (set == null) { set = new HashSet<>(); wordRules.put(wi, set); }
                        set.add(rule);
                    }
                }
            }
            for (int q = 0; q < wc; q++) {
                if (q > 0) sb.append(' ');
                int base = sb.length();
                sb.append(a, ws[q], we[q]);
                HashSet<String> set = wordRules.get(q);
                String chosen = null;
                if (set != null && !set.isEmpty()) {
                    if (ALL.equals(m)) {
                        for (String r : set) {
                            if (chosen == null || ruleRank(r) > ruleRank(chosen)) chosen = r;
                        }
                    } else if (set.contains(m)) {
                        chosen = m;
                    }
                }
                if (chosen != null) {
                    String key = Content.colorKey(chosen);
                    int col = Tj.hukm(this, key);
                    sb.setSpan(new ForegroundColorSpan(col), base, sb.length(),
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if (!legend.containsKey(key)) legend.put(key, col);
                    Integer c = keyCount.get(key);
                    keyCount.put(key, c == null ? 1 : c + 1);
                    if (!keyTopRule.containsKey(key)) keyTopRule.put(key, chosen);
                }
            }
            sb.append(" ﴿").append(toArabic(i)).append("﴾ ");
        }

        if (!legend.isEmpty()) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout key = Tj.row(this);
            key.setPadding(0, 0, 0, Tj.dp(this, 10));
            for (final Map.Entry<String, Integer> e : legend.entrySet()) {
                LinearLayout chip = Tj.row(this);
                chip.setGravity(Gravity.CENTER_VERTICAL);
                chip.setBackground(Tj.card(this));
                chip.setPadding(Tj.dp(this, 8), Tj.dp(this, 6), Tj.dp(this, 8), Tj.dp(this, 6));
                chip.setMinimumHeight(Tj.dp(this, 40));
                View dot = new View(this);
                dot.setBackground(Tj.round(this, e.getValue(), 4));
                chip.addView(dot, new LinearLayout.LayoutParams(Tj.dp(this, 8), Tj.dp(this, 8)));
                String chipName = Tj.hukmName(e.getKey());
                if (chipName.length() == 0) {
                    String topRule = keyTopRule.get(e.getKey());
                    chipName = topRule == null ? "أخرى" : ruleLabel(topRule);
                }
                TextView label = Tj.text(this, chipName, 11, Tj.inkSoft(this), Tj.ui(this));
                label.setPadding(Tj.dp(this, 4), 0, 0, 0);
                chip.addView(label);
                final String top = keyTopRule.get(e.getKey());
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (top != null) setMode(top);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.leftMargin = Tj.dp(this, 4);
                lp.rightMargin = Tj.dp(this, 4);
                key.addView(chip, lp);
            }
            hs.addView(key);
            textHolder.addView(hs);
        }

        TextView t = new TextView(this);
        t.setText(sb, TextView.BufferType.SPANNABLE);
        t.setTextSize(size);
        t.setTextColor(Tj.ink(this));
        t.setTypeface(Tj.quran(this));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0f, 1.65f);
        if (Build.VERSION.SDK_INT >= 23) t.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        t.setGravity(Gravity.RIGHT);
        textHolder.addView(t);

        textHolder.addView(Tj.spacer(this, 12));
        LinearLayout foot = Tj.row(this);
        foot.setGravity(Gravity.CENTER);
        TextView play = Tj.text(this, "استمع للسورة", 15, Tj.primary(this), Tj.uiBold(this));
        play.setBackground(Tj.card(this));
        play.setPadding(Tj.dp(this, 16), Tj.dp(this, 12), Tj.dp(this, 16), Tj.dp(this, 12));
        play.setMinimumHeight(Tj.dp(this, 48));
        play.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent it = new Intent(ReaderActivity.this, PlayerActivity.class);
                it.putExtra("surah", surah);
                startActivity(it);
            }
        });
        foot.addView(play);
        textHolder.addView(foot);
    }

    private void pickSurah() {
        final String[] names = new String[114];
        for (int i = 1; i <= 114; i++) names[i - 1] = toArabic(i) + ". " + Content.surahName(i);
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("اختر السورة");
        b.setItems(names, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int which) {
                surah = which + 1;
                render();
            }
        });
        b.show();
    }

    static String toArabic(int n) {
        String digits = "٠١٢٣٤٥٦٧٨٩";
        StringBuilder sb = new StringBuilder();
        for (char c : String.valueOf(n).toCharArray()) sb.append(digits.charAt(c - '0'));
        return sb.toString();
    }
}
