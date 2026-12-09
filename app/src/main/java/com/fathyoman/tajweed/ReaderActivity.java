package com.fathyoman.tajweed;

import android.app.AlertDialog;
import android.graphics.Color;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.LinkedHashMap;

public class ReaderActivity extends BaseActivity {

    private int surah = 1;
    private LinearLayout textHolder;
    private TextView headView;

    @Override protected String title() { return "المصحف"; }
    @Override protected int tab() { return 2; }

    @Override protected View content() {
        if (getIntent().hasExtra("surah")) surah = getIntent().getIntExtra("surah", 1);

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

    private void render() {
        headView.setText("سورة " + Content.surahName(surah) + " · " + MainActivity.format(Content.surahAyat(surah)) + " آية");
        textHolder.removeAllViews();

        int size = Tj.quranSize(this);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        LinkedHashMap<String, Integer> legend = new LinkedHashMap<>();
        int n = Content.surahAyat(surah);
        for (int i = 1; i <= n; i++) {
            String a = Content.ayah(surah, i);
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
            java.util.HashMap<Integer, String> wordRule = new java.util.HashMap<>();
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
                    String cur = wordRule.get(wi);
                    if (cur == null || ruleRank(rule) > ruleRank(cur)) wordRule.put(wi, rule);
                }
            }
            for (int q = 0; q < wc; q++) {
                if (q > 0) sb.append(' ');
                int base = sb.length();
                sb.append(a, ws[q], we[q]);
                String rule = wordRule.get(q);
                if (rule != null) {
                    String key = Content.colorKey(rule);
                    int col = Tj.hukm(this, key);
                    sb.setSpan(new ForegroundColorSpan(col), base, sb.length(),
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if (!legend.containsKey(key)) legend.put(key, col);
                }
            }
            sb.append(" ﴿").append(toArabic(i)).append("﴾ ");
        }

        if (!legend.isEmpty()) {
            LinearLayout key = Tj.row(this);
            key.setPadding(0, Tj.dp(this, 10), 0, 0);
            for (java.util.Map.Entry<String, Integer> e : legend.entrySet()) {
                LinearLayout chip = Tj.row(this);
                chip.setGravity(Gravity.CENTER_VERTICAL);
                chip.setBackground(Tj.card(this));
                chip.setPadding(Tj.dp(this, 8), Tj.dp(this, 6), Tj.dp(this, 8), Tj.dp(this, 6));
                View dot = new View(this);
                dot.setBackground(Tj.round(this, e.getValue(), 4));
                chip.addView(dot, new LinearLayout.LayoutParams(Tj.dp(this, 8), Tj.dp(this, 8)));
                TextView label = Tj.text(this, Tj.hukmName(e.getKey()), 11, Tj.inkSoft(this), Tj.ui(this));
                label.setPadding(Tj.dp(this, 4), 0, 0, 0);
                chip.addView(label);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.leftMargin = Tj.dp(this, 4);
                lp.rightMargin = Tj.dp(this, 4);
                key.addView(chip, lp);
            }
            textHolder.addView(key);
        }

        TextView t = new TextView(this);
        t.setText(sb, TextView.BufferType.SPANNABLE);
        t.setTextSize(size);
        t.setTextColor(Tj.ink(this));
        t.setTypeface(Tj.quran(this));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0f, 1.75f);
        if (Build.VERSION.SDK_INT >= 23) t.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        if (Build.VERSION.SDK_INT >= 26) t.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD);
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
