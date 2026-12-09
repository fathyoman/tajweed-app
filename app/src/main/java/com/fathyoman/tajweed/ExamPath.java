package com.fathyoman.tajweed;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** مسار الامتحان: الستة موضوعات وربطها بدروس المنهج الكامل. */
public class ExamPath {

    private static JSONArray topics;
    private static String note = "";

    public static void load(Context c) {
        if (topics != null) return;
        topics = new JSONArray();
        try {
            InputStream in = c.getAssets().open("content/exam_path.json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            JSONObject root = new JSONObject(bo.toString("UTF-8"));
            topics = root.optJSONArray("topics");
            note = root.optString("note");
            if (topics == null) topics = new JSONArray();
        } catch (Exception e) {
            topics = new JSONArray();
        }
    }

    public static JSONArray topics() { return topics == null ? new JSONArray() : topics; }

    public static String note() { return note; }

    /** هل الدرس داخل الامتحان؟ */
    public static boolean has(String lessonId) {
        return topicOf(lessonId) != null;
    }

    public static JSONObject topicOf(String lessonId) {
        if (lessonId == null) return null;
        JSONArray t = topics();
        for (int i = 0; i < t.length(); i++) {
            JSONObject topic = t.optJSONObject(i);
            if (topic == null) continue;
            JSONArray ls = topic.optJSONArray("lesson_ids");
            if (ls == null) continue;
            for (int j = 0; j < ls.length(); j++) {
                if (lessonId.equals(ls.optString(j))) return topic;
            }
        }
        return null;
    }

    public static String tagFor(String lessonId) {
        return has(lessonId) ? "داخل الامتحان" : "للإضافة";
    }

    public static int examLessonCount() {
        int n = 0;
        JSONArray t = topics();
        for (int i = 0; i < t.length(); i++) {
            JSONObject topic = t.optJSONObject(i);
            JSONArray ls = topic == null ? null : topic.optJSONArray("lesson_ids");
            if (ls != null) n += ls.length();
        }
        return n;
    }
}
