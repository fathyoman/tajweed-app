package com.fathyoman.tajweed;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** قسم التفسير: موضوعات من ملف بيانات مستقل عن التجويد. */
public class Tafsir {

    private static JSONObject root = new JSONObject();
    private static JSONArray topics = new JSONArray();

    public static void load(Context c) {
        try {
            InputStream in = c.getAssets().open("content/tafsir.json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            JSONObject r = new JSONObject(bo.toString("UTF-8"));
            JSONArray t = r.optJSONArray("topics");
            root = r;
            topics = t == null ? new JSONArray() : t;
        } catch (Exception e) {
            root = new JSONObject();
            topics = new JSONArray();
        }
    }

    public static String title() { return root.optString("title", "التفسير"); }

    public static String note() { return root.optString("note", ""); }

    public static JSONArray topics() { return topics == null ? new JSONArray() : topics; }

    public static JSONObject topic(String id) {
        if (id == null) return null;
        JSONArray t = topics();
        for (int i = 0; i < t.length(); i++) {
            JSONObject o = t.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) return o;
        }
        return null;
    }
}
