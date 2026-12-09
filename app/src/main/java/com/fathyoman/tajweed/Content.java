package com.fathyoman.tajweed;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Reads the bundled content (all real, verified data). Offline only. */
public class Content {

    private static Context app;
    private static JSONObject positionsCache;
    private static JSONObject audioUrlsCache;
    private static JSONObject chapters, rules, credits, meta, audioIndex, makharij, lamJalalah;
    private static final Map<String, JSONObject> ruleById = new LinkedHashMap<>();
    private static String[] ayahText = new String[0];      // index = global ayah number 0..6235
    private static int[][] ayahIndex = new int[115][];     // [surah][ayah] -> global index
    private static String[] surahName = new String[115];
    private static int[] surahAyat = new int[115];
    private static boolean loaded;

    public static void load(Context c) {
        if (loaded) return;
        app = c.getApplicationContext();
        chapters = json(c, "content/chapters.json");
        rules = json(c, "content/rules.json");
        credits = json(c, "content/credits.json");
        meta = json(c, "content/meta.json");
        audioIndex = json(c, "content/audio/index.json");
        makharij = json(c, "content/makharij.json");
        lamJalalah = json(c, "content/lam_jalalah.json");
        try {
            JSONArray rs = rules.getJSONArray("rules");
            for (int i = 0; i < rs.length(); i++) {
                JSONObject r = rs.getJSONObject(i);
                ruleById.put(r.getString("id"), r);
            }
        } catch (Exception e) {
            throw new RuntimeException("rules.json: " + e);
        }
        loadQuran(c);
        loaded = true;
    }

    private static JSONObject json(Context c, String path) {
        try {
            InputStream in = c.getAssets().open(path);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return new JSONObject(new String(bo.toByteArray(), "UTF-8"));
        } catch (Exception e) {
            throw new RuntimeException(path + ": " + e);
        }
    }

    private static void loadQuran(Context c) {
        try {
            InputStream in = new GZIPInputStream(c.getAssets().open("content/quran.txt.gz"), 65536);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            String all = new String(bo.toByteArray(), "UTF-8");
            String[] lines = all.split("\n");
            ayahText = new String[lines.length];
            for (int s = 1; s <= 114; s++) ayahIndex[s] = new int[300];
            int g = 0;
            for (String line : lines) {
                if (line.isEmpty()) continue;
                int a = line.indexOf('|');
                int b = line.indexOf('|', a + 1);
                int s = Integer.parseInt(line.substring(0, a));
                int ay = Integer.parseInt(line.substring(a + 1, b));
                String text = line.substring(b + 1).trim();
                ayahText[g] = text;
                if (ay > ayahIndex[s].length) {
                    int[] bigger = new int[ay + 16];
                    System.arraycopy(ayahIndex[s], 0, bigger, 0, ayahIndex[s].length);
                    ayahIndex[s] = bigger;
                }
                ayahIndex[s][ay] = g;
                surahAyat[s] = Math.max(surahAyat[s], ay);
                g++;
            }
            JSONArray surahs = meta.getJSONArray("surahs");
            for (int i = 0; i < surahs.length(); i++) {
                JSONObject s = surahs.getJSONObject(i);
                int id = s.getInt("id");
                surahName[id] = s.getString("name");
            }
        } catch (Exception e) {
            throw new RuntimeException("quran: " + e);
        }
    }

    /* ---------- quran ---------- */
    public static int surahCount() { return 114; }
    public static String surahName(int s) { return surahName[s]; }
    public static int surahAyat(int s) { return surahAyat[s]; }
    public static int ayahCount() { return ayahText.length; }

    public static String ayah(int surah, int ayah) {
        if (surah < 1 || surah > 114 || ayah < 1) return "";
        int[] idx = ayahIndex[surah];
        if (ayah >= idx.length) return "";
        return ayahText[idx[ayah]];
    }

    /** "2:255" -> text, or "" when the reference is outside the corpus. */
    public static String ayah(String ref) {
        int i = ref.indexOf(':');
        if (i < 0) return "";
        try {
            return ayah(Integer.parseInt(ref.substring(0, i).trim()),
                    Integer.parseInt(ref.substring(i + 1).trim()));
        } catch (NumberFormatException e) {
            return "";
        }
    }

