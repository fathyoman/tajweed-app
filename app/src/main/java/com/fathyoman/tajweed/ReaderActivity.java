package com.fathyoman.tajweed;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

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

    private void render() {
        headView.setText("سورة " + Content.surahName(surah) + " · " + Content.surahAyat(surah) + " آية");
        textHolder.removeAllViews();

        int size = Tj.quranSize(this);
        StringBuilder sb = new StringBuilder();
        int n = Content.surahAyat(surah);
        for (int i = 1; i <= n; i++) {
            sb.append(Content.ayah(surah, i));
            sb.append(" ﴿").append(toArabic(i)).append("﴾ ");
        }
        TextView t = Tj.text(this, sb.toString(), size, Tj.ink(this), Tj.quran(this));
        t.setLineSpacing(Tj.dp(this, 14), 1f);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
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
