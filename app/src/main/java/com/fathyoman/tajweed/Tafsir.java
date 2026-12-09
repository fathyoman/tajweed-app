package com.fathyoman.tajweed;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * قسم التفسير: مدخل التفسير + سورة النور (٧ دروس من المذكرات) + آيات صوت بس.
 * البيانات في ملفين: tafsir.json (المدخل) و al_nur_audio.json (السبعة والآيات والتلاوات).
 */
public class Tafsir {

    private static JSONObject madkhalRoot = new JSONObject();
    private static JSONObject nurRoot = new JSONObject();

    public static void load(Context c) {
        madkhalRoot = read(c, "content/tafsir.json");
        nurRoot = read(c, "content/al_nur_audio.json");
    }

    private static JSONObject read(Context c, String name) {
        try {
            InputStream in = c.getAssets().open(name);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return new JSONObject(bo.toString("UTF-8"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static String title() { return "التفسير"; }

    public static String note() {
        String s = nurRoot.optString("basmala_note");
        return s.length() > 0 ? s : "";
    }

    /** المدخل إلى تفسير القرآن الكريم. */
    public static JSONObject madkhal() {
        JSONArray t = madkhalRoot.optJSONArray("topics");
        if (t == null) return null;
        for (int i = 0; i < t.length(); i++) {
            JSONObject o = t.optJSONObject(i);
            if (o != null && "t0".equals(o.optString("id"))) return o;
        }
        return null;
    }

    /** دروس سورة النور السبعة (nur_t1..nur_t7) بترتيب الدكتور. */
    public static JSONArray lessons() {
        JSONArray a = nurRoot.optJSONArray("lessons");
        return a == null ? new JSONArray() : a;
    }

    public static JSONObject lesson(String id) {
        if (id == null) return null;
        JSONArray a = lessons();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("lesson_id"))) return o;
        }
        return null;
    }

    /** آيات سورة النور ٣٥-٦٤: صوت بس، مش مشروحة في المذكرات. */
    public static JSONArray uncoveredAyat() {
        JSONArray out = new JSONArray();
        JSONArray all = nurRoot.optJSONArray("ayat_all");
        if (all == null) return out;
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i);
            if (o != null && o.optInt("ayah") >= 35) out.put(o);
        }
        return out;
    }

    public static JSONArray reciters() {
        JSONArray a = nurRoot.optJSONArray("reciters");
        if (a != null && a.length() > 0) return a;
        return Curriculum.reciterList();
    }

    public static JSONObject reciter(String id) {
        JSONArray a = reciters();
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r != null && id != null && id.equals(r.optString("reciter_id"))) return r;
        }
        return null;
    }

    public static String label(JSONObject r) {
        if (r == null) return "";
        String n = r.optString("name_ar");
        String m = r.optString("mushaf_name_ar");
        if (n.length() == 0) return m;
        return m.length() == 0 ? n : n + " — " + m;
    }

    public static String url(JSONObject example, String reciterId) {
        JSONObject map = example == null ? null : example.optJSONObject("audio");
        JSONObject one = map == null ? null : map.optJSONObject(reciterId);
        return one == null ? null : one.optString("url");
    }

    public static String pagesAr(JSONObject o) {
        if (o == null) return "";
        JSONArray p = o.optJSONArray("printed_pages");
        if (p == null || p.length() < 2) return "";
        int a = p.optInt(0), b = p.optInt(1);
        if (a <= 0) return "";
        return "المذكرات ص " + ReaderActivity.toArabic(a) + (b > a ? "-" + ReaderActivity.toArabic(b) : "");
    }
}
