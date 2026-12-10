package com.fathyoman.tajweed;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * ربط الدروس بمعرّفات أحكام الفهرس (lesson_rules.json).
 * الكلاس ده مقصود إنه من غير أي اعتماد على أندرويد، عشان يتستر على JVM بتستات الوحدة.
 */
public final class LessonMap {

    private final JSONObject lessonRules;

    public LessonMap(JSONObject root) {
        JSONObject m = root == null ? null : root.optJSONObject("lessonRules");
        lessonRules = m == null ? new JSONObject() : m;
    }

    public LessonMap(String json) {
        this(parse(json));
    }

    private static JSONObject parse(String json) {
        if (json == null) return new JSONObject();
        try {
            return new JSONObject(json);
        } catch (Exception e) {
            throw new IllegalArgumentException("lesson_rules.json مش قابل للقراءة: " + e.getMessage(), e);
        }
    }

    /** كل الدروس اللي ليها سطر في الملف، مرتبة. */
    public List<String> lessonIds() {
        List<String> out = new ArrayList<String>();
        Iterator<String> it = lessonRules.keys();
        while (it.hasNext()) out.add(it.next());
        Collections.sort(out);
        return out;
    }

    /**
     * معرّفات الأحكام للدرس بترتيب الملف ومن غير تكرار.
     * درس مش موجود، أو مالهوش أحكام، بيرجّع قايمة فاضية بدل ما يرمي استثناء.
     */
    public List<String> rulesFor(String lessonId) {
        List<String> out = new ArrayList<String>();
        if (lessonId == null) return out;
        JSONArray a = lessonRules.optJSONArray(lessonId);
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            String id = a.optString(i, "");
            if (id.length() > 0 && !out.contains(id)) out.add(id);
        }
        return out;
    }

    /** عدد الدروس اللي مربوطة بأحكام فعلًا. */
    public int mappedLessonCount() {
        int n = 0;
        for (String id : lessonIds()) {
            if (!rulesFor(id).isEmpty()) n++;
        }
        return n;
    }
}
