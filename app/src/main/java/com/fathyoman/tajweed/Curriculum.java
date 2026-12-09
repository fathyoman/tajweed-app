package com.fathyoman.tajweed;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** المنهج: المراحل والدروس والمصطلحات + تقدّم المستخدم. البيانات من curriculum.json وlesson_rules.json. */
public final class Curriculum {

    private static JSONObject cur;
    private static JSONObject map;
    private static JSONObject gl;
    private static JSONObject au;
    private static JSONObject auNew;
    private static JSONObject rv;
    private static boolean loaded;

    private Curriculum() { }

    public static void load(Context c) {
        if (loaded) return;
        cur = read(c, "content/curriculum.json");
        map = read(c, "content/lesson_rules.json");
        gl = read(c, "content/glossary.json");
        au = readQuiet(c, "content/lesson_audio.json");
        auNew = readQuiet(c, "content/lessons_audio.json");
        rv = readQuiet(c, "content/index_review.json");
        loaded = true;
    }

    /** قراءة اختيارية: لو الملف مش موجود (زي الأمثلة الصوتية وهي موقوفة) نرجّع null. */
    private static JSONObject readQuiet(Context c, String path) {
        try {
            return read(c, path);
        } catch (Exception e) {
            return null;
        }
    }

    private static JSONObject read(Context c, String path) {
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

    public static JSONArray stages() {
        return cur == null ? new JSONArray() : cur.optJSONArray("stages");
    }

    public static JSONArray glossary() {
        if (gl != null) {
            JSONArray a = gl.optJSONArray("terms");
            if (a != null) return a;
        }
        return cur == null ? new JSONArray() : cur.optJSONArray("glossary");
    }

    public static JSONObject stageAt(int i) {
        JSONArray a = stages();
        return a == null ? null : a.optJSONObject(i);
    }

    public static JSONArray lessonsOf(JSONObject stage) {
        return stage == null ? new JSONArray() : stage.optJSONArray("lessons");
    }

    public static int stageCount() {
        JSONArray a = stages();
        return a == null ? 0 : a.length();
    }

    /** Flat list of lessons in curriculum order. */
    public static List<JSONObject> allLessons() {
        List<JSONObject> out = new ArrayList<>();
        JSONArray a = stages();
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            JSONArray ls = lessonsOf(a.optJSONObject(i));
            for (int j = 0; j < ls.length(); j++) {
                JSONObject l = ls.optJSONObject(j);
                if (l != null) out.add(l);
            }
        }
        return out;
    }

    public static JSONObject lesson(String id) {
        for (JSONObject l : allLessons()) {
            if (id != null && id.equals(l.optString("id"))) return l;
        }
        return null;
    }

    /** 1-based stage order that owns this lesson, or 0 when unknown. */
    public static int stageOrderOf(String lessonId) {
        JSONArray a = stages();
        if (a == null) return 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            JSONArray ls = lessonsOf(s);
            for (int j = 0; j < ls.length(); j++) {
                if (lessonId != null && lessonId.equals(ls.optJSONObject(j).optString("id"))) {
                    return s.optInt("order", i + 1);
                }
            }
        }
        return 0;
    }

    /** 1-based lesson position inside its stage. */
    public static int lessonOrderInStage(String lessonId) {
        JSONArray a = stages();
        if (a == null) return 0;
        for (int i = 0; i < a.length(); i++) {
            JSONArray ls = lessonsOf(a.optJSONObject(i));
            for (int j = 0; j < ls.length(); j++) {
                if (lessonId != null && lessonId.equals(ls.optJSONObject(j).optString("id"))) return j + 1;
            }
        }
        return 0;
    }

    public static List<String> rulesFor(String lessonId) {
        List<String> out = new ArrayList<>();
        if (map == null) return out;
        JSONObject m = map.optJSONObject("lessonRules");
        JSONArray a = m == null ? null : m.optJSONArray(lessonId);
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        return out;
    }

    public static JSONObject term(String name) {
        JSONArray g = glossary();
        if (g == null) return null;
        for (int i = 0; i < g.length(); i++) {
            JSONObject t = g.optJSONObject(i);
            if (t != null && name != null && name.equals(t.optString("term"))) return t;
        }
        return null;
    }

    /** درس الأمثلة الصوتية من lessons_audio.json (الشكل الجديد: lessons مصفوفة). */
    public static JSONObject audioFor(String lessonId) {
        JSONArray arr = au == null ? null : au.optJSONArray("lessons");
        if (arr == null || lessonId == null) return null;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && lessonId.equals(o.optString("lesson_id"))) return o;
        }
        return null;
    }

    /** بيانات قارئ من القائمة المتاحة، أو null. */
    public static JSONObject audioReciter(String reciterId) {
        JSONArray a = reciterList();
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r != null && reciterId != null && reciterId.equals(r.optString("reciter_id"))) return r;
        }
        return null;
    }

    /** «محمود خليل الحصري — المصحف المعلّم» — النسبة المطلوبة تحت المشغّل. */
    public static String reciterLabel(JSONObject r) {
        if (r == null) return "";
        String n = r.optString("name_ar");
        String m = r.optString("mushaf_name_ar");
        if (n.length() == 0) return m;
        return m.length() == 0 ? n : n + " — " + m;
    }

    /** جذر ملف الصوت (فيه licensing و recitation_source) أو null. */
    public static JSONObject audioRoot() { return au; }

    /** مواضع في الفهرس محتاجة مراجعة عالم: ممنوع تُستخدم كأمثلة أو أسئلة. */
    public static boolean isReviewAyah(int surah, int ayah) {
        JSONArray a = rv == null ? null : rv.optJSONArray("ayat");
        if (a == null) return false;
        String key = surah + ":" + ayah;
        for (int i = 0; i < a.length(); i++) {
            if (key.equals(a.optString(i))) return true;
        }
        return false;
    }

    public static JSONArray reciterList() {
        JSONObject src = auNew != null ? auNew : au;
        JSONArray a = src == null ? null : src.optJSONArray("reciters");
        return a == null ? new JSONArray() : a;
    }

    /* ---------- التقدّم ---------- */

    private static Set<String> doneSet() {
        String raw = Tj.prefs().getString("doneLessons", "");
        Set<String> out = new LinkedHashSet<>();
        if (raw == null || raw.length() == 0) return out;
        for (String s : raw.split(",")) {
            if (s.trim().length() > 0) out.add(s.trim());
        }
        return out;
    }

    public static boolean isDone(String lessonId) {
        return lessonId != null && doneSet().contains(lessonId);
    }

    public static void markDone(String lessonId) {
        if (lessonId == null) return;
        Set<String> d = doneSet();
        d.add(lessonId);
        StringBuilder sb = new StringBuilder();
        for (String s : d) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        Tj.prefs().edit().putString("doneLessons", sb.toString()).apply();
    }

    public static int doneCount() {
        return doneSet().size();
    }

    public static String nextLesson() {
        for (JSONObject l : allLessons()) {
            if (!isDone(l.optString("id"))) return l.optString("id");
        }
        return null;
    }

    public static int totalLessons() {
        return allLessons().size();
    }

    /** نسبة إنجاز المرحلة 0..100 */
    public static int stageProgress(JSONObject stage) {
        JSONArray ls = lessonsOf(stage);
        if (ls.length() == 0) return 0;
        int done = 0;
        for (int i = 0; i < ls.length(); i++) {
            if (isDone(ls.optJSONObject(i).optString("id"))) done++;
        }
        return Math.round(done * 100f / ls.length());
    }
}
