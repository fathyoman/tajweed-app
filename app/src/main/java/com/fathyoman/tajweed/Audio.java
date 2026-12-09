package com.fathyoman.tajweed;

import android.content.Context;
import android.media.MediaPlayer;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** One-download-then-offline audio: files live in filesDir/audio/<reciter>/<surah>.mp3. */
public class Audio {

    public interface Progress {
        void onProgress(int percent, long bytes, long total);
        void onDone(boolean ok, String error);
    }

    private static MediaPlayer player;
    private static String playingKey;

    public static File dir(Context c, String reciter) {
        File d = new File(c.getFilesDir(), "audio/" + reciter);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File file(Context c, String reciter, int surah) {
        return new File(dir(c, reciter), surah + ".mp3");
    }

    public static boolean has(Context c, String reciter, int surah) {
        File f = file(c, reciter, surah);
        return f.exists() && f.length() > 1024;
    }

    public static long size(Context c) {
        return sizeOf(new File(c.getFilesDir(), "audio"));
    }

    private static long sizeOf(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long n = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) n += sizeOf(k);
        return n;
    }

    public static void clear(Context c) {
        stop();
        delete(new File(c.getFilesDir(), "audio"));
    }

    private static void delete(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) delete(k);
        }
        f.delete();
    }

    /** Download one surah; resumable-safe (writes to .part then renames). */
    public static void download(final Context c, final String reciter, final int surah, final Progress cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection con = null;
                try {
                    String url = Content.audioUrl(reciter, surah);
                    long expect = Content.audioBytes(reciter, surah);
                    if (url == null) { cb.onDone(false, "مفيش رابط للسورة دي"); return; }
                    File out = file(c, reciter, surah);
                    File part = new File(out.getAbsolutePath() + ".part");
                    con = (HttpURLConnection) new URL(url).openConnection();
                    con.setConnectTimeout(20000);
                    con.setReadTimeout(30000);
                    con.setRequestProperty("User-Agent", "tajweed-app/0.1");
                    con.connect();
                    int code = con.getResponseCode();
                    if (code != 200 && code != 206) { cb.onDone(false, "HTTP " + code); return; }
                    long total = con.getContentLength() > 0 ? con.getContentLength() : expect;
                    InputStream in = con.getInputStream();
                    FileOutputStream fo = new FileOutputStream(part);
                    byte[] buf = new byte[65536];
                    long got = 0;
                    int n;
                    int lastPct = -1;
                    while ((n = in.read(buf)) > 0) {
                        fo.write(buf, 0, n);
                        got += n;
                        int pct = total > 0 ? (int) (got * 100 / total) : 0;
                        if (pct != lastPct) { lastPct = pct; cb.onProgress(pct, got, total); }
                    }
                    fo.close();
                    in.close();
                    if (!part.renameTo(out)) { cb.onDone(false, "تعذر الحفظ"); return; }
                    cb.onDone(true, null);
                } catch (Exception ex) {
                    cb.onDone(false, ex.getClass().getSimpleName());
                } finally {
                    if (con != null) con.disconnect();
                }
            }
        }).start();
    }

    public static String playingKey() { return playingKey; }

    private static String playingUrl;

    public static String playingUrl() { return playingUrl; }

    /** Streams one URL (per-ayah mp3). Returns false when the source cannot be opened. */
    public static boolean playUrl(final Context c, String url, final Runnable onEnd) {
        stopUrl();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA).build());
            player.setDataSource(url);
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer mp) {
                    playingUrl = null;
                    if (onEnd != null) onEnd.run();
                }
            });
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer mp) { mp.start(); }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer mp, int what, int extra) {
                    playingUrl = null;
                    return true;
                }
            });
            player.prepareAsync();
            playingUrl = url;
            return true;
        } catch (Exception e) {
            playingUrl = null;
            return false;
        }
    }

    public static void stopUrl() {
        if (playingUrl != null) stop();
        playingUrl = null;
    }

    public static void play(Context c, String reciter, int surah, final Runnable onEnd) {
        stop();
        try {
            player = new MediaPlayer();
            player.setDataSource(file(c, reciter, surah).getAbsolutePath());
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer mp) {
                    playingKey = null;
                    if (onEnd != null) onEnd.run();
                }
            });
            player.prepare();
            player.start();
            playingKey = reciter + ":" + surah;
        } catch (Exception e) {
            playingKey = null;
        }
    }

    public static void stop() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
        playingKey = null;
    }
}
