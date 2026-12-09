package com.fathyoman.tajweed;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class PlayerActivity extends BaseActivity {

    private String reciter = "husary_murattal";
    private LinearLayout listHolder;
    private HorizontalScrollView chipsHolder;
    private TextView status;
    private int targetSurah;

    @Override protected String title() { return "المشغّل"; }
    @Override protected int tab() { return 3; }

    @Override protected View content() {
        if (getIntent().hasExtra("surah")) targetSurah = getIntent().getIntExtra("surah", 0);
        LinearLayout root = Tj.col(this);

        chipsHolder = new HorizontalScrollView(this);
        chipsHolder.setHorizontalScrollBarEnabled(false);
        chipsHolder.setClipToPadding(false);
        chipsHolder.setPadding(Tj.dp(this, 4), 0, Tj.dp(this, 4), 0);
        root.addView(chipsHolder);
        root.addView(Tj.spacer(this, 8));

        status = Tj.text(this, "", 12, Tj.inkSoft(this), Tj.ui(this));
        root.addView(status);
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
        JSONArray rs = Content.reciters();
        for (int i = 0; i < rs.length(); i++) {
            final JSONObject r = rs.optJSONObject(i);
            if (r == null) continue;
            boolean on = r.optString("id").equals(reciter);
            String pkg = r.optString("package");
            String label = r.optString("name") + ("teaching".equals(pkg) ? " · معلم" : "");
            TextView chip = Tj.text(this, label, 12, on ? Color.WHITE : Tj.ink(this),
                    on ? Tj.uiBold(this) : Tj.ui(this));
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(on ? Tj.pill(this, Tj.primary(this)) : Tj.card(this));
            chip.setPadding(Tj.dp(this, 14), Tj.dp(this, 10), Tj.dp(this, 14), Tj.dp(this, 10));
            chip.setMinimumHeight(Tj.dp(this, 48));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Tj.dp(this, 4);
            lp.rightMargin = Tj.dp(this, 4);
            if (on) selHolder[0] = chip;
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    reciter = r.optString("id");
                    renderChips();
                    renderList();
                }
            });
            row.addView(chip, lp);
        }
        chipsHolder.removeAllViews();
        chipsHolder.addView(row);
        chipsHolder.post(new Runnable() {
            @Override public void run() {
                if (selHolder[0] == null) return;
                int x = selHolder[0].getLeft() - Tj.dp(PlayerActivity.this, 12);
                chipsHolder.scrollTo(Math.max(0, x), 0);
            }
        });

        JSONObject rec = Content.reciter(reciter);
        if (rec != null) {
            status.setText(rec.optString("attribution") + "  ·  " + rec.optString("edition"));
        }
    }

    private void renderList() {
        listHolder.removeAllViews();
        for (int s = 1; s <= 114; s++) {
            listHolder.addView(row(s));
            listHolder.addView(Tj.spacer(this, 8));
        }
    }

    private View row(final int surah) {
        boolean local = Audio.has(this, reciter, surah);
        boolean playing = (reciter + ":" + surah).equals(Audio.playingKey());
        int color = playing ? Tj.success(this) : (local ? Tj.primary(this) : Tj.inkSoft(this));

        LinearLayout card = Tj.stripeCard(this, color);
        LinearLayout in = Tj.inner(card);

        LinearLayout top = Tj.row(this);
        TextView name = Tj.text(this, ReaderActivity.toArabic(surah) + ". " + Content.surahName(surah),
                15, Tj.ink(this), Tj.uiBold(this));
        top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView state = Tj.text(this, playing ? "بيتلو الآن" : (local ? "محفوظة" : "تنزيل"), 12, color,
                local || playing ? Tj.uiBold(this) : Tj.ui(this));
        state.setTag("state");
        top.addView(state);
        in.addView(top);

        in.addView(Tj.spacer(this, 2));
        long bytes = Content.audioBytes(reciter, surah);
        int secs = Content.audioDuration(reciter, surah);
        String dur = secs <= 0 ? "" : (secs / 60) + ":" + (secs % 60 < 10 ? "0" : "") + (secs % 60);
        in.addView(Tj.text(this, Content.surahAyat(surah) + " آية · " + mb(bytes) + " · " + dur,
                12, Tj.inkSoft(this), Tj.ui(this)));

        final TextView progress = Tj.text(this, "", 12, Tj.inkSoft(this), Tj.ui(this));
        progress.setTag("progress");
        in.addView(progress);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tap(surah, progress); }
        });
        return card;
    }

    private void tap(final int surah, final TextView progress) {
        if (Audio.has(this, reciter, surah)) {
            if ((reciter + ":" + surah).equals(Audio.playingKey())) {
                Audio.stop();
                renderList();
                return;
            }
            Audio.play(this, reciter, surah, new Runnable() {
                @Override public void run() { runOnUiThread(new Runnable() { public void run() { renderList(); } }); }
            });
            renderList();
            return;
        }
        progress.setText("بننزّل…");
        Audio.download(this, reciter, surah, new Audio.Progress() {
            @Override public void onProgress(final int percent, final long bytes, final long total) {
                runOnUiThread(new Runnable() {
                    public void run() { progress.setText(percent + "% · " + mb(bytes) + " من " + mb(total)); }
                });
            }
            @Override public void onDone(final boolean ok, final String error) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (ok) {
                            Audio.play(PlayerActivity.this, reciter, surah, null);
                        } else {
                            Tj.toast(PlayerActivity.this, "التنزيل فشل: " + error);
                        }
                        renderList();
                    }
                });
            }
        });
    }

    static String mb(long bytes) {
        if (bytes <= 0) return "—";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " ك.ب";
        return String.format(java.util.Locale.US, "%.1f م.ب", bytes / 1048576.0);
    }
}
