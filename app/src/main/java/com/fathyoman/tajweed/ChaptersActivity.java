package com.fathyoman.tajweed;

import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.List;

public class ChaptersActivity extends BaseActivity {

    private String selected;
    private LinearLayout listHolder;
    private HorizontalScrollView chips;

    @Override protected String title() { return "فهرس الأبواب"; }
    @Override protected int tab() { return 1; }

    @Override protected View content() {
        String fromIntent = getIntent().getStringExtra("chapter");
        List<JSONObject> chs = Content.chapterList();
        selected = fromIntent != null ? fromIntent : (chs.isEmpty() ? "" : chs.get(0).optString("id"));

        LinearLayout root = Tj.col(this);
        chips = new HorizontalScrollView(this);
        chips.setHorizontalScrollBarEnabled(false);
        chips.setClipToPadding(false);
        chips.setPadding(Tj.dp(this, 4), 0, Tj.dp(this, 4), 0);
        root.addView(chips);
        root.addView(Tj.spacer(this, 12));

        listHolder = Tj.col(this);
        root.addView(listHolder);
        renderChips();
        renderList();
        return scroll(root);
    }

    private void renderChips() {
        LinearLayout row = Tj.row(this);
        final TextView[] selHolder = new TextView[1];
        row.setPadding(Tj.dp(this, 12), 0, Tj.dp(this, 12), 0);
        for (final JSONObject ch : Content.chapterList()) {
            boolean on = ch.optString("id").equals(selected);
            int color = Tj.hukm(this, ch.optString("color"));
            TextView chip = Tj.text(this, ch.optString("title"), 12,
                    on ? Color.WHITE : Tj.ink(this), on ? Tj.uiBold(this) : Tj.ui(this));
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(on ? Tj.pill(this, color) : Tj.card(this));
            chip.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
            chip.setMinimumHeight(Tj.dp(this, 48));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Tj.dp(this, 4);
            lp.rightMargin = Tj.dp(this, 4);
            if (on) selHolder[0] = chip;
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selected = ch.optString("id");
                    renderChips();
                    renderList();
                }
            });
            row.addView(chip, lp);
        }
        chips.removeAllViews();
        chips.addView(row);
        chips.post(new Runnable() {
            @Override public void run() {
                if (selHolder[0] == null) return;
                int x = selHolder[0].getLeft() - Tj.dp(ChaptersActivity.this, 12);
                chips.scrollTo(Math.max(0, x), 0);
            }
        });
    }

    private void renderList() {
        listHolder.removeAllViews();
        JSONObject chapter = null;
        for (JSONObject ch : Content.chapterList()) {
            if (ch.optString("id").equals(selected)) chapter = ch;
        }
        if (chapter == null) return;

        TextView head = Tj.text(this, chapter.optString("title"), 24, Tj.ink(this), Tj.display(this));
        listHolder.addView(head);
        listHolder.addView(Tj.spacer(this, 4));
        listHolder.addView(Tj.text(this, MainActivity.format(Content.chapterPositions(chapter)) + " موضعًا في المصحف",
                12, Tj.inkSoft(this), Tj.ui(this)));
        listHolder.addView(Tj.spacer(this, 12));

        List<JSONObject> rules = Content.rulesOf(chapter);
        if (rules.isEmpty()) {
            LinearLayout card = Tj.stripeCard(this, Tj.inkSoft(this));
            LinearLayout in = Tj.inner(card);
            in.addView(Tj.text(this, "هذا الباب قيد التحقق", 15, Tj.ink(this), Tj.uiBold(this)));
            in.addView(Tj.spacer(this, 4));
            in.addView(Tj.text(this, "لم يُعتمد بعد في فهرس المواضع، فمفيش هنا حكم بلا مصدر.",
                    12, Tj.inkSoft(this), Tj.ui(this)));
            listHolder.addView(card);
            return;
        }
        for (final JSONObject r : rules) {
            int color = Tj.hukm(this, Content.colorKey(r.optString("id")));
            LinearLayout card = Tj.stripeCard(this, color);
            LinearLayout in = Tj.inner(card);
            in.addView(Tj.text(this, r.optString("label"), 17, Tj.ink(this), Tj.uiBold(this)));
            in.addView(Tj.spacer(this, 4));
            String def = r.optString("definition");
            TextView d = Tj.text(this, def, 12, Tj.inkSoft(this), Tj.ui(this));
            d.setMaxLines(2);
            in.addView(d);
            in.addView(Tj.spacer(this, 8));
            LinearLayout meta = Tj.row(this);
            TextView pos = Tj.text(this, MainActivity.format(r.optInt("positions")) + " موضعًا", 12, color, Tj.uiBold(this));
            meta.addView(pos);
            meta.addView(Tj.spacer(this, 1));
            TextView ay = Tj.text(this, "في " + MainActivity.format(r.optInt("ayat")) + " آية", 12, Tj.inkSoft(this), Tj.ui(this));
            meta.addView(ay);
            in.addView(meta);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent it = new Intent(ChaptersActivity.this, HukmActivity.class);
                    it.putExtra("rule", r.optString("id"));
                    startActivity(it);
                }
            });
            listHolder.addView(card);
            listHolder.addView(Tj.spacer(this, 12));
        }
    }
}