    /** Positions index for one ayah: [[rule, word, letter, charStart, charLen], ...].
     *  charStart/charLen are offsets into the ayah text after the basmala, exactly as delivered. */
    public static JSONArray positions(int surah, int ayah) {
        if (positionsCache == null) {
            try {
                InputStream in = new GZIPInputStream(app.getAssets().open("content/positions.json.gz"), 65536);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                positionsCache = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
            } catch (Exception e) {
                positionsCache = new JSONObject();
            }
        }
        return positionsCache.optJSONArray(surah + ":" + ayah);
    }

    public static int positionsTotal() {
        positions(1, 1);
        return positionsCache.length();
    }

    /* ---------- rules / chapters ---------- */
    public static JSONObject chapters() { return chapters; }
    public static JSONObject rulesRoot() { return rules; }
    public static JSONObject credits() { return credits; }
    public static JSONObject makharij() { return makharij; }
    public static JSONObject audioIndex() { return audioIndex; }
    public static JSONObject lamJalalah() { return lamJalalah; }

    public static JSONObject rule(String id) { return ruleById.get(id); }

    public static List<JSONObject> chapterList() {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray a = chapters.getJSONArray("chapters");
            for (int i = 0; i < a.length(); i++) out.add(a.getJSONObject(i));
        } catch (Exception ignored) { }
        return out;
    }

    public static String colorKey(String ruleId) {
        try {
            JSONObject map = chapters.getJSONObject("ruleColor");
            return map.optString(ruleId, "primary");
        } catch (Exception e) {
            return "primary";
        }
    }

    public static List<JSONObject> rulesOf(JSONObject chapter) {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray ids = chapter.getJSONArray("ruleIds");
            for (int i = 0; i < ids.length(); i++) {
                JSONObject r = ruleById.get(ids.getString(i));
                if (r != null) out.add(r);
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static int chapterPositions(JSONObject chapter) {
        int n = 0;
        for (JSONObject r : rulesOf(chapter)) n += r.optInt("positions", 0);
        return n;
    }

    public static int verifiedRules() {
        try { return chapters.getJSONObject("meta").getInt("verifiedRules"); }
        catch (Exception e) { return ruleById.size(); }
    }

    public static int indexPositions() {
        try { return chapters.getJSONObject("meta").getInt("indexPositions"); }
        catch (Exception e) { return 0; }
    }

    public static int indexAyat() {
        try { return chapters.getJSONObject("meta").getInt("indexAyat"); }
        catch (Exception e) { return 0; }
    }

    public static int lamJalalahGap() {
        try { return chapters.getJSONObject("meta").getInt("lamJalalahGap"); }
        catch (Exception e) { return 0; }
    }

    /* ---------- audio ---------- */
    public static JSONArray reciters() {
        try { return audioIndex.getJSONArray("reciters"); } catch (Exception e) { return new JSONArray(); }
    }

    public static JSONObject reciter(String id) {
        JSONArray a = reciters();
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r != null && id.equals(r.optString("id"))) return r;
        }
        return null;
    }

    /** Verified per-surah audio rows: [url, bytes, durationSec] for each of the 114 surahs. */
    private static JSONObject audioUrls() {
        if (audioUrlsCache == null) {
            audioUrlsCache = json(app, "content/audio/urls.json");
        }
        return audioUrlsCache;
    }

    private static JSONArray audioRow(String reciterId, int surah) {
        JSONArray rows = audioUrls().optJSONArray(reciterId);
        if (rows == null) return null;
        for (int i = 0; i < rows.length(); i++) {
            JSONArray row = rows.optJSONArray(i);
            if (row != null && row.optString(0, "").contains("/" + pad3(surah) + ".mp3")) return row;
        }
        return null;
    }

    private static String pad3(int n) {
        String s = String.valueOf(n);
        while (s.length() < 3) s = "0" + s;
        return s;
    }

    public static String audioUrl(String reciterId, int surah) {
        JSONArray row = audioRow(reciterId, surah);
        return row == null ? null : row.optString(0, null);
    }

    public static long audioBytes(String reciterId, int surah) {
        JSONArray row = audioRow(reciterId, surah);
        return row == null ? 0 : row.optLong(1, 0);
    }

    public static int audioDuration(String reciterId, int surah) {
        JSONArray row = audioRow(reciterId, surah);
        return row == null ? 0 : row.optInt(2, 0);
    }

    public static Map<String, JSONObject> ruleMap() { return new HashMap<>(ruleById); }
}
