package com.fathyoman.tajweed;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shell: top bar, scrolling body, 64dp bottom navigation. RTL everywhere. */
public abstract class BaseActivity extends Activity {

    protected FrameLayout body;
    private LinearLayout nav;
    private TextView titleView;
    private LinearLayout topBar;

    protected static final int TAB_NONE = -1;
    protected int tab() { return TAB_NONE; }

    protected abstract String title();
    protected abstract View content();

    /** Show the back arrow instead of the bottom navigation. */
    protected boolean isInner() { return false; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Tj.init(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Tj.paper(this));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        topBar = Tj.row(this);
        topBar.setPadding(Tj.dp(this, 16), Tj.dp(this, 8), Tj.dp(this, 16), Tj.dp(this, 8));
        topBar.setMinimumHeight(Tj.dp(this, 56));
        topBar.setBackgroundColor(Tj.paper(this));

        if (isInner()) {
            TextView back = Tj.text(this, "‹", 30, Tj.ink(this), Tj.uiBold(this));
            back.setGravity(Gravity.CENTER);
            back.setMinimumWidth(Tj.dp(this, 48));
            back.setMinimumHeight(Tj.dp(this, 48));
            back.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { finish(); }
            });
            topBar.addView(back);
        }

        titleView = Tj.text(this, title(), 20, Tj.ink(this), Tj.display(this));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.rightMargin = Tj.dp(this, 8);
        topBar.addView(titleView, tlp);
        root.addView(topBar);

        body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        try {
            body.addView(content());
        } catch (Throwable t) {
            // Never die silently: show what broke so it can be read off a screenshot.
            java.io.StringWriter sw = new java.io.StringWriter();
            t.printStackTrace(new java.io.PrintWriter(sw));
            String trace = sw.toString();
            TextView err = Tj.text(this, "تعذّر عرض هذه الشاشة\n\n" + trace, 12, Tj.ink(this), Tj.ui(this));
            err.setPadding(Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16), Tj.dp(this, 16));
            android.util.Log.e("tajweed", "screen failed: " + title(), t);
            body.addView(err);
        }

        if (!isInner()) root.addView(buildNav());

        setContentView(root);
    }

    protected void setTitleText(String s) { if (titleView != null) titleView.setText(s); }

    /** Scrollable body with the 16dp screen padding from the tokens. */
    protected ScrollView scroll(View inner) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout pad = Tj.col(this);
        pad.setPadding(Tj.dp(this, 16), Tj.dp(this, 8), Tj.dp(this, 16), Tj.dp(this, 88));
        pad.addView(inner);
        sv.addView(pad);
        return sv;
    }

    private View buildNav() {
        nav = Tj.row(this);
        nav.setBackgroundColor(Tj.surface(this));
        nav.setMinimumHeight(Tj.dp(this, 64));
        nav.setElevation(Tj.dp(this, 8));
        nav.setPadding(0, Tj.dp(this, 4), 0, Tj.dp(this, 4));
        nav.setGravity(Gravity.CENTER);
        final Class<?>[] targets = {MainActivity.class, ChaptersActivity.class, ReaderActivity.class,
                PlayerActivity.class, SettingsActivity.class};
        String[] labels = {"الرئيسية", "الأبواب", "المصحف", "المشغّل", "الإعدادات"};
        for (int i = 0; i < labels.length; i++) {
            final Class<?> target = targets[i];
            final boolean active = tab() == i;
            LinearLayout item = Tj.col(this);
            item.setGravity(Gravity.CENTER);
            item.setMinimumWidth(Tj.dp(this, 48));
            View mark = new View(this);
            mark.setBackgroundColor(active ? Tj.primary(this) : 0x00000000);
            item.addView(mark, new LinearLayout.LayoutParams(Tj.dp(this, 18), Tj.dp(this, 3)));
            TextView t = Tj.text(this, labels[i], 12,
                    active ? Tj.primary(this) : Tj.inkSoft(this),
                    active ? Tj.uiBold(this) : Tj.ui(this));
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Tj.dp(this, 6), 0, 0);
            item.addView(t);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (active) return;
                    Intent it = new Intent(BaseActivity.this, target);
                    it.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(it);
                    overridePendingTransition(0, 0);
                }
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return nav;
    }
}
