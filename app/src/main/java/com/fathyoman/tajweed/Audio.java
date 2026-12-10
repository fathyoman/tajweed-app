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
                    if (!hostAllowed(url)) { cb.onDone(false, NOT_ALLOWED); return; }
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

    /** رسالة الرفض لما يكون المصدر مش من المصادر المسموحة. */
    public static final String NOT_ALLOWED = "المصدر ده مش من المصادر المسموحة للتطبيق";

    /**
     * بوابة واحدة لكل طلب شبكة في التطبيق: https إجباري، والمضيف لازم يكون من
     * mp3quran.net أو Quran Foundation (quran.com / qurancdn.com) بس.
     * أي مصدر تاني — بما فيه مرايا everyayah — يترفض قبل ما الطلب يتبعت.
     */
    public static boolean hostAllowed(String url) {
        if (url == null) return false;
        try {
            java.net.URL u = new java.net.URL(url);
            if (!"https".equalsIgnoreCase(u.getProtocol())) return false;
            String h = u.getHost();
            if (h == null) return false;
            h = h.toLowerCase(java.util.Locale.US);
            return h.equals("mp3quran.net") || h.endsWith(".mp3quran.net")
                    || h.equals("quran.com") || h.endsWith(".quran.com")
                    || h.equals("qurancdn.com") || h.endsWith(".qurancdn.com");
        } catch (Exception e) {
            return false;
        }
    }

    /** Streams one URL (per-ayah mp3). Returns false when the source cannot be opened. */
    public static boolean playUrl(final Context c, String url, final Runnable onEnd) {
        stopUrl();
        if (!hostAllowed(url)) return false;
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

    /* ---------- أمثلة الدروس: روابط Quran Foundation + نسخة على الجهاز ---------- */

    public interface PlayState {
        /** state: playing | offline | stopped | error */
        void onState(String state, String message);
    }

    public interface LessonDownload {
        void onProgress(int done, int total, long bytes, long totalBytes);
        void onDone(boolean ok, String error);
    }

    private static MediaPlayer ex;
    private static String playingExample;

    public static String playingExample() { return playingExample; }

    public static File exampleFile(Context c, String reciterId, int surah, int ayah) {
        File d = new File(c.getFilesDir(), "examples/" + reciterId);
        if (!d.exists()) d.mkdirs();
        return new File(d, String.format(java.util.Locale.US, "%03d%03d.mp3", surah, ayah));
    }

    public static boolean hasExample(Context c, String reciterId, int surah, int ayah) {
        File f = exampleFile(c, reciterId, surah, ayah);
        return f.exists() && f.length() > 1024;
    }

    public static long examplesSize(Context c) {
        return sizeOf(new File(c.getFilesDir(), "examples"));
    }

    public static void clearExamples(Context c) {
        stopExample();
        delete(new File(c.getFilesDir(), "examples"));
    }

    public static void stopExample() {
        playingExample = null;
        if (ex != null) {
            try { ex.stop(); } catch (Exception ignored) { }
            try { ex.release(); } catch (Exception ignored) { }
            ex = null;
        }
    }

    /**
     * يشغّل المثال: النسخة المحمّلة على الجهاز لو موجودة (أوفلاين)، وإلا من رابط
     * Quran Foundation مباشرة. لو الشبكة فشلت وبيه نسخة محمّلة، يشتغل عليها.
     */
    public static void playExample(final Context c, final String reciterId, final int surah,
                                   final int ayah, final String url, final PlayState cb) {
        boolean local = hasExample(c, reciterId, surah, ayah);
        playSource(c, reciterId, surah, ayah, url, cb, local);
    }

    private static void playSource(final Context c, final String reciterId, final int surah,
                                   final int ayah, final String url, final PlayState cb, final boolean local) {
        stopExample();
        if (!local && !hostAllowed(url)) {
            if (cb != null) cb.onState("error", NOT_ALLOWED);
            return;
        }
        try {
            ex = new MediaPlayer();
            ex.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA).build());
            if (local) ex.setDataSource(exampleFile(c, reciterId, surah, ayah).getAbsolutePath());
            else ex.setDataSource(url);
            ex.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer mp) {
                    mp.start();
                    playingExample = reciterId + ":" + surah + ":" + ayah;
                    cb.onState(local ? "offline" : "playing", null);
                }
            });
            ex.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer mp) {
                    playingExample = null;
                    cb.onState("stopped", null);
                }
            });
            ex.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer mp, int what, int extra) {
                    playingExample = null;
                    if (!local && hasExample(c, reciterId, surah, ayah)) {
                        playSource(c, reciterId, surah, ayah, url, cb, true);
                    } else {
                        cb.onState("error", "مش قادر يشغّل المثال دلوقتي");
                    }
                    return true;
                }
            });
            ex.prepareAsync();
        } catch (Exception e) {
            playingExample = null;
            cb.onState("error", "مش قادر يشغّل المثال دلوقتي");
        }
    }

    /** ينزّل أمثلة درس واحد للقارئ المختار في مساحة التطبيق الداخلية. */
    public static void downloadExamples(final Context c, final org.json.JSONArray examples,
                                        final String reciterId, final LessonDownload cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                int total = examples == null ? 0 : examples.length();
                long totalBytes = 0;
                for (int i = 0; i < total; i++) {
                    JSONObject ex0 = examples.optJSONObject(i);
                    JSONObject a = ex0 == null ? null : ex0.optJSONObject("audio");
                    JSONObject one = a == null ? null : a.optJSONObject(reciterId);
                    if (one != null) totalBytes += one.optLong("bytes");
                }
                int done = 0;
                long got = 0;
                for (int i = 0; i < total; i++) {
                    JSONObject ex0 = examples.optJSONObject(i);
                    if (ex0 == null) continue;
                    int surah = ex0.optInt("surah");
                    int ayah = ex0.optInt("ayah");
                    JSONObject a = ex0.optJSONObject("audio");
                    JSONObject one = a == null ? null : a.optJSONObject(reciterId);
                    if (one == null) continue;
                    String url = one.optString("url");
                    if (url.length() == 0) continue;
                    if (hasExample(c, reciterId, surah, ayah)) { done++; continue; }
                    String err = fetchTo(c, url, exampleFile(c, reciterId, surah, ayah));
                    if (err != null) { cb.onDone(false, err); return; }
                    done++;
                    got += one.optLong("bytes");
                    cb.onProgress(done, total, got, totalBytes);
                }
                cb.onDone(true, null);
            }
        }).start();
    }

    private static String fetchTo(Context c, String url, File out) {
        if (!hostAllowed(url)) return NOT_ALLOWED;
        HttpURLConnection con = null;
        try {
            File part = new File(out.getAbsolutePath() + ".part");
            con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(20000);
            con.setReadTimeout(30000);
            con.setRequestProperty("User-Agent", "tajweed-app/0.3");
            con.connect();
            int code = con.getResponseCode();
            if (code != 200 && code != 206) { con.disconnect(); return "HTTP " + code; }
            InputStream in = con.getInputStream();
            FileOutputStream fo = new FileOutputStream(part);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
            fo.close();
            in.close();
            if (!part.renameTo(out)) return "تعذر الحفظ";
            return null;
        } catch (Exception e) {
            return e.getClass().getSimpleName();
        } finally {
            if (con != null) con.disconnect();
        }
    }
}
