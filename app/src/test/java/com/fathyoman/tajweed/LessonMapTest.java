package com.fathyoman.tajweed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * تستات ربط الدروس. بتقرا نفس الملفات اللي بتتبني جوه الـAPK مش نسخة تجريبية،
 * عشان أي غلطة في المحتوى تفشل البناء بدل ما توصل للتلاميذ.
 */
class LessonMapTest {

    private static final Path CONTENT = Paths.get("app/src/main/assets/content");

    private static String read(Path p) throws Exception {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    private static LessonMap shipped() throws Exception {
        return new LessonMap(read(CONTENT.resolve("lesson_rules.json")));
    }

    private static List<String> curriculumLessonIds() throws Exception {
        JSONObject cur = new JSONObject(read(CONTENT.resolve("curriculum.json")));
        JSONArray stages = cur.optJSONArray("stages");
        assertNotNull(stages, "curriculum.json من غير stages");
        List<String> ids = new ArrayList<String>();
        for (int i = 0; i < stages.length(); i++) {
            JSONObject st = stages.optJSONObject(i);
            JSONArray ls = st == null ? null : st.optJSONArray("lessons");
            if (ls == null) continue;
            for (int j = 0; j < ls.length(); j++) {
                JSONObject l = ls.optJSONObject(j);
                if (l != null) ids.add(l.optString("id"));
            }
        }
        return ids;
    }

    @Test
    void shippedFileHasRows() throws Exception {
        assertFalse(shipped().lessonIds().isEmpty(), "lesson_rules.json مفيش فيه أي درس");
    }

    @Test
    void everyCurriculumLessonHasARow() throws Exception {
        List<String> lessons = curriculumLessonIds();
        assertFalse(lessons.isEmpty(), "مفيش دروس في curriculum.json");
        Set<String> rows = new LinkedHashSet<String>(shipped().lessonIds());
        List<String> missing = new ArrayList<String>();
        for (String id : lessons) {
            if (!rows.contains(id)) missing.add(id);
        }
        assertTrue(missing.isEmpty(), "دروس في المنهج مالهاش سطر في lesson_rules.json: " + missing);
    }

    @Test
    void noRowForALessonThatIsNotInTheCurriculum() throws Exception {
        Set<String> lessons = new LinkedHashSet<String>(curriculumLessonIds());
        List<String> extra = new ArrayList<String>();
        for (String id : shipped().lessonIds()) {
            if (!lessons.contains(id)) extra.add(id);
        }
        assertTrue(extra.isEmpty(), "سطور لدروس مش موجودة في المنهج: " + extra);
    }

    @Test
    void noRuleIsRepeatedInsideOneLesson() throws Exception {
        JSONObject m = new JSONObject(read(CONTENT.resolve("lesson_rules.json")))
                .optJSONObject("lessonRules");
        assertNotNull(m, "lessonRules مش موجود");
        for (String lesson : shipped().lessonIds()) {
            JSONArray a = m.optJSONArray(lesson);
            if (a == null) continue;
            Set<String> seen = new LinkedHashSet<String>();
            for (int i = 0; i < a.length(); i++) {
                String id = a.optString(i, "");
                assertTrue(seen.add(id), "الدرس " + lesson + " فيه الحكم " + id + " مكرر");
            }
        }
    }

    @Test
    void everyMappedRuleExistsInThePositionsIndex() throws Exception {
        File idx = CONTENT.resolve("positions.json.gz").toFile();
        assumeTrue(idx.isFile(), "positions.json.gz مش موجود (بيتبني من ci/fetch-assets.sh)");
        Set<String> known = new LinkedHashSet<String>();
        GZIPInputStream in = new GZIPInputStream(new FileInputStream(idx));
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        JSONObject all = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
        Iterator<String> keys = all.keys();
        while (keys.hasNext()) {
            JSONArray arr = all.optJSONArray(keys.next());
            if (arr == null) continue;
            for (int i = 0; i < arr.length(); i++) {
                JSONArray e = arr.optJSONArray(i);
                if (e != null && e.length() > 0) known.add(e.optString(0, ""));
            }
        }
        assertFalse(known.isEmpty(), "فهرس المواضع فاضي");
        LessonMap map = shipped();
        List<String> bad = new ArrayList<String>();
        for (String lesson : map.lessonIds()) {
            for (String rule : map.rulesFor(lesson)) {
                if (!known.contains(rule)) bad.add(lesson + "->" + rule);
            }
        }
        assertTrue(bad.isEmpty(), "أحكام مش موجودة في فهرس المواضع: " + bad);
    }

    @Test
    void theThreeDecidedLessonsAreMapped() throws Exception {
        LessonMap map = shipped();
        assertEquals(Arrays.asList("noon_izhar", "noon_idgham_ghunna",
                        "noon_idgham_bila_ghunna", "noon_iqlab", "noon_ikhfa"),
                map.rulesFor("m5l1"), "m5l1");
        assertEquals(Arrays.asList("noon_idgham_ghunna", "noon_idgham_bila_ghunna"),
                map.rulesFor("m9l6"), "m9l6");
        assertEquals(Arrays.asList("madd_lazim_kalimi", "madd_lazim_harfi", "madd_muttasil",
                        "madd_munfasil", "madd_badal"),
                map.rulesFor("m7l8"), "m7l8");
    }

    @Test
    void theNeighbouringLessonsWereNotTouched() throws Exception {
        LessonMap map = shipped();
        assertEquals(Arrays.asList("noon_izhar"), map.rulesFor("m5l2"), "m5l2");
        assertEquals(Arrays.asList("noon_idgham_ghunna"), map.rulesFor("m5l3"), "m5l3");
        assertEquals(Arrays.asList("noon_idgham_bila_ghunna"), map.rulesFor("m5l4"), "m5l4");
        assertEquals(Arrays.asList("noon_iqlab"), map.rulesFor("m5l5"), "m5l5");
        assertEquals(Arrays.asList("noon_ikhfa"), map.rulesFor("m5l6"), "m5l6");
        assertEquals(Arrays.asList("madd_badal"), map.rulesFor("m7l6"), "m7l6");
    }

    @Test
    void mappedLessonCountMatchesTheFile() throws Exception {
        assertEquals(24, shipped().mappedLessonCount(), "عدد الدروس المربوطة اتغير");
    }

    @Test
    void aLessonWithNoRulesIsEmptyNotBroken() throws Exception {
        assertTrue(shipped().rulesFor("m1l1").isEmpty(), "m1l1 المفروض من غير أحكام");
    }

    @Test
    void unknownLessonReturnsEmpty() throws Exception {
        assertTrue(shipped().rulesFor("m99l99").isEmpty());
        assertTrue(shipped().rulesFor(null).isEmpty());
    }

    @Test
    void brokenJsonFailsLoudly() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            public void execute() {
                new LessonMap("{not json");
            }
        });
    }

    @Test
    void missingLessonRulesObjectIsAnEmptyMap() {
        LessonMap m = new LessonMap("{\"other\": 1}");
        assertTrue(m.lessonIds().isEmpty());
        assertTrue(m.rulesFor("m5l1").isEmpty());
    }
}
